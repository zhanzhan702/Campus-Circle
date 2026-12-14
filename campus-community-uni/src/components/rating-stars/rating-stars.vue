<template>
  <view class="stars">
    <view
      v-for="n in 5"
      :key="n"
      class="star"
      :class="{ readonly }"
      @click="pick(n)"
    >
      <so-icon
        :type="n <= value ? 'star-filled' : 'star'"
        :size="size"
        :color="n <= value ? '#f59e0b' : '#d5dbe6'"
      ></so-icon>
    </view>
    <text v-if="showText" class="star-text">{{ text }}</text>
  </view>
</template>

<script setup>
/**
 * 评分星星：v-model 绑定 1~5 分
 */
import { computed } from 'vue'

const props = defineProps({
  modelValue: { type: Number, default: 0 },
  size: { type: [Number, String], default: 22 },
  readonly: { type: Boolean, default: false },
  showText: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])

const value = computed(() => Number(props.modelValue) || 0)
const text = computed(() => {
  const labels = ['', '很不满意', '不满意', '一般', '满意', '非常满意']
  return labels[value.value] || ''
})

function pick(n) {
  if (props.readonly) return
  emit('update:modelValue', n)
}
</script>

<style scoped>
.stars { display: flex; flex-direction: row; align-items: center; }
.star { padding: 4rpx 6rpx; }
.star.readonly { padding: 0 2rpx; }
.star-text { margin-left: 12rpx; font-size: 24rpx; color: #f59e0b; }
</style>
