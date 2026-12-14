/**
 * 界面 Store：tabBar 徽标、全局提示
 */
import { defineStore } from 'pinia'

export const useUiStore = defineStore('ui', {
  state: () => ({
    unreadMessages: 0,
    unreadNotifications: 0
  }),

  getters: {
    messageBadge: (state) => {
      const total = state.unreadMessages + state.unreadNotifications
      if (!total) return ''
      return total > 99 ? '99+' : String(total)
    }
  },

  actions: {
    setUnread(messages, notifications) {
      this.unreadMessages = Number(messages) || 0
      this.unreadNotifications = Number(notifications) || 0
      this.applyBadge()
    },

    applyBadge() {
      const text = this.messageBadge
      if (!text) {
        uni.removeTabBarBadge({ index: 3, fail: () => {} })
        return
      }
      uni.setTabBarBadge({ index: 3, text, fail: () => {} })
    },

    toast(title, icon = 'none') {
      uni.showToast({ title: title || '', icon, duration: 1800 })
    },

    confirm(content, title = '提示') {
      return new Promise((resolve) => {
        uni.showModal({
          title,
          content,
          success: (res) => resolve(!!res.confirm)
        })
      })
    }
  }
})
