<template>
  <view class="avatar-wrap" :class="'size-' + size" :style="{ backgroundColor: color }" @click="handleClick">
    <text class="avatar-text" :style="{ fontSize: fontSize }">{{ initial }}</text>
  </view>
</template>

<script setup>
/**
 * 头像组件：用姓名首字 + 背景色生成，不依赖图片文件
 */
import { computed } from 'vue'

const props = defineProps({
  user: { type: Object, default: () => ({}) },
  size: { type: String, default: 'md' },
  clickable: { type: Boolean, default: false }
})
const emit = defineEmits(['click'])

const initial = computed(() => {
  const name = props.user && props.user.name ? String(props.user.name) : '?'
  return name.slice(0, 1)
})
const color = computed(() => (props.user && props.user.avatarColor) || '#3b6ef6')
const fontSize = computed(() => {
  if (props.size === 'sm') return '26rpx'
  if (props.size === 'lg') return '48rpx'
  return '32rpx'
})

function handleClick() {
  if (props.clickable) emit('click')
}
</script>

<style scoped>
.avatar-wrap {
  display: flex; align-items: center; justify-content: center;
  border-radius: 50%; flex-shrink: 0;
}
.size-sm { width: 60rpx; height: 60rpx; }
.size-md { width: 80rpx; height: 80rpx; }
.size-lg { width: 128rpx; height: 128rpx; }
.avatar-text { color: #ffffff; font-weight: 700; }
</style>
