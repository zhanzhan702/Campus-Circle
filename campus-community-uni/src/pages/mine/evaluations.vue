<template>
  <view class="page">
    <view class="content">
      <skeleton-list v-if="loading" :rows="2"></skeleton-list>
      <template v-else>
        <view v-if="!list.length" class="empty-wrap">
          <empty-state icon="⭐" title="还没有评价记录" desc="签到参加活动后可以发表评价"></empty-state>
        </view>
        <view v-for="item in list" :key="item.id" class="eval-card">
          <view class="eval-head">
            <text class="activity-title" @click="openActivity(item)">{{ item.activityTitle }}</text>
            <rating-stars :model-value="item.score" readonly :size="15"></rating-stars>
          </view>
          <text class="eval-content">{{ item.content || '默认好评' }}</text>
          <text class="eval-time">{{ relativeTime(item.createTime) }}</text>
        </view>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { relativeTime } from '@/common/format'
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
    list.value = (await activityStore.fetchMyEvaluations()) || []
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

function openActivity(item) {
  uni.navigateTo({ url: '/pages/activity/detail?id=' + item.activityId })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.eval-card { background-color: #fff; border-radius: 24rpx; padding: 24rpx; margin-bottom: 18rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.eval-head { display: flex; flex-direction: row; align-items: center; justify-content: space-between; }
.activity-title { font-size: 28rpx; font-weight: 600; color: #1f2430; }
.eval-content { display: block; margin-top: 10rpx; font-size: 25rpx; color: #5b6577; line-height: 1.6; }
.eval-time { display: block; margin-top: 10rpx; font-size: 21rpx; color: #b6bfcc; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
