<template>
  <view class="page">
    <view v-if="loading" class="loading-wrap">
      <skeleton-list :rows="2"></skeleton-list>
    </view>

    <template v-else-if="detail">
      <view class="cover-wrap">
        <image class="cover" :src="imageUrl(detail.cover)" mode="aspectFill"></image>
        <view class="status-badge" :class="statusMeta.cls">{{ statusMeta.label }}</view>
      </view>

      <view class="content">
        <view class="main-card">
          <text class="title">{{ detail.title }}</text>
          <view class="meta-row">
            <so-icon type="calendar" size="14" color="#8a94a6"></so-icon>
            <text class="meta-text">{{ formatDateTime(detail.startTime) }} 至 {{ formatActivityTime(detail.endTime) }}</text>
          </view>
          <view class="meta-row">
            <so-icon type="location" size="14" color="#8a94a6"></so-icon>
            <text class="meta-text">{{ detail.location }}</text>
          </view>
          <view class="meta-row">
            <so-icon type="staff" size="14" color="#8a94a6"></so-icon>
            <text class="meta-text">{{ detail.publisher }} · {{ detail.organizer }} · 指导老师 {{ detail.guideName }}</text>
          </view>
          <view class="tag-row">
            <view v-for="cat in detailCategories" :key="cat.id || cat.name" class="tag tag-primary">{{ cat.name }}</view>
            <view class="tag tag-success">+{{ detail.points }} 积分</view>
            <view v-if="detail.needSignin" class="tag tag-warning">需签到</view>
            <view v-if="makeupStatus === 'approved'" class="tag tag-makeup">已补签</view>
            <view v-if="isManager && detail.signinCode" class="tag tag-danger">签到码 {{ detail.signinCode }}</view>
          </view>
          <view class="count-row">
            <text class="signup-count">{{ detail.signupCount }} 人已报名{{ detail.maxParticipants ? ' / 限 ' + detail.maxParticipants : '' }}</text>
          </view>
        </view>

        <view class="main-card">
          <view class="section-title">活动介绍</view>
          <text class="content-text">{{ detail.content || detail.intro }}</text>
          <view v-if="detail.images && detail.images.length > 1" class="gallery">
            <image
              v-for="(img, index) in detail.images.slice(1)"
              :key="index"
              class="gallery-image"
              :src="imageUrl(img)"
              mode="aspectFill"
              @click="previewImage(index)"
            ></image>
          </view>
        </view>

        <!-- 评价 -->
        <view class="main-card">
          <view class="section-row">
            <text class="section-title">活动评价</text>
            <text class="avg-score" v-if="detail.averageScore">{{ detail.averageScore }} 分</text>
          </view>
          <view v-if="!evaluations.length" class="empty-text">还没有评价，签到后可发表评价</view>
          <view v-for="item in evaluations" :key="item.id" class="eval-item">
            <avatar-view :user="item.user" size="sm"></avatar-view>
            <view class="eval-body">
              <view class="eval-top">
                <text class="eval-name">{{ item.user.name }}</text>
                <rating-stars :model-value="item.score" readonly :size="14"></rating-stars>
                <text class="eval-time">{{ relativeTime(item.createTime) }}</text>
              </view>
              <text class="eval-content">{{ item.content || '默认好评' }}</text>
            </view>
          </view>
        </view>

        <view class="page-bottom-space"></view>
      </view>

      <view class="bottom-bar">
        <view class="bottom-action" @click="toggleLike">
          <so-icon :type="detail.liked ? 'heart-filled' : 'heart'" size="20" :color="detail.liked ? '#ef4444' : '#5b6577'"></so-icon>
          <text class="bottom-text" :style="{ color: detail.liked ? '#ef4444' : '#5b6577' }">{{ detail.likeCount || 0 }}</text>
        </view>
        <view class="bottom-action" @click="toggleFavorite">
          <so-icon :type="detail.favorited ? 'star-filled' : 'star'" size="20" :color="detail.favorited ? '#f59e0b' : '#5b6577'"></so-icon>
          <text class="bottom-text">收藏</text>
        </view>
        <view class="bottom-action" @click="startChat">
          <so-icon type="chatbubble" size="18" color="#5b6577"></so-icon>
          <text class="bottom-text">咨询</text>
        </view>
        <view v-if="isOwner" class="manager-actions">
          <view v-if="canDeleteActivity" class="btn btn-danger btn-sm delete-btn" @click="removeActivity">删除</view>
          <view class="btn btn-ghost btn-sm manage-btn" @click="goManage">签到情况</view>
        </view>
        <template v-else>
          <view
            class="btn btn-sm manage-btn"
            :class="[studentAction.cls, { 'btn-disabled': studentAction.disabled }]"
            @click="handleStudentAction"
          >{{ studentAction.text }}</view>
        </template>
      </view>
    </template>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { get, post, del } from '@/utils/request'
