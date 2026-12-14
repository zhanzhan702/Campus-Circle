<template>
  <view class="page">
    <view class="card">
      <view class="section-title">活动评价</view>
      <view class="section-sub">{{ activityTitle }}</view>

      <view class="score-row">
        <text class="score-label">总体评分</text>
        <rating-stars v-model="score" :size="30" show-text></rating-stars>
      </view>

      <view class="field">
        <text class="field-label">评价内容</text>
        <textarea
          v-model="content"
          class="textarea"
          placeholder="说说你对本次活动的感受吧～"
          placeholder-class="ph"
          maxlength="300"
        ></textarea>
        <text class="counter">{{ content.length }}/300</text>
      </view>

      <view class="btn btn-primary btn-block submit-btn" :class="{ 'btn-disabled': submitting }" @click="submit">
        {{ submitting ? '提交中…' : '提交评价' }}
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { get } from '@/utils/request'
import { useActivityStore } from '@/stores/activity'
import { useUiStore } from '@/stores/ui'

const activityStore = useActivityStore()
const ui = useUiStore()

const id = ref(0)
const activityTitle = ref('')
const score = ref(5)
const content = ref('')
const submitting = ref(false)

onLoad(async (options) => {
  id.value = Number(options.id || 0)
  try {
    const detail = await get('/api/activities/' + id.value)
    activityTitle.value = detail.title
  } catch (e) {
    ui.toast(e.message)
  }
})

async function submit() {
  if (submitting.value) return
  if (!score.value) {
    ui.toast('请选择评分')
    return
  }
  submitting.value = true
  try {
    await activityStore.evaluate(id.value, { score: score.value, content: content.value.trim() })
    ui.toast('评价成功，感谢反馈')
    setTimeout(() => uni.navigateBack(), 600)
  } catch (e) {
    ui.toast(e.message)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; padding: 24rpx; box-sizing: border-box; }
.card { background-color: #fff; border-radius: 24rpx; padding: 32rpx 30rpx; box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); }
.section-title { font-size: 34rpx; font-weight: 700; color: #1f2430; }
.section-sub { margin: 8rpx 0 26rpx; font-size: 24rpx; color: #8a94a6; }
.score-row { display: flex; flex-direction: row; align-items: center; padding: 16rpx 0 24rpx; border-bottom: 1rpx solid #f4f6fa; }
.score-label { margin-right: 20rpx; font-size: 26rpx; color: #5b6577; }
.field { margin-top: 24rpx; }
.field-label { display: block; font-size: 26rpx; color: #5b6577; margin-bottom: 12rpx; }
.textarea { width: 100%; height: 240rpx; background-color: #f6f8fc; border-radius: 16rpx; padding: 22rpx; font-size: 27rpx; color: #1f2430; box-sizing: border-box; }
.ph { color: #b6bfcc; }
.counter { display: block; text-align: right; font-size: 21rpx; color: #b6bfcc; margin-top: 6rpx; }
.submit-btn { margin-top: 26rpx; height: 88rpx; }
</style>
