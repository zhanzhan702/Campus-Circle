<template>
  <view class="empty">
    <text class="empty-icon">{{ icon }}</text>
    <text class="empty-title">{{ title }}</text>
    <text v-if="desc" class="empty-desc">{{ desc }}</text>
    <view v-if="actionText" class="btn btn-primary btn-sm empty-btn" @click="$emit('action')">
      {{ actionText }}
    </view>
  </view>
</template>

<script setup>
/**
 * 空状态：列表无数据 / 请求失败时统一展示
 */
defineProps({
  icon: { type: String, default: '📭' },
  title: { type: String, default: '暂无数据' },
  desc: { type: String, default: '' },
  actionText: { type: String, default: '' }
})
defineEmits(['action'])
</script>

<style scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 80rpx 40rpx;
}
.empty-icon {
  font-size: 80rpx;
  line-height: 1.2;
}
.empty-title {
  margin-top: 20rpx;
  font-size: 28rpx;
  color: #5b6577;
  font-weight: 500;
}
.empty-desc {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #a6b0bf;
  text-align: center;
  line-height: 1.6;
}
.empty-btn {
  margin-top: 30rpx;
  width: 240rpx;
}
</style>