import { ACTIVITY_STATUS } from '@/common/config'
import { formatDateTime, formatActivityTime, imageUrl, relativeTime } from '@/common/format'
import { useActivityStore } from '@/stores/activity'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'
import { useUiStore } from '@/stores/ui'

const activityStore = useActivityStore()
const auth = useAuthStore()
const message = useMessageStore()
const ui = useUiStore()

const id = ref(0)
const detail = ref(null)
const evaluations = ref([])
const loading = ref(true)

const statusMeta = computed(() => {
  const key = detail.value ? detail.value.displayStatus : 'signup'
  return ACTIVITY_STATUS[key] || ACTIVITY_STATUS.signup
})
const isManager = computed(() => auth.isTeacher || auth.isAdmin)
const enrollmentStatus = computed(() => {
  if (!detail.value || !detail.value.enrollment) return ''
  return detail.value.enrollment.status
})
function parseTime(value) {
  if (!value) return 0
  const t = new Date(String(value).replace(' ', 'T')).getTime()
  return Number.isFinite(t) ? t : 0
}

// 仅活动创建教师/管理员可删除；报名未截止且活动未结束时允许删除
const canDeleteActivity = computed(() => {
  const d = detail.value
  if (!d || !isManager.value) return false
  if (!auth.isAdmin && !(d.creator && d.creator.id === auth.userId)) return false
  if (d.status === 'closed') return false
  const now = Date.now()
  if (d.signupDeadline && now > parseTime(d.signupDeadline)) return false
  if (d.endTime && now > parseTime(d.endTime)) return false
  return true
})

// 活动创建者（或管理员）即为「负责人」：底部显示删除 / 签到情况
const isOwner = computed(() => {
  const d = detail.value
  if (!d || !isManager.value) return false
  return auth.isAdmin || !!(d.creator && d.creator.id === auth.userId)
})

// 学生操作按钮的统一状态机（与「我的活动」列表保持一致）：
// 报名截止前取消报名 → 截止后签到（未开始禁用）→ 签到后评价（未结束禁用）→ 已评价；活动结束后未签到 → 待补签 → 补签审核中 → 已补签/未参与
const makeupStatus = computed(() => (detail.value && detail.value.enrollment && detail.value.enrollment.makeupStatus) || '')
const detailCategories = computed(() => {
  const d = detail.value
  if (!d) return []
  if (Array.isArray(d.categories) && d.categories.length) return d.categories
  return d.category ? [{ id: 0, name: d.category }] : []
})

const studentAction = computed(() => {
  const d = detail.value
  if (!d || isOwner.value) return { type: 'none', text: '', cls: 'btn-plain', disabled: true }
  const now = Date.now()
  const start = parseTime(d.startTime)
  const end = parseTime(d.endTime)
  const deadline = parseTime(d.signupDeadline)
  const status = d.enrollment ? d.enrollment.status : ''
  const makeup = d.enrollment ? d.enrollment.makeupStatus : ''
  if (status === 'checked_in') {
    if (d.evaluated) return { type: 'none', text: '已评价', cls: 'btn-plain', disabled: true }
    if (now < end) return { type: 'evaluate', text: '去评价', cls: 'btn-primary', disabled: true }
    return { type: 'evaluate', text: '去评价', cls: 'btn-primary', disabled: false }
  }
  if (d.enrolled) {
    if (now < deadline) return { type: 'cancel', text: '取消报名', cls: 'btn-plain', disabled: false }
    if (!d.needSignin) return { type: 'none', text: '已报名', cls: 'btn-plain', disabled: true }
    if (now < start) return { type: 'signin', text: '去签到', cls: 'btn-primary', disabled: true }
    if (now <= end) return { type: 'signin', text: '去签到', cls: 'btn-primary', disabled: false }
    if (makeup === 'pending') return { type: 'none', text: '补签审核中', cls: 'btn-plain', disabled: true }
    if (makeup === 'rejected') return { type: 'none', text: '未参与', cls: 'btn-plain', disabled: true }
    return { type: 'makeup', text: '待补签', cls: 'btn-warning', disabled: false }
  }
  if (d.displayStatus === 'signup') return { type: 'signup', text: '立即报名', cls: 'btn-primary', disabled: false }
  if (d.displayStatus === 'ongoing') return { type: 'none', text: '报名已截止', cls: 'btn-plain', disabled: true }
  return { type: 'none', text: '已结束', cls: 'btn-plain', disabled: true }
})

