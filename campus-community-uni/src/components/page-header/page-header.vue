<template>
  <view class="so-header">
    <view class="deco deco-1"></view>
    <view class="deco deco-2"></view>
    <view class="header-inner">
      <view v-if="showBack" class="back-btn" @click="handleBack">
        <so-icon type="left" size="18" color="#ffffff"></so-icon>
      </view>
      <view class="header-main">
        <view class="title-row">
          <text class="header-title">{{ title }}</text>
          <view v-if="badge" class="header-badge">{{ badge }}</view>
        </view>
        <text v-if="subtitle" class="header-subtitle">{{ subtitle }}</text>
      </view>
      <view class="header-extra">
        <slot></slot>
      </view>
    </view>
  </view>
</template>

<script setup>
/**
 * 页面头部（自定义导航栏）
 */
defineProps({
  title: { type: String, default: '' },
  subtitle: { type: String, default: '' },
  badge: { type: [String, Number], default: '' },
  showBack: { type: Boolean, default: false }
})

function handleBack() {
  const pages = getCurrentPages()
  if (pages.length > 1) uni.navigateBack()
  else uni.switchTab({ url: '/pages/index/index' })
}
</script>

<style scoped>
.so-header {
  position: relative;
  overflow: hidden;
  padding: calc(var(--status-bar-height, 0px) + 24rpx) 32rpx 34rpx;
  background: linear-gradient(135deg, #3b6ef6 0%, #5b8cff 55%, #8ab4ff 100%);
  border-radius: 0 0 36rpx 36rpx;
}
.deco { position: absolute; border-radius: 50%; background-color: rgba(255, 255, 255, 0.12); }
.deco-1 { width: 260rpx; height: 260rpx; right: -70rpx; top: -90rpx; }
.deco-2 { width: 160rpx; height: 160rpx; right: 120rpx; bottom: -80rpx; background-color: rgba(255, 255, 255, 0.08); }
.header-inner { position: relative; display: flex; flex-direction: row; align-items: flex-start; }
.back-btn {
  width: 56rpx; height: 56rpx; border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.18);
  display: flex; align-items: center; justify-content: center;
  margin-right: 18rpx; margin-top: 6rpx;
}
.header-main { flex: 1; min-width: 0; }
.title-row { display: flex; flex-direction: row; align-items: center; }
.header-title { font-size: 40rpx; font-weight: 700; color: #ffffff; line-height: 1.3; }
.header-badge {
  margin-left: 16rpx; min-width: 36rpx; height: 36rpx; padding: 0 12rpx;
  border-radius: 18rpx; background-color: rgba(255, 255, 255, 0.24);
  color: #fff; font-size: 22rpx; line-height: 36rpx; text-align: center;
}
.header-subtitle { display: block; margin-top: 8rpx; font-size: 24rpx; color: rgba(255, 255, 255, 0.82); }
.header-extra { margin-left: 18rpx; display: flex; flex-direction: row; align-items: center; }
</style>
