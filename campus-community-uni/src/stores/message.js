/**
 * 消息 Store：私信会话 / 系统通知 / 未读数
 */
import { defineStore } from 'pinia'
import { get, post } from '@/utils/request'
import { useUiStore } from '@/stores/ui'
import { connectSocket, onSocketEvent } from '@/utils/socket'

export const useMessageStore = defineStore('message', {
  state: () => ({
    conversations: [],
    notifications: [],
    notifPage: 0,
    notifTotal: 0,
    notifHasMore: true,
    notifType: '',
    unreadMessages: 0,
    unreadNotifications: 0,
    socketInitialized: false,
    loaded: false
  }),

  getters: {
    hasConversations: (state) => state.conversations.length > 0,
    hasNotifications: (state) => state.notifications.length > 0
  },

  actions: {
    applyUnreadCounts(unreadMessages, unreadNotifications) {
      this.unreadMessages = Number(unreadMessages) || 0
      this.unreadNotifications = Number(unreadNotifications) || 0
      useUiStore().setUnread(this.unreadMessages, this.unreadNotifications)
    },

    /**
     * 初始化 WebSocket 实时通道（幂等）：
     * - connected：连接建立，校准未读数
     * - message：收到私信，更新未读 + 刷新会话摘要
     * - notification：收到系统通知，更新未读 + 插入当前通知列表
     * - unread：打开会话/标记已读后，其他标签页的红点同步
     */
    initSocket() {
      if (!this.socketInitialized) {
        this.socketInitialized = true
        onSocketEvent('connected', (data) => {
          this.applyUnreadCounts(data.unreadMessages, data.unreadNotifications)
        })
        onSocketEvent('unread', (data) => {
          this.applyUnreadCounts(data.unreadMessages, data.unreadNotifications)
        })
        onSocketEvent('message', (data) => {
          this.applyUnreadCounts(data.unreadMessages, data.unreadNotifications)
          if (this.conversations.length) {
            this.fetchConversations().catch(() => {})
          }
        })
        onSocketEvent('notification', (data) => {
          this.applyUnreadCounts(data.unreadMessages, data.unreadNotifications)
          const n = data.notification
          // notifPage > 0 表示通知列表至少加载过一次（空列表也算），才需要就地插入
          if (!n || this.notifPage < 1) return
          if (this.notifType && this.notifType !== n.type) return
          if (this.notifications.some((item) => item.id === n.id)) return
          this.notifications.unshift(n)
          this.notifTotal += 1
          this.notifHasMore = this.notifications.length < this.notifTotal
        })
      }
      connectSocket()
    },

    async refreshUnread() {
      try {
        const [msg, notif] = await Promise.all([
          get('/api/messages/unread-count'),
          get('/api/notifications/unread-count')
        ])
        this.applyUnreadCounts(msg.count || 0, notif.count || 0)
      } catch (e) {
        /* 未登录时忽略 */
      }
    },

    async fetchConversations() {
      const list = await get('/api/messages/conversations')
      this.conversations = list || []
      await this.refreshUnread()
      return this.conversations
    },

    async fetchNotifications(options = {}) {
      const { reset = false } = options
      const page = reset ? 1 : this.notifPage + 1
      const res = await get('/api/notifications', {
        page,
        pageSize: 15,
        type: this.notifType || undefined
      })
      const list = res.list || []
      this.notifications = reset ? list : this.notifications.concat(list)
      this.notifPage = page
      this.notifTotal = res.total || 0
      this.notifHasMore = this.notifications.length < this.notifTotal
      return this.notifications
    },

    async markRead(id) {
      await post('/api/notifications/' + id + '/read')
      const item = this.notifications.find((n) => n.id === id)
      if (item) item.isRead = true
      await this.refreshUnread()
    },

    async markAllRead() {
      await post('/api/notifications/read-all')
      this.notifications.forEach((n) => (n.isRead = true))
      await this.refreshUnread()
    },

    async openConversationWith(userId) {
      const res = await post('/api/messages/conversations/with/' + userId)
      return res
    },

    async fetchMessages(conversationId, options = {}) {
      const { page = 1, pageSize = 50 } = options
      const res = await get('/api/messages/conversations/' + conversationId + '/messages', { page, pageSize })
      await this.refreshUnread()
      if (Array.isArray(res)) return res
      return (res && res.list) || []
    },

    async sendMessage(conversationId, payload) {
      const res = await post('/api/messages/conversations/' + conversationId + '/messages', payload)
      await this.refreshUnread()
      return res
    }
  }
})
