/**
 * 请求封装：统一 baseURL、token 注入、错误提示与 401 自动登出
 */
import { API_PREFIX, BASE_URL, STORAGE_KEYS } from '@/common/config'

let redirecting = false

function readAuth() {
  try {
    const cache = uni.getStorageSync(STORAGE_KEYS.auth)
    return cache && typeof cache === 'object' ? cache : null
  } catch (e) {
    return null
  }
}

export function getToken() {
  const auth = readAuth()
  return auth && auth.token ? auth.token : ''
}

function clearStorage() {
  try {
    uni.removeStorageSync(STORAGE_KEYS.auth)
  } catch (e) {
    /* 忽略 */
  }
}

function handleUnauthorized(message) {
  clearStorage()
  try {
    uni.$emit('campus:logout')
  } catch (e) {
    /* 忽略 */
  }
  if (redirecting) return
  redirecting = true
  uni.showToast({ title: message || '登录已过期，请重新登录', icon: 'none' })
  setTimeout(() => {
    uni.reLaunch({
      url: '/pages/login/login',
      complete: () => {
        redirecting = false
      }
    })
  }, 500)
}

/**
 * 发起请求
 * @param {Object} options {url, method, data, auth, redirectOn401, timeout}
 * @returns {Promise<any>} 直接返回后端 data
 */
export function request(options = {}) {
  const {
    url,
    method = 'GET',
    data,
    auth = true,
    redirectOn401 = true,
    timeout = 12000
  } = options

  return new Promise((resolve, reject) => {
    const header = { 'Content-Type': 'application/json' }
    if (auth) {
      const token = getToken()
      if (token) header.Authorization = 'Bearer ' + token
    }
    uni.request({
      url: BASE_URL + (url.startsWith('/api') ? url : API_PREFIX + url),
      method,
      data,
      header,
      timeout,
      success: (res) => {
        const status = res.statusCode || 0
        const body = res.data
        const message = (body && body.message) || '请求失败（' + status + '）'
        if (status === 401) {
          if (redirectOn401) handleUnauthorized(message)
          else clearStorage()
          reject(new Error(message))
          return
        }
        if (status === 403) {
          reject(new Error(message || '没有权限执行该操作'))
          return
        }
        if (status >= 200 && status < 300) {
          resolve(body)
          return
        }
        reject(new Error(message))
      },
      fail: (err) => {
        const msg = (err && err.errMsg) || ''
        if (msg.indexOf('timeout') >= 0) {
          reject(new Error('请求超时，请检查后端服务是否已启动'))
          return
        }
        reject(new Error('网络异常，无法连接后端（' + BASE_URL + '）'))
      }
    })
  })
}

export function get(url, data, options = {}) {
  return request({ url, method: 'GET', data, ...options })
}

export function post(url, data, options = {}) {
  return request({ url, method: 'POST', data, ...options })
}

export function put(url, data, options = {}) {
  return request({ url, method: 'PUT', data, ...options })
}

export function del(url, data, options = {}) {
  return request({ url, method: 'DELETE', data, ...options })
}

/** 上传图片，返回 { url } */
export function uploadImage(filePath) {
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: BASE_URL + API_PREFIX + '/upload',
      filePath,
      name: 'file',
      header: { Authorization: 'Bearer ' + getToken() },
      success: (res) => {
        try {
          const body = JSON.parse(res.data)
          if (body && body.url) resolve(body)
          else reject(new Error((body && body.message) || '上传失败'))
        } catch (e) {
          reject(new Error('上传返回格式异常'))
        }
      },
      fail: () => reject(new Error('图片上传失败，请检查网络'))
    })
  })
}
