/**
 * WebSocket 实时通道：私信、系统通知、未读数推送
 *
 * - 连接地址：ws://<当前主机>:3100/ws?token=<JWT>（由 BASE_URL 推导，手机局域网访问同样自动匹配）
 * - 断线自动重连（指数退避 1.5s → 30s）、25s 心跳 ping/pong
 * - 事件分发：onSocketEvent(type, handler) 返回取消监听函数；支持多订阅者
 * - 只作为「实时增强通道」：首屏加载、翻页、已读仍走 REST；离线/失败时 REST 兜底
 */
import { BASE_URL } from '@/common/config'
import { getToken } from '@/utils/request'

const listeners = new Map()
let task = null
let connected = false
let connecting = false
let manualClosed = false
let generation = 0
let retry = 0
let reconnectTimer = null
let heartbeatTimer = null

function socketUrl() {
  const wsBase = BASE_URL.replace(/^http/i, 'ws')
  return wsBase + '/ws?token=' + encodeURIComponent(getToken())
}

function emit(type, payload) {
  const set = listeners.get(type)
  if (!set) return
  set.forEach((handler) => {
    try {
      handler(payload)
    } catch (e) {
      console.error('[socket] 事件处理失败', type, e)
    }
  })
}

/**
 * 订阅某类服务端事件（connected / message / notification / unread / open）。
 * 返回取消订阅的函数。
 */
export function onSocketEvent(type, handler) {
  if (!listeners.has(type)) listeners.set(type, new Set())
  listeners.get(type).add(handler)
  return () => {
    const set = listeners.get(type)
    if (set) set.delete(handler)
  }
}

export function isSocketConnected() {
  return connected
}

export function connectSocket() {
  if (!getToken()) return
  if (task && (connected || connecting)) return
  manualClosed = false
  connecting = true
  const myGeneration = ++generation
  clearTimeout(reconnectTimer)
  reconnectTimer = null
  const attach = (current) => {
    if (myGeneration !== generation) {
      // 连接建立前已登出/重连，丢弃这次结果
      try {
        if (current && current.close) current.close({ code: 1000, reason: 'stale' })
      } catch (e) {
        /* 忽略 */
      }
      return
    }
    if (!current || typeof current.onOpen !== 'function') {
      handleDisconnect()
      return
    }
    task = current

    current.onOpen(() => {
      if (myGeneration !== generation) return
      connecting = false
      connected = true
      retry = 0
      startHeartbeat()
      // 重连成功后通知页面（connected 事件随后会带最新未读数）
      emit('open', {})
    })

    current.onMessage((res) => {
      if (myGeneration !== generation) return
      let data = res && res.data
      if (typeof data === 'string') {
        try {
          data = JSON.parse(data)
        } catch (e) {
          return
        }
      }
      if (!data || !data.type) return
      if (data.type === 'pong') return
      emit(data.type, data)
    })

    current.onClose(() => {
      if (myGeneration !== generation) return
      handleDisconnect()
    })

    current.onError(() => {
      if (myGeneration !== generation) return
      handleDisconnect()
    })
  }

  try {
    // 注意：uni-app H5 中只有传入 success/fail 回调的「回调风格」才同步返回 SocketTask；
    // 不传回调时返回的 Promise resolve 的是 undefined（拿不到任务对象），因此这里传回调并使用返回值。
    const result = uni.connectSocket({
      url: socketUrl(),
      success: () => {},
      fail: () => {
        if (myGeneration === generation) handleDisconnect()
      }
    })
    if (result && typeof result.then === 'function') {
      result.then(attach).catch(() => {
        if (myGeneration === generation) handleDisconnect()
      })
    } else {
      attach(result)
    }
  } catch (e) {
    if (myGeneration === generation) handleDisconnect()
  }
}

function handleDisconnect() {
  connecting = false
  connected = false
  stopHeartbeat()
  if (manualClosed) return
  scheduleReconnect()
}

function scheduleReconnect() {
  if (manualClosed || reconnectTimer) return
  retry += 1
  const delay = Math.min(30000, 1500 * Math.pow(2, Math.min(retry - 1, 4)))
  reconnectTimer = setTimeout(() => {
    reconnectTimer = null
    if (manualClosed || !getToken()) return
    connectSocket()
  }, delay)
}

function startHeartbeat() {
  stopHeartbeat()
  heartbeatTimer = setInterval(() => {
    if (!task || !connected) return
    try {
      task.send({ data: JSON.stringify({ type: 'ping' }) })
    } catch (e) {
      /* 下一次重连处理 */
    }
  }, 25000)
}

function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

export function closeSocket() {
  manualClosed = true
  generation += 1
  clearTimeout(reconnectTimer)
  reconnectTimer = null
  stopHeartbeat()
  connected = false
  connecting = false
  retry = 0
  const old = task
  task = null
  if (old) {
    try {
      old.close({ code: 1000, reason: 'logout' })
    } catch (e) {
      /* 忽略 */
    }
  }
}

// 401 自动登出时关闭长连接（退出登录按钮走 auth.logout()，那里同样会关闭）
if (typeof uni !== 'undefined' && uni.$on) {
  uni.$on('campus:logout', () => closeSocket())
}

// 调试用：浏览器控制台可执行 __campusSocketState() 查看实时连接状态
if (typeof window !== 'undefined') {
  window.__campusSocketState = () => ({
    connected,
    connecting,
    manualClosed,
    retry,
    generation,
    hasTask: !!task
  })
}
