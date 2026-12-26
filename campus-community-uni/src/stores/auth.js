/**
 * 登录态 Store（Pinia + 本地缓存持久化）
 */
import { defineStore } from 'pinia'
import { get, post, put } from '@/utils/request'
import { ROLES, STORAGE_KEYS } from '@/common/config'
import { closeSocket } from '@/utils/socket'

function readCache() {
  try {
    const cache = uni.getStorageSync(STORAGE_KEYS.auth)
    return cache && typeof cache === 'object' ? cache : null
  } catch (e) {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: '',
    user: null,
    loading: false,
    lastError: ''
  }),

  getters: {
    isLoggedIn: (state) => !!state.token && !!state.user,
    role: (state) => (state.user ? state.user.role : ''),
    roleLabel: (state) => ROLES[state.user ? state.user.role : ''] || '未登录',
    isStudent: (state) => !!state.user && state.user.role === 'student',
    isTeacher: (state) => !!state.user && state.user.role === 'teacher',
    isAdmin: (state) => !!state.user && state.user.role === 'admin',
    name: (state) => (state.user ? state.user.name : '同学'),
    avatarText: (state) => (state.user && state.user.name ? state.user.name.slice(0, 1) : '?'),
    avatarColor: (state) => (state.user && state.user.avatarColor) || '#3b6ef6',
    points: (state) => (state.user ? state.user.points : 0),
    userId: (state) => (state.user ? state.user.id : 0)
  },

  actions: {
    restore() {
      const cache = readCache()
      if (!cache || !cache.token) {
        // 本地缓存已失效/被清理时，同步清空 Pinia 内状态，避免仍被当成已登录
        this.token = ''
        this.user = null
        return false
      }
      this.token = cache.token
      this.user = cache.user || null
      return true
    },

    persist() {
      try {
        uni.setStorageSync(STORAGE_KEYS.auth, { token: this.token, user: this.user })
      } catch (e) {
        console.error('[auth] 持久化失败', e)
      }
    },

    async login(account, password) {
      this.loading = true
      this.lastError = ''
      try {
        const res = await post('/api/auth/login', { account, password }, { auth: false, redirectOn401: false })
        this.token = res.token
        this.user = res.user
        this.persist()
        return res.user
      } catch (err) {
        this.lastError = err.message
        throw err
      } finally {
        this.loading = false
      }
    },

    async register(payload) {
      this.loading = true
      this.lastError = ''
      try {
        const res = await post('/api/auth/register', payload, { auth: false, redirectOn401: false })
        this.token = res.token
        this.user = res.user
        this.persist()
        return res.user
      } catch (err) {
        this.lastError = err.message
        throw err
      } finally {
        this.loading = false
      }
    },

    async fetchMe() {
      if (!this.token) return null
      const user = await get('/api/auth/me')
      this.user = user
      this.persist()
      return user
    },

    async updateProfile(payload) {
      const user = await put('/api/auth/profile', payload)
      this.user = user
      this.persist()
      return user
    },

    logout() {
      this.token = ''
      this.user = null
      closeSocket()
      try {
        uni.removeStorageSync(STORAGE_KEYS.auth)
      } catch (e) {
        /* 忽略 */
      }
    }
  }
})
