/**
 * 活动 Store：列表、详情、报名/取消、签到、评价、收藏
 */
import { defineStore } from 'pinia'
import { get, post, del } from '@/utils/request'

export const useActivityStore = defineStore('activity', {
  state: () => ({
    list: [],
    page: 0,
    pageSize: 10,
    total: 0,
    hasMore: true,
    loading: false,
    loaded: false,
    category: '',
    status: '',
    keyword: '',
    detail: null,
    detailId: 0,
    myEnrollments: [],
    myEvaluations: [],
    myActivities: [],
    categories: []
  }),

  getters: {
    hasData: (state) => state.list.length > 0
  },

  actions: {
    async fetch(options = {}) {
      const { reset = false } = options
      if (this.loading) return
      this.loading = true
      try {
        const page = reset ? 1 : this.page + 1
        const res = await get('/api/activities', {
          page,
          pageSize: this.pageSize,
          category: this.category || undefined,
          status: this.status || undefined,
          keyword: this.keyword || undefined
        })
        const list = res.list || []
        this.list = reset ? list : this.list.concat(list)
        this.page = page
        this.total = res.total || 0
        this.hasMore = this.list.length < this.total
        this.loaded = true
      } catch (err) {
        if (!reset) uni.showToast({ title: err.message, icon: 'none' })
      } finally {
        this.loading = false
      }
    },

    async loadMore() {
      if (!this.hasMore || this.loading) return
      await this.fetch()
    },

    refresh() {
      return this.fetch({ reset: true })
    },

    setFilter(patch) {
      Object.assign(this, patch)
      return this.fetch({ reset: true })
    },

    async fetchDetail(id) {
      const detail = await get('/api/activities/' + id)
      this.detail = detail
      this.detailId = id
      return detail
    },

    async fetchCategories() {
      if (this.categories.length) return this.categories
      const list = await get('/api/activity-categories')
      this.categories = list || []
      return this.categories
    },

    async enroll(id, remark) {
      const res = await post('/api/activities/' + id + '/enroll', { remark })
      if (this.detail && this.detail.id === id) {
        this.detail.enrolled = true
        this.detail.enrollment = res
        this.detail.signupCount = (this.detail.signupCount || 0) + 1
        this.detail.displayStatus = this.detail.displayStatus
      }
      return res
    },

    async cancel(id) {
      await del('/api/activities/' + id + '/enroll')
      if (this.detail && this.detail.id === id) {
        this.detail.enrolled = false
        this.detail.enrollment = null
        this.detail.signupCount = Math.max(0, (this.detail.signupCount || 1) - 1)
      }
    },

    async removeActivity(id) {
      const res = await del('/api/activities/' + id)
      // 同步清理本地缓存，避免列表/我的报名/收藏残留已删除活动
      this.list = this.list.filter((a) => a.id !== id)
      this.myActivities = this.myActivities.filter((a) => a.id !== id && a.activityId !== id)
      this.myEnrollments = this.myEnrollments.filter((e) => e.activityId !== id)
      if (this.detail && this.detail.id === id) {
        this.detail = null
        this.detailId = 0
      }
      return res
    },

    async checkin(id, code) {
      return post('/api/activities/' + id + '/checkin', { code })
    },

    async applyMakeup(id, payload) {
      return post('/api/activities/' + id + '/makeup', payload)
    },

    async fetchMakeupRequests(id) {
      return get('/api/activities/' + id + '/makeup-requests')
    },

    async reviewMakeup(id, enrollmentId, action) {
      return post('/api/activities/' + id + '/makeup-requests/' + enrollmentId + '/review', { action })
    },

    async evaluate(id, payload) {
      return post('/api/activities/' + id + '/evaluate', payload)
    },

    async toggleLike(id) {
      const res = await post('/api/activities/' + id + '/like')
      if (this.detail && this.detail.id === id) {
        this.detail.liked = res.liked
        this.detail.likeCount = res.likeCount
      }
      const item = this.list.find((a) => a.id === id)
      if (item) {
        item.liked = res.liked
        item.likeCount = res.likeCount
      }
      return res
    },

    async toggleFavorite(id) {
      const res = await post('/api/activities/' + id + '/favorite')
      if (this.detail && this.detail.id === id) this.detail.favorited = res.favorited
      const item = this.list.find((a) => a.id === id)
      if (item) item.favorited = res.favorited
      return res
    },

    async fetchParticipants(id) {
      return get('/api/activities/' + id + '/participants')
    },

    async fetchStatistics(id) {
      return get('/api/activities/' + id + '/statistics')
    },

    async publish(payload) {
      return post('/api/activities', payload)
    },

    async fetchMyEnrollments() {
      const list = await get('/api/my/enrollments')
      this.myEnrollments = list || []
      return this.myEnrollments
    },

    async fetchMyEvaluations() {
      const list = await get('/api/my/evaluations')
      this.myEvaluations = list || []
      return this.myEvaluations
    },

    async fetchMyActivities() {
      // 「我的活动」：我报名的（参与者）+ 我发布的（负责人）统一列表（含角色 / 阶段 / 签到评价状态）
      const list = await get('/api/my/activities')
      this.myActivities = list || []
      return this.myActivities
    }
  }
})
