<template>
  <view class="activity-card fade-up" @click="$emit('click', activity)">
    <view class="cover-wrap">
      <image class="cover" :src="imageUrl(activity.cover)" mode="aspectFill"></image>
      <view class="status-tag" :class="statusMeta.cls">{{ statusMeta.label }}</view>
      <view v-if="activity.points" class="points-tag">+{{ activity.points }} 积分</view>
    </view>
    <view class="card-body">
      <text class="title">{{ activity.title }}</text>
      <view class="meta-row">
        <so-icon type="calendar" size="13" color="#9aa3b2"></so-icon>
        <text class="meta-text">{{ formatActivityTime(activity.startTime) }}</text>
        <text class="dot">·</text>
        <text class="meta-text">{{ activity.location }}</text>
      </view>
      <view v-if="categoryList.length" class="category-row">
        <view v-for="cat in categoryList" :key="cat.id || cat.name" class="category-chip">{{ cat.name }}</view>
      </view>
      <view class="foot-row">
        <view class="like-info">
          <so-icon :type="activity.liked ? 'heart-filled' : 'heart'" size="12" :color="activity.liked ? '#ef4444' : '#8a94a6'"></so-icon>
          <text class="like-text">{{ activity.likeCount || 0 }}</text>
        </view>
        <view class="signup-info">
          <so-icon type="person" size="12" color="#8a94a6"></so-icon>
          <text class="signup-text">
            {{ activity.signupCount }}{{ activity.maxParticipants ? ' / ' + activity.maxParticipants : '' }} 人报名
          </text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { ACTIVITY_STATUS } from '@/common/config'
import { formatActivityTime, imageUrl } from '@/common/format'

const props = defineProps({
  activity: { type: Object, required: true }
})
defineEmits(['click'])

const statusMeta = computed(() => {
  const key = props.activity.displayStatus || 'signup'
  return ACTIVITY_STATUS[key] || ACTIVITY_STATUS.signup
})
const categoryList = computed(() => {
  const list = props.activity.categories
  if (Array.isArray(list) && list.length) return list
  return props.activity.category ? [{ id: 0, name: props.activity.category }] : []
})
</script>

<style scoped>
.activity-card {
  background-color: #fff;
  border-radius: 24rpx;
  overflow: hidden;
  margin-bottom: 22rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05);
}
.cover-wrap { position: relative; height: 300rpx; }
.cover { width: 100%; height: 300rpx; background-color: #eef1f7; }
.status-tag {
  position: absolute; left: 20rpx; top: 20rpx;
  height: 40rpx; padding: 0 16rpx; border-radius: 20rpx;
  font-size: 22rpx; line-height: 40rpx;
}
.status-tag.tag-success { background-color: rgba(22, 163, 74, 0.92); color: #fff; }
.status-tag.tag-primary { background-color: rgba(59, 110, 246, 0.92); color: #fff; }
.status-tag.tag-warning { background-color: rgba(245, 158, 11, 0.92); color: #fff; }
.status-tag.tag-plain { background-color: rgba(100, 116, 139, 0.85); color: #fff; }
.points-tag {
  position: absolute; right: 20rpx; bottom: 18rpx;
  height: 40rpx; padding: 0 16rpx; border-radius: 20rpx;
  background-color: rgba(0, 0, 0, 0.45); color: #ffd166;
  font-size: 22rpx; line-height: 40rpx;
}
.card-body { padding: 22rpx 24rpx 24rpx; }
.title { display: block; font-size: 32rpx; font-weight: 700; color: #1f2430; }
.meta-row { display: flex; flex-direction: row; align-items: center; margin-top: 12rpx; }
.meta-text { margin-left: 8rpx; font-size: 23rpx; color: #8a94a6; }
.dot { margin: 0 8rpx; color: #c3cad6; }
.foot-row { display: flex; flex-direction: row; align-items: center; margin-top: 18rpx; }
.category-row { display: flex; flex-direction: row; flex-wrap: wrap; margin-top: 12rpx; }
.category-chip {
  height: 38rpx; padding: 0 14rpx; margin: 0 10rpx 8rpx 0; border-radius: 19rpx;
  background-color: #eaf1ff; color: #3b6ef6; font-size: 21rpx; line-height: 38rpx;
  white-space: nowrap; flex-shrink: 0;
}
.like-info { display: flex; flex-direction: row; align-items: center; flex-shrink: 0; }
.like-text { margin-left: 6rpx; font-size: 22rpx; color: #8a94a6; }
.signup-info { display: flex; flex-direction: row; align-items: center; margin-left: auto; flex-shrink: 0; }
.signup-text { margin-left: 6rpx; font-size: 22rpx; color: #8a94a6; white-space: nowrap; }
</style>
