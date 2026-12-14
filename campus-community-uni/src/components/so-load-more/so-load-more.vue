<template>
  <view class="so-more" @click="handleClick">
    <view v-if="status === 'loading'" class="dot-row">
      <view class="dot dot-1"></view>
      <view class="dot dot-2"></view>
      <view class="dot dot-3"></view>
    </view>
    <view v-if="status === 'noMore'" class="line"></view>
    <text class="more-text">{{ currentText }}</text>
    <view v-if="status === 'noMore'" class="line"></view>
  </view>
</template>

<script>
/**
 * 列表加载状态组件（自研，替代 uni-ui 的 uni-load-more）
 *
 * status: loading 正在加载 / more 可上拉加载更多 / noMore 没有更多
 */
export default {
  name: 'SoLoadMore',
  props: {
    status: { type: String, default: 'more' },
    texts: {
      type: Object,
      default: () => ({
        loading: '正在加载…',
        more: '上拉加载更多',
        noMore: '没有更多了'
      })
    }
  },
  emits: ['click'],
  computed: {
    currentText() {
      if (this.status === 'loading') return this.texts.loading || '正在加载…'
      if (this.status === 'noMore') return this.texts.noMore || '没有更多了'
      return this.texts.more || '上拉加载更多'
    }
  },
  methods: {
    handleClick() {
      if (this.status === 'more') this.$emit('click')
    }
  }
}
</script>

<style scoped>
.so-more {
  display: flex;
  flex-direction: row;
  align-items: center;
  justify-content: center;
  padding: 28rpx 0;
}
.more-text {
  font-size: 23rpx;
  color: #9aa3b2;
  margin: 0 16rpx;
}
.line {
  width: 80rpx;
  height: 1rpx;
  background-color: #e8edf5;
}
.dot-row {
  display: flex;
  flex-direction: row;
  align-items: center;
  margin-right: 6rpx;
}
.dot {
  width: 10rpx;
  height: 10rpx;
  border-radius: 50%;
  background-color: #2f6fed;
  margin-right: 8rpx;
  animation: dot-bounce 1.1s ease-in-out infinite;
}
.dot-1 {
  animation-delay: 0s;
}
.dot-2 {
  animation-delay: 0.15s;
}
.dot-3 {
  animation-delay: 0.3s;
}
@keyframes dot-bounce {
  0%,
  60%,
  100% {
    transform: translateY(0);
    opacity: 0.4;
  }
  30% {
    transform: translateY(-8rpx);
    opacity: 1;
  }
}
</style>
