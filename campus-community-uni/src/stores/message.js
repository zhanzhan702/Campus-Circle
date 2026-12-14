/**
 * 消息 Store：私信会话 / 系统通知 / 未读数
 */
import { defineStore } from 'pinia'
import { get, post } from '@/utils/request'
import { useUiStore } from '@/stores/ui'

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
    loaded: false
  }),

  getters: {
    hasConversations: (state) => state.conversations.length > 0,
    hasNotifications: (state) => state.notifications.length > 0
  },

  actions: {
    async refreshUnread() {
      try {
        const [msg, notif] = await Promise.all([
          get('/api/messages/unread-count'),
          get('/api/notifications/unread-count')
        ])
        this.unreadMessages = msg.count || 0
        this.unreadNotifications = notif.count || 0
        useUiStore().setUnread(this.unreadMessages, this.unreadNotifications)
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
