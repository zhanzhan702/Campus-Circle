<template>
  <view class="page">
    <view class="tab-bar">
      <view
        v-for="item in tabs"
        :key="item.key"
        class="tab-item"
        :class="{ active: status === item.key }"
        @click="switchStatus(item.key)"
      >{{ item.label }}</view>
    </view>

    <view class="content">
      <skeleton-list v-if="loading && !list.length" :rows="3"></skeleton-list>
      <template v-else>
        <view v-if="!list.length" class="empty-wrap">
          <empty-state icon="✅" title="暂无内容" :desc="'当前没有' + currentLabel + '的动态'"></empty-state>
        </view>
        <view v-for="item in list" :key="item.id" class="review-card">
          <view class="review-head">
            <avatar-view :user="item.user" size="sm"></avatar-view>
            <view class="head-info">
              <text class="name">{{ item.user.name }}</text>
              <text class="meta">{{ item.user.className }} · {{ relativeTime(item.createTime) }}</text>
            </view>
            <view class="tag" :class="statusMeta(item.status).cls">{{ statusMeta(item.status).label }}</view>
          </view>
          <text class="content-text">{{ item.content || '（仅图片）' }}</text>
          <image-grid v-if="item.images && item.images.length" :images="item.images"></image-grid>
        <view v-if="(item.topics && item.topics.length) || item.topic" class="topic-line">
          <text v-for="topic in (item.topics && item.topics.length ? item.topics : [{ name: item.topic }])" :key="topic.id || topic.name">#{{ topic.name }} </text>
        </view>
          <view class="action-row">
            <text class="action-time">{{ formatDateTime(item.createTime, true) }}</text>
            <view class="btn-group">
              <view v-if="item.status !== 'approved'" class="btn btn-primary btn-sm act" @click="review(item, 'approve')">通过</view>
              <view v-if="item.status !== 'hidden'" class="btn btn-plain btn-sm act" @click="review(item, 'hide')">隐藏</view>
              <view v-if="item.status !== 'rejected'" class="btn btn-danger btn-sm act" @click="review(item, 'reject')">驳回</view>
            </view>
          </view>
        </view>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { get, post } from '@/utils/request'
import { POST_STATUS } from '@/common/config'
import { formatDateTime, relativeTime } from '@/common/format'
import { useUiStore } from '@/stores/ui'

const ui = useUiStore()
const tabs = [
  { key: 'pending', label: '待审核' },
  { key: 'approved', label: '已通过' },
  { key: 'hidden', label: '已隐藏' },
  { key: 'rejected', label: '未通过' }
]
const status = ref('pending')
const list = ref([])
const loading = ref(false)

const currentLabel = computed(() => {
  const hit = tabs.find((t) => t.key === status.value)
  return hit ? hit.label : ''
})

onShow(() => {
  load()
})

function statusMeta(value) {
  return POST_STATUS[value] || POST_STATUS.pending
}

async function load() {
  loading.value = true
  try {
    const res = await get('/api/admin/posts', { status: status.value, page: 1, pageSize: 20 })
    list.value = res.list || []
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

function switchStatus(key) {
  status.value = key
  list.value = []
  load()
}

function review(item, action) {
  const labels = { approve: '通过', reject: '驳回', hide: '隐藏' }
  const needReason = action !== 'approve'
  if (!needReason) {
    doReview(item, action, '')
    return
  }
  uni.showModal({
    title: '填写' + labels[action] + '原因',
    editable: true,
    placeholderText: '请输入原因，将通过系统通知发给作者',
    success: async (res) => {
      if (!res.confirm) return
      doReview(item, action, res.content || '')
    }
  })
}

async function doReview(item, action, reason) {
  try {
    await post('/api/admin/posts/' + item.id + '/review', { action, reason })
    ui.toast('操作成功，已通知作者')
    load()
  } catch (e) {
    ui.toast(e.message)
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.tab-bar { display: flex; flex-direction: row; background-color: #fff; padding: 8rpx; margin: 22rpx 24rpx 0; border-radius: 20rpx; }
.tab-item { flex: 1; height: 66rpx; display: flex; align-items: center; justify-content: center; font-size: 25rpx; color: #5b6577; border-radius: 16rpx; }
.tab-item.active { background-color: #eaf1ff; color: #3b6ef6; font-weight: 600; }
.content { padding: 20rpx 24rpx 0; }
.review-card { background-color: #fff; border-radius: 24rpx; padding: 24rpx; margin-bottom: 20rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.review-head { display: flex; flex-direction: row; align-items: center; }
.head-info { flex: 1; min-width: 0; margin-left: 14rpx; }
.name { display: block; font-size: 26rpx; font-weight: 600; color: #1f2430; }
.meta { display: block; margin-top: 4rpx; font-size: 21rpx; color: #9aa3b2; }
.content-text { display: block; margin: 16rpx 0 12rpx; font-size: 27rpx; color: #2b3341; line-height: 1.65; white-space: pre-wrap; }
.topic-line { margin: 10rpx 0; font-size: 22rpx; color: #3b6ef6; }
.action-row { display: flex; flex-direction: row; align-items: center; margin-top: 18rpx; padding-top: 16rpx; border-top: 1rpx solid #f4f6fa; }
.action-time { font-size: 21rpx; color: #b6bfcc; }
.btn-group { margin-left: auto; display: flex; flex-direction: row; }
.act { margin-left: 12rpx; width: auto; padding: 0 26rpx; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
