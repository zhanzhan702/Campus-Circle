<template>
  <view class="page">
    <view class="content">
      <view class="section-row">
        <text class="section-title">我发布的活动</text>
        <view class="head-actions">
          <text class="refresh" @click="loadActivities">刷新</text>
          <text v-if="selected && canDelete" class="delete-link" @click="removeActivity">删除活动</text>
        </view>
      </view>

      <skeleton-list v-if="loading" :rows="2"></skeleton-list>
      <template v-else>
        <view v-if="!activities.length" class="empty-wrap">
          <empty-state icon="📅" title="还没有发布活动" desc="点击右上角发布第一个活动" action-text="发布活动" @action="goPublish"></empty-state>
        </view>
        <scroll-view v-else scroll-x class="activity-scroll" :show-scrollbar="false">
          <view class="activity-row">
            <view
              v-for="item in activities"
              :key="item.id"
              class="activity-chip"
              :class="{ active: selected && selected.id === item.id }"
              @click="selectActivity(item)"
            >
              <text class="chip-title">{{ item.title }}</text>
              <text class="chip-meta">{{ item.signupCount }} 人报名</text>
            </view>
          </view>
        </scroll-view>

        <template v-if="selected">
          <view class="card">
            <text class="detail-title">{{ selected.title }}</text>
            <view class="detail-tags">
              <view class="tag tag-primary">{{ selected.category }}</view>
              <view class="tag tag-success">{{ selected.signupCount }} 人报名</view>
              <view v-if="selectedDetail && selectedDetail.signinCode" class="tag tag-warning">签到码 {{ selectedDetail.signinCode }}</view>
              <view v-else-if="selectedDetail && selectedDetail.needSignin" class="tag tag-plain">签到码未设置</view>
            </view>
            <text v-if="selectedDetail && selectedDetail.signinCode" class="code-tip">
              现场签到码：{{ selectedDetail.signinCode }}（仅活动创建教师与管理员可见，用于现场公布）
            </text>
            <text v-if="selectedDetail && !canDelete" class="code-tip muted-tip">
              报名已截止或活动已结束，不可删除
            </text>
            <view class="tab-bar">
              <view class="tab-item" :class="{ active: tab === 'list' }" @click="switchTab('list')">报名名单</view>
              <view class="tab-item" :class="{ active: tab === 'stat' }" @click="switchTab('stat')">签到统计</view>
            </view>

            <template v-if="tab === 'list'">
              <view v-if="!participants.length" class="empty-text">还没有学生报名</view>
              <view v-for="item in participants" :key="item.id" class="participant">
                <avatar-view :user="item.user" size="sm"></avatar-view>
                <view class="p-info">
                  <text class="p-name">{{ item.user.name }}</text>
                  <text class="p-meta">{{ item.user.className }} · {{ item.remark || '无备注' }}</text>
                </view>
                <view class="tag" :class="item.status === 'checked_in' ? 'tag-success' : 'tag-plain'">
                  {{ item.status === 'checked_in' ? '已签到' : '未签到' }}
                </view>
              </view>
            </template>

            <template v-else>
              <view class="stat-grid">
                <view class="stat-cell">
                  <text class="stat-value">{{ stats.signupCount || 0 }}</text>
                  <text class="stat-label">报名人数</text>
                </view>
                <view class="stat-cell">
                  <text class="stat-value" style="color: #16a34a">{{ stats.checkedInCount || 0 }}</text>
                  <text class="stat-label">已签到</text>
                </view>
                <view class="stat-cell">
                  <text class="stat-value" style="color: #f59e0b">{{ stats.notCheckedCount || 0 }}</text>
                  <text class="stat-label">未签到</text>
                </view>
                <view class="stat-cell">
                  <text class="stat-value" style="color: #7c3aed">{{ stats.rate || 0 }}%</text>
                  <text class="stat-label">签到率</text>
                </view>
              </view>
            </template>
          </view>
        </template>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { get } from '@/utils/request'
import { useActivityStore } from '@/stores/activity'
import { useUiStore } from '@/stores/ui'

const activityStore = useActivityStore()
const ui = useUiStore()

const activities = ref([])
const selected = ref(null)
const selectedDetail = ref(null)
const participants = ref([])
const stats = ref({})
const tab = ref('list')
const loading = ref(true)
let targetId = 0

function parseTime(value) {
  if (!value) return 0
  const t = new Date(String(value).replace(' ', 'T')).getTime()
  return Number.isFinite(t) ? t : 0
}

// 与后端规则一致：报名未截止且活动未结束才允许删除
const canDelete = computed(() => {
  const d = selectedDetail.value
  if (!selected.value || !d) return false
  if (d.status === 'closed') return false
  const now = Date.now()
  if (d.signupDeadline && now > parseTime(d.signupDeadline)) return false
  if (d.endTime && now > parseTime(d.endTime)) return false
  return true
})

onLoad((options) => {
  targetId = Number(options.id || 0)
})

onShow(() => {
  loadActivities()
})