function handleStudentAction() {
  const action = studentAction.value
  if (!action || action.disabled) return
  if (action.type === 'signup') goSignup()
  else if (action.type === 'cancel') cancelEnroll()
  else if (action.type === 'signin') goSignin()
  else if (action.type === 'evaluate') goEvaluate()
  else if (action.type === 'makeup') goMakeup()
}

onLoad((options) => {
  id.value = Number(options.id || 0)
  load()
})

onShow(() => {
  if (detail.value) load()
})

async function load() {
  loading.value = true
  try {
    const data = await activityStore.fetchDetail(id.value)
    detail.value = data
    const list = await get('/api/activities/' + id.value + '/evaluations')
    evaluations.value = list || []
  } catch (e) {
    ui.toast(e.message)
    // 活动已被删除：提示后返回上一页，避免停留在空白页面
    if (e.message && e.message.indexOf('不存在') >= 0) {
      setTimeout(() => {
        const pages = getCurrentPages()
        if (pages.length > 1) uni.navigateBack()
        else uni.switchTab({ url: '/pages/activity/list' })
      }, 700)
    }
  } finally {
    loading.value = false
  }
}

function goSignup() {
  uni.navigateTo({ url: '/pages/activity/signup?id=' + id.value })
}

function goSignin() {
  uni.navigateTo({ url: '/pages/activity/signin?id=' + id.value })
}

function goEvaluate() {
  uni.navigateTo({ url: '/pages/activity/evaluate?id=' + id.value })
}

function goMakeup() {
  uni.navigateTo({ url: '/pages/activity/makeup?id=' + id.value })
}

function goManage() {
  uni.navigateTo({ url: '/pages/mine/enrollments?manage=' + id.value })
}

function removeActivity() {
  if (!canDeleteActivity.value) return
  const act = detail.value
  uni.showModal({
    title: '删除活动',
    content: '确定删除「' + act.title + '」？删除后已报名学生将收到活动取消通知，报名、收藏、评价记录一并清除，且不可恢复。',
    confirmText: '删除',
    confirmColor: '#ef4444',
    success: async (res) => {
      if (!res.confirm) return
      try {
        const result = await activityStore.removeActivity(id.value)
        ui.toast('活动已删除' + (result && result.notified ? '，已通知 ' + result.notified + ' 位报名学生' : ''))
        setTimeout(() => {
          const pages = getCurrentPages()
          if (pages.length > 1) uni.navigateBack()
          else uni.switchTab({ url: '/pages/activity/list' })
        }, 700)
      } catch (e) {
        ui.toast(e.message)
      }
    }
  })
}

async function toggleLike() {
  try {
    const res = await activityStore.toggleLike(id.value)
    detail.value.liked = res.liked
    detail.value.likeCount = res.likeCount
  } catch (e) {
    ui.toast(e.message)
  }
}

async function toggleFavorite() {
  try {
    const res = await post('/api/activities/' + id.value + '/favorite')
    detail.value.favorited = res.favorited
    ui.toast(res.favorited ? '已收藏' : '已取消收藏')
  } catch (e) {
    ui.toast(e.message)
  }
}

async function cancelEnroll() {
  const ok = await ui.confirm('确定取消报名「' + detail.value.title + '」吗？')
  if (!ok) return
  try {
    await del('/api/activities/' + id.value + '/enroll')
    detail.value.enrolled = false
    detail.value.enrollment = null
    detail.value.signupCount = Math.max(0, (detail.value.signupCount || 1) - 1)
    ui.toast('已取消报名')
  } catch (e) {
    ui.toast(e.message)
  }
}

async function startChat() {
  if (!detail.value || !detail.value.creator) return
  if (detail.value.creator.id === auth.userId) {
    ui.toast('这是你自己发布的活动')
    return
  }
  try {
    const conv = await message.openConversationWith(detail.value.creator.id)
    uni.navigateTo({
      url: '/pages/message/chat?id=' + conv.id + '&name=' + encodeURIComponent(detail.value.creator.name)
    })
  } catch (e) {
    ui.toast(e.message)
  }
}

