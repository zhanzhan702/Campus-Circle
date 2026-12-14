<template>
  <view class="image-grid" :class="'count-' + layoutCount">
    <view
      v-for="(img, index) in list"
      :key="index"
      class="grid-item"
      :class="{ single: layoutCount === 1 }"
      @click.stop="$emit('preview', index)"
    >
      <image class="grid-image" :src="img" mode="aspectFill"></image>
    </view>
  </view>
</template>

<script setup>
/**
 * 图片九宫格：1 张大图，2~4 张两列，5 张以上三列
 */
import { computed } from 'vue'
import { imageUrl } from '@/common/format'

const props = defineProps({
  images: { type: Array, default: () => [] }
})
defineEmits(['preview'])

// 后端返回的是 /uploads/xxx.jpg 相对路径，这里统一拼接成完整地址
const list = computed(() => (Array.isArray(props.images) ? props.images.slice(0, 9).map(imageUrl) : []))
const layoutCount = computed(() => {
  const n = list.value.length
  if (n <= 1) return 1
  if (n <= 4) return 2
  return 3
})
</script>

<style scoped>
.image-grid { display: flex; flex-wrap: wrap; }
.grid-item { width: 31.5%; margin: 0 2.75% 2.75% 0; position: relative; }
.grid-item:nth-child(3n) { margin-right: 0; }
.grid-item.single { width: 66%; margin-right: 0; }
.count-2 .grid-item { width: 48.5%; }
.count-2 .grid-item:nth-child(2n) { margin-right: 0; }
.grid-image { width: 100%; height: 200rpx; border-radius: 14rpx; background-color: #eef1f7; }
.grid-item.single .grid-image { height: 360rpx; }
</style>