async function loadActivities() {
  loading.value = true
  try {
    await activityStore.fetchMyActivities()
    activities.value = activityStore.myActivities || []
    if (selected.value) {
      const refreshed = activities.value.find((item) => item.id === selected.value.id)
      if (refreshed) {
        selected.value = refreshed
        loadDetail(refreshed.id)
        loadParticipants(refreshed.id)
        loadStatistics(refreshed.id)
        return
      }
      // 选中的活动已不存在（被删除）
      selected.value = null
      selectedDetail.value = null
      participants.value = []
      stats.value = {}
    }
    if (activities.value.length) {
      const target = activities.value.find((item) => item.id === targetId) || activities.value[0]
      selectActivity(target)
    }
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

async function selectActivity(item) {
  selected.value = item
  selectedDetail.value = null
  await Promise.all([loadDetail(item.id), loadParticipants(item.id), loadStatistics(item.id)])
}

async function loadDetail(id) {
  try {
    selectedDetail.value = await get('/api/activities/' + id)
  } catch (e) {
    selectedDetail.value = null
  }
}

async function loadParticipants(id) {
  try {
    participants.value = (await get('/api/activities/' + id + '/participants')) || []
  } catch (e) {
    participants.value = []
  }
}

async function loadStatistics(id) {
  try {
    stats.value = (await get('/api/activities/' + id + '/statistics')) || {}
  } catch (e) {
    stats.value = {}
  }
}

function switchTab(value) {
  tab.value = value
}

function removeActivity() {
  if (!selected.value || !canDelete.value) return
  const act = selected.value
  uni.showModal({
    title: '删除活动',
    content: '确定删除「' + act.title + '」？删除后已报名学生将收到活动取消通知，报名、收藏、评价记录一并清除，且不可恢复。',
    confirmText: '删除',
    confirmColor: '#ef4444',
    success: async (res) => {
      if (!res.confirm) return
      try {
        const result = await activityStore.removeActivity(act.id)
        ui.toast('活动已删除' + (result && result.notified ? '，已通知 ' + result.notified + ' 位报名学生' : ''))
        selected.value = null
        selectedDetail.value = null
        participants.value = []
        stats.value = {}
        targetId = 0
        await loadActivities()
      } catch (e) {
        ui.toast(e.message)
      }
    }
  })
}

function goPublish() {
  uni.navigateTo({ url: '/pages/teacher/activity-edit' })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.section-row { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 16rpx; }
.section-title { font-size: 30rpx; font-weight: 700; color: #1f2430; }
.refresh { font-size: 23rpx; color: #3b6ef6; }
.head-actions { display: flex; flex-direction: row; align-items: center; }
.delete-link { margin-left: 24rpx; font-size: 23rpx; color: #ef4444; font-weight: 500; }
.muted-tip { color: #9aa3b2; }
.activity-scroll { width: 100%; white-space: nowrap; margin-bottom: 18rpx; }
.activity-row { display: inline-flex; flex-direction: row; }
.activity-chip { display: inline-flex; flex-direction: column; width: 260rpx; flex-shrink: 0; padding: 16rpx 20rpx; margin-right: 14rpx; border-radius: 18rpx; background-color: #fff; border: 2rpx solid transparent; box-sizing: border-box; }
.activity-chip.active { border-color: #3b6ef6; background-color: #eaf1ff; }
.chip-title { font-size: 24rpx; font-weight: 600; color: #1f2430; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 100%; }
.chip-meta { margin-top: 4rpx; font-size: 20rpx; color: #9aa3b2; white-space: nowrap; }
.card { background-color: #fff; border-radius: 24rpx; padding: 26rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.detail-title { font-size: 30rpx; font-weight: 700; color: #1f2430; }
.detail-tags { display: flex; flex-direction: row; flex-wrap: wrap; margin-top: 14rpx; }
.code-tip { display: block; margin-top: 6rpx; font-size: 22rpx; color: #b45309; }
.detail-tags .tag { margin: 0 12rpx 8rpx 0; }
.tab-bar { display: flex; flex-direction: row; background-color: #f5f7fb; border-radius: 16rpx; padding: 6rpx; margin: 18rpx 0; }
.tab-item { flex: 1; height: 62rpx; display: flex; align-items: center; justify-content: center; font-size: 25rpx; color: #5b6577; border-radius: 12rpx; }
.tab-item.active { background-color: #fff; color: #3b6ef6; font-weight: 600; }
.participant { display: flex; flex-direction: row; align-items: center; padding: 18rpx 0; border-bottom: 1rpx solid #f6f8fb; }
.participant:last-child { border-bottom: none; }
.p-info { flex: 1; min-width: 0; margin-left: 14rpx; }
.p-name { display: block; font-size: 26rpx; color: #1f2430; font-weight: 500; }
.p-meta { display: block; margin-top: 4rpx; font-size: 21rpx; color: #9aa3b2; }
.stat-grid { display: flex; flex-direction: row; padding: 10rpx 0; }
.stat-cell { flex: 1; display: flex; flex-direction: column; align-items: center; }
.stat-value { font-size: 38rpx; font-weight: 700; color: #3b6ef6; }
.stat-label { margin-top: 4rpx; font-size: 21rpx; color: #9aa3b2; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
.empty-text { padding: 40rpx 0; text-align: center; font-size: 24rpx; color: #a6b0bf; }
</style>