function previewImage(index) {
  const urls = detail.value.images.slice(1).map(imageUrl)
  uni.previewImage({ urls, current: urls[index] })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; padding-bottom: 130rpx; }
.loading-wrap { padding: 24rpx; }
.cover-wrap { position: relative; height: 380rpx; }
.cover { width: 100%; height: 380rpx; background-color: #eef1f7; }
.status-badge {
  position: absolute; left: 24rpx; bottom: -18rpx;
  height: 48rpx; padding: 0 22rpx; border-radius: 24rpx;
  font-size: 24rpx; line-height: 48rpx; box-shadow: 0 6rpx 16rpx rgba(0, 0, 0, 0.12);
}
.status-badge.tag-success { background-color: #16a34a; color: #fff; }
.status-badge.tag-primary { background-color: #3b6ef6; color: #fff; }
.status-badge.tag-warning { background-color: #f59e0b; color: #fff; }
.status-badge.tag-plain { background-color: #64748b; color: #fff; }
.content { padding: 30rpx 24rpx 0; }
.main-card { background-color: #fff; border-radius: 24rpx; padding: 28rpx; margin-bottom: 20rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.title { display: block; font-size: 38rpx; font-weight: 700; color: #1f2430; line-height: 1.4; }
.meta-row { display: flex; flex-direction: row; align-items: center; margin-top: 14rpx; }
.meta-text { margin-left: 8rpx; font-size: 24rpx; color: #8a94a6; }
.tag-row { display: flex; flex-direction: row; flex-wrap: wrap; align-items: center; margin-top: 18rpx; }
.tag-row .tag { margin: 0 12rpx 8rpx 0; }
.count-row { display: flex; flex-direction: row; align-items: center; justify-content: flex-end; margin-top: 2rpx; }
.signup-count { font-size: 22rpx; color: #9aa3b2; white-space: nowrap; }
.section-title { font-size: 30rpx; font-weight: 700; color: #1f2430; }
.section-row { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 6rpx; }
.avg-score { font-size: 26rpx; color: #f59e0b; font-weight: 700; }
.content-text { display: block; margin-top: 14rpx; font-size: 27rpx; color: #2b3341; line-height: 1.8; white-space: pre-wrap; }
.gallery { display: flex; flex-wrap: wrap; margin-top: 18rpx; }
.gallery-image { width: 31.5%; height: 180rpx; border-radius: 14rpx; margin: 0 2.75% 12rpx 0; background-color: #eef1f7; }
.gallery-image:nth-child(3n) { margin-right: 0; }
.empty-text { padding: 30rpx 0; text-align: center; color: #a6b0bf; font-size: 24rpx; }
.eval-item { display: flex; flex-direction: row; padding: 18rpx 0; border-bottom: 1rpx solid #f6f8fb; }
.eval-item:last-child { border-bottom: none; }
.eval-body { flex: 1; min-width: 0; margin-left: 16rpx; }
.eval-top { display: flex; flex-direction: row; align-items: center; }
.eval-name { font-size: 25rpx; color: #3b6ef6; margin-right: 12rpx; }
.eval-time { margin-left: auto; font-size: 21rpx; color: #b6bfcc; }
.eval-content { display: block; margin-top: 6rpx; font-size: 25rpx; color: #5b6577; line-height: 1.6; }
.bottom-bar {
  position: fixed; left: 0; right: 0; bottom: 0;
  display: flex; flex-direction: row; align-items: center;
  background-color: #fff; padding: 16rpx 28rpx calc(16rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -6rpx 20rpx rgba(31, 41, 55, 0.06);
}
.bottom-action { display: flex; flex-direction: row; align-items: center; margin-right: 26rpx; }
.bottom-text { margin-left: 8rpx; font-size: 23rpx; color: #5b6577; }
.manage-btn { margin-left: auto; width: 210rpx; }
.manager-actions { margin-left: auto; display: flex; flex-direction: row; align-items: center; }
.manager-actions .manage-btn { margin-left: 12rpx; width: 150rpx; }
.delete-btn { width: 130rpx; }

@media screen and (min-width: 960px) {
  .cover-wrap { height: auto; }
  .cover { height: auto; aspect-ratio: 750 / 420; }
}

.tag-makeup { background-color: #e9f8ee; color: #16a34a; }
</style>
