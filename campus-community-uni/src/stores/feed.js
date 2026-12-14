/**
 * 动态广场 Store：列表分页、点赞/收藏、发布、话题
 */
import { defineStore } from 'pinia'
import { get, post } from '@/utils/request'

export const useFeedStore = defineStore('feed', {
  state: () => ({
    list: [],
    page: 0,
    pageSize: 10,
    total: 0,
    hasMore: true,
    loading: false,
    refreshing: false,
    loaded: false,
    topic: '',
    keyword: '',
    sort: 'latest',
    topics: [],
    error: ''
  }),

  getters: {
    hasData: (state) => state.list.length > 0,
    hotTopics: (state) => state.topics.slice(0, 8)
  },

  actions: {
    async fetch(options = {}) {
      const { reset = false } = options
      if (this.loading) return
      this.loading = true
      this.error = ''
      try {
        const page = reset ? 1 : this.page + 1
        const res = await get('/api/posts', {
          page,
          pageSize: this.pageSize,
          topic: this.topic || undefined,
          keyword: this.keyword || undefined,
          sort: this.sort
        })
        const list = res.list || []
        this.list = reset ? list : this.list.concat(list)
        this.page = page
        this.total = res.total || 0
        this.hasMore = this.list.length < this.total
        this.loaded = true
      } catch (err) {
        this.error = err.message
        if (!reset) uni.showToast({ title: err.message, icon: 'none' })
      } finally {
        this.loading = false
      }
    },

    async refresh() {
      this.refreshing = true
      await this.fetch({ reset: true })
      this.refreshing = false
    },

    async loadMore() {
      if (!this.hasMore || this.loading) return
      await this.fetch()
    },

    setTopic(topic) {
      this.topic = topic
      this.list = []
      this.loaded = false
      return this.fetch({ reset: true })
    },

    setKeyword(keyword) {
      this.keyword = keyword
      this.list = []
      this.loaded = false
      return this.fetch({ reset: true })
    },

    async fetchTopics() {
      const list = await get('/api/topics')
      this.topics = list || []
      return this.topics
    },

    async toggleLike(id) {
      const res = await post('/api/posts/' + id + '/like')
      const item = this.list.find((p) => p.id === id)
      if (item) {
        item.liked = res.liked
        item.likeCount = res.likeCount
      }
      return res
    },

    async toggleFavorite(id) {
      const res = await post('/api/posts/' + id + '/favorite')
      const item = this.list.find((p) => p.id === id)
      if (item) item.favorited = res.favorited
      return res
    },

    async publish(payload) {
      const post = await post('/api/posts', payload)
      // 新动态需要审核，审核通过后才出现在广场
      return post
    }
  }
})
