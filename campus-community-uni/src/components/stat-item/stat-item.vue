<template>
  <view class="stat-item" @click="$emit('click')">
    <text class="stat-value" :style="{ color: color || '#1f2430' }">{{ value }}</text>
    <text class="stat-label">{{ label }}</text>
  </view>
</template>

<script setup>
/** 统计数字（我的页面 / 活动统计） */
defineProps({
  label: { type: String, default: '' },
  value: { type: [String, Number], default: 0 },
  color: { type: String, default: '' }
})
defineEmits(['click'])
</script>

<style scoped>
.stat-item { flex: 1; display: flex; flex-direction: column; align-items: center; }
.stat-value { font-size: 36rpx; font-weight: 700; line-height: 1.2; }
.stat-label { margin-top: 4rpx; font-size: 22rpx; color: #8a94a6; }
</style>
