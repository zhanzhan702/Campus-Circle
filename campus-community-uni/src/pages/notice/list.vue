<template>
  <view class="page">
    <view class="filter-row">
      <view
        v-for="item in filters"
        :key="item.key"
        class="filter-chip"
        :class="{ active: message.notifType === item.key }"
        @click="switchFilter(item.key)"
      >{{ item.label }}</view>
      <text class="read-all" @click="readAll">全部已读</text>
    </view>

    <view class="content">
      <skeleton-list v-if="loading && !message.notifications.length" :rows="3"></skeleton-list>
      <template v-else>
        <view v-if="!message.notifications.length" class="empty-wrap">
          <empty-state icon="🔔" title="暂无通知" desc="互动、报名、审核结果都会在这里提醒你"></empty-state>
        </view>
        <view v-else class="list-card">
          <view
            v-for="item in message.notifications"
            :key="item.id"
            class="notice-row"
            :class="{ unread: !item.isRead }"
            @click="openNotice(item)"
          >
            <view class="notice-icon" :style="{ backgroundColor: typeColor(item.type) + '1a' }">
              <so-icon :type="typeIcon(item.type)" size="18" :color="typeColor(item.type)"></so-icon>
            </view>
            <view class="notice-body">
              <view class="notice-top">
                <text class="notice-title">{{ item.title }}</text>
                <text class="notice-time">{{ relativeTime(item.createTime) }}</text>
              </view>
              <text class="notice-content">{{ item.content }}</text>
            </view>
            <view v-if="!item.isRead" class="dot"></view>
          </view>
        </view>
        <so-load-more
          v-if="message.notifications.length"
          :status="message.notifHasMore ? 'more' : 'noMore'"
          :texts="{ loading: '加载中…', more: '上拉加载更多', noMore: '没有更多通知了' }"
          @click="loadMore"
        ></so-load-more>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { relativeTime } from '@/common/format'
import { useMessageStore } from '@/stores/message'

const message = useMessageStore()
const loading = ref(false)
const filters = [
  { key: '', label: '全部' },
  { key: 'activity', label: '活动' },
  { key: 'social', label: '互动' },
  { key: 'admin', label: '审核' },
  { key: 'system', label: '系统' }
]

onLoad(() => {
  load(true)
})

onPullDownRefresh(async () => {
  await load(true)
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  loadMore()
})

async function load(reset = false) {
  loading.value = true
  try {
    await message.fetchNotifications({ reset })
  } catch (e) {
    /* 忽略 */
  } finally {
    loading.value = false
  }
}

function loadMore() {
  if (message.notifHasMore) load()
}

function switchFilter(key) {
  message.notifType = key
  load(true)
}

async function readAll() {
  try {
    await message.markAllRead()
    uni.showToast({ title: '已全部标记为已读', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: e.message, icon: 'none' })
  }
}

async function openNotice(item) {
  if (!item.isRead) await message.markRead(item.id).catch(() => {})
  if (item.refType === 'post' && item.refId) {
    uni.navigateTo({ url: '/pages/post/detail?id=' + item.refId })
  } else if (item.refType === 'activity' && item.refId) {
    uni.navigateTo({ url: '/pages/activity/detail?id=' + item.refId })
  }
}

function typeIcon(type) {
  const map = { system: 'info', activity: 'calendar', social: 'chatbubble', admin: 'staff', points: 'medal' }
  return map[type] || 'notification'
}

function typeColor(type) {
  const map = { system: '#3b6ef6', activity: '#16a34a', social: '#db2777', admin: '#f59e0b', points: '#f97316' }
  return map[type] || '#3b6ef6'
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.filter-row { display: flex; flex-direction: row; align-items: center; padding: 20rpx 24rpx 0; overflow-x: auto; }
.filter-chip {
  height: 54rpx; padding: 0 22rpx; margin-right: 12rpx; border-radius: 27rpx;
  background-color: #fff; color: #5b6577; font-size: 23rpx; line-height: 54rpx; flex-shrink: 0;
}
.filter-chip.active { background-color: #3b6ef6; color: #fff; }
.read-all { margin-left: auto; font-size: 23rpx; color: #3b6ef6; flex-shrink: 0; }
.content { padding: 18rpx 24rpx 0; }
.list-card { background-color: #fff; border-radius: 24rpx; overflow: hidden; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.notice-row { display: flex; flex-direction: row; align-items: flex-start; padding: 24rpx; border-bottom: 1rpx solid #f6f8fb; position: relative; }
.notice-row:last-child { border-bottom: none; }
.notice-row.unread { background-color: #fafcff; }
.notice-icon { width: 70rpx; height: 70rpx; border-radius: 20rpx; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.notice-body { flex: 1; min-width: 0; margin-left: 16rpx; }
.notice-top { display: flex; flex-direction: row; align-items: center; }
.notice-title { font-size: 27rpx; font-weight: 600; color: #1f2430; }
.notice-time { margin-left: auto; font-size: 21rpx; color: #b6bfcc; }
.notice-content { display: block; margin-top: 6rpx; font-size: 24rpx; color: #8a94a6; line-height: 1.6; }
.dot { position: absolute; right: 18rpx; bottom: 26rpx; width: 14rpx; height: 14rpx; border-radius: 50%; background-color: #ef4444; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
