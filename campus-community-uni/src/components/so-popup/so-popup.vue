<template>
  <view v-if="visible" class="so-popup">
    <view class="so-popup-mask" @click="handleMaskClick"></view>
    <view class="so-popup-wrap" :class="'wrap-' + position">
      <view class="so-popup-panel" :class="'panel-' + position">
        <slot></slot>
      </view>
    </view>
  </view>
</template>

<script>
/**
 * 弹层组件（自研，替代 uni-ui 的 uni-popup）
 *
 * 支持底部弹出（分享面板）与居中弹出（修改密码对话框）两种形态，
 * 用纯 CSS 动画实现遮罩淡入与面板位移，H5 / 小程序表现一致。
 */
export default {
  name: 'SoPopup',
  props: {
    modelValue: { type: Boolean, default: false },
    position: { type: String, default: 'bottom' },
    maskClick: { type: Boolean, default: true }
  },
  emits: ['update:modelValue', 'close'],
  computed: {
    visible() {
      return this.modelValue
    }
  },
  methods: {
    handleMaskClick() {
      if (!this.maskClick) return
      this.$emit('update:modelValue', false)
      this.$emit('close')
    }
  }
}
</script>

<style scoped>
.so-popup {
  position: fixed;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  z-index: 999;
}
.so-popup-mask {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  background-color: rgba(17, 24, 39, 0.45);
  animation: mask-in 0.2s ease both;
}
.so-popup-wrap {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  display: flex;
  justify-content: center;
}
.wrap-bottom {
  align-items: flex-end;
}
.wrap-center {
  align-items: center;
}
.so-popup-panel {
  position: relative;
  width: 100%;
}
.panel-bottom {
  animation: slide-up 0.24s cubic-bezier(0.4, 0, 0.2, 1) both;
}
.panel-center {
  width: auto;
  animation: pop-in 0.22s cubic-bezier(0.34, 1.3, 0.64, 1) both;
}
@keyframes mask-in {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}
@keyframes slide-up {
  from {
    transform: translateY(60rpx);
    opacity: 0.6;
  }
  to {
    transform: translateY(0);
    opacity: 1;
  }
}
@keyframes pop-in {
  from {
    transform: scale(0.92);
    opacity: 0;
  }
  to {
    transform: scale(1);
    opacity: 1;
  }
}
</style>
