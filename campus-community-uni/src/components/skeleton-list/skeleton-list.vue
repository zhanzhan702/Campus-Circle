<template>
  <view class="skeleton-list">
    <view v-for="n in rows" :key="n" class="sk-card">
      <view class="sk-top">
        <view class="skeleton sk-tag"></view>
        <view class="skeleton sk-time"></view>
      </view>
      <view class="skeleton sk-title"></view>
      <view class="sk-grid">
        <view class="skeleton sk-cell"></view>
        <view class="skeleton sk-cell"></view>
        <view class="skeleton sk-cell"></view>
      </view>
    </view>
  </view>
</template>

<script setup>
/**
 * 列表骨架屏：首次加载历史/性能列表时占位，减少白屏（动态 UI 元素）。
 */
defineProps({
  rows: { type: Number, default: 3 }
})
</script>

<style scoped>
.skeleton-list {
  width: 100%;
}
.sk-card {
  background-color: #ffffff;
  border-radius: 24rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.04);
}
.sk-top {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18rpx;
}
.sk-tag {
  width: 140rpx;
  height: 32rpx;
}
.sk-time {
  width: 120rpx;
  height: 24rpx;
}
.sk-title {
  width: 70%;
  height: 38rpx;
  margin-bottom: 22rpx;
}
.sk-grid {
  display: flex;
  flex-direction: row;
}
.sk-cell {
  flex: 1;
  height: 80rpx;
  margin-right: 16rpx;
  border-radius: 16rpx;
}
.sk-cell:last-child {
  margin-right: 0;
}
</style>
