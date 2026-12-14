<template>
  <view class="page">
    <view class="content">
      <skeleton-list v-if="loading" :rows="3"></skeleton-list>
      <template v-else>
        <view v-if="!list.length" class="empty-wrap">
          <empty-state icon="📅" title="还没有报名活动" desc="去活动页看看有没有感兴趣的活动" action-text="去看看" @action="goActivity"></empty-state>
        </view>
        <view v-for="item in list" :key="item.id" class="enroll-card">
          <view class="card-top" @click="openActivity(item)">
            <image class="cover" :src="imageUrl(item.cover)" mode="aspectFill"></image>
            <view class="info">
              <text class="title">{{ item.activityTitle }}</text>
              <text class="meta">{{ formatActivityTime(item.startTime) }} · {{ item.location }}</text>
              <view class="status-row">
                <view class="tag" :class="statusMeta(item).cls">{{ statusMeta(item).label }}</view>
                <text class="points">+{{ item.points }} 积分</text>
              </view>
            </view>
          </view>
          <view class="action-row">
            <view class="time-text">报名于 {{ relativeTime(item.createTime) }}</view>
            <view class="btn-group">
              <view v-if="item.enrollStatus === 'enrolled' && item.activityStatus !== 'finished'" class="btn btn-plain btn-sm" @click="cancel(item)">取消报名</view>
              <view v-if="item.enrollStatus === 'enrolled' && item.displayStatus === 'ongoing' && item.needSignin" class="btn btn-primary btn-sm" @click="goSignin(item)">去签到</view>
              <view v-if="item.enrollStatus === 'checked_in' && !item.evaluated" class="btn btn-primary btn-sm" @click="goEvaluate(item)">去评价</view>
              <view v-if="item.enrollStatus === 'checked_in' && item.evaluated" class="btn btn-plain btn-sm">已评价</view>
            </view>
          </view>
        </view>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { del, get } from '@/utils/request'
import { formatActivityTime, imageUrl, relativeTime } from '@/common/format'
import { useActivityStore } from '@/stores/activity'
import { useUiStore } from '@/stores/ui'

const activityStore = useActivityStore()
const ui = useUiStore()
const list = ref([])
const loading = ref(true)

onShow(() => {
  load()
})

async function load() {
  loading.value = true
  try {
    list.value = (await activityStore.fetchMyEnrollments()) || []
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

function statusMeta(item) {
  if (item.enrollStatus === 'checked_in') return { label: '已签到', cls: 'tag-success' }
  if (item.displayStatus === 'ongoing') return { label: '进行中', cls: 'tag-primary' }
  if (item.displayStatus === 'finished') return { label: '已结束', cls: 'tag-plain' }
  if (item.displayStatus === 'closed') return { label: '报名截止', cls: 'tag-warning' }
  return { label: '已报名', cls: 'tag-primary' }
}

function openActivity(item) {
  uni.navigateTo({ url: '/pages/activity/detail?id=' + item.activityId })
}

function goSignin(item) {
  uni.navigateTo({ url: '/pages/activity/signin?id=' + item.activityId })
}

function goEvaluate(item) {
  uni.navigateTo({ url: '/pages/activity/evaluate?id=' + item.activityId })
}

async function cancel(item) {
  const ok = await ui.confirm('确定取消报名「' + item.activityTitle + '」吗？')
  if (!ok) return
  try {
    await del('/api/activities/' + item.activityId + '/enroll')
    ui.toast('已取消报名')
    load()
  } catch (e) {
    ui.toast(e.message)
  }
}

function goActivity() {
  uni.switchTab({ url: '/pages/activity/list' })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.enroll-card { background-color: #fff; border-radius: 24rpx; padding: 24rpx; margin-bottom: 20rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.card-top { display: flex; flex-direction: row; }
.cover { width: 190rpx; height: 140rpx; border-radius: 16rpx; background-color: #eef1f7; }
.info { flex: 1; min-width: 0; margin-left: 18rpx; }
.title { display: block; font-size: 29rpx; font-weight: 600; color: #1f2430; }
.meta { display: block; margin-top: 8rpx; font-size: 22rpx; color: #8a94a6; }
.status-row { display: flex; flex-direction: row; align-items: center; margin-top: 12rpx; }
.points { margin-left: 12rpx; font-size: 21rpx; color: #f59e0b; }
.action-row { display: flex; flex-direction: row; align-items: center; margin-top: 18rpx; padding-top: 16rpx; border-top: 1rpx solid #f4f6fa; }
.time-text { font-size: 21rpx; color: #b6bfcc; }
.btn-group { margin-left: auto; display: flex; flex-direction: row; }
.btn-group .btn { margin-left: 12rpx; width: auto; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
