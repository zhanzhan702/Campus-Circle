<template>
  <view class="page">
    <view class="card">
      <view class="section-title">活动签到</view>
      <view class="section-sub">{{ activityTitle }}</view>

      <view class="code-row">
        <input
          v-model="code"
          class="code-input"
          type="number"
          maxlength="6"
          placeholder="请输入签到码"
          placeholder-class="ph"
          confirm-type="done"
          @confirm="submit"
        />
      </view>
      <view class="tips">{{ fromScan ? '已通过扫码带入签到码，点击下方「确认签到」即可；签到成功可获得活动积分。' : '签到码由活动负责老师在现场公布，签到成功可获得活动积分。' }}</view>

      <view v-if="success" class="success-box">
        <so-icon type="checkbox-filled" size="40" color="#16a34a"></so-icon>
        <text class="success-title">签到成功</text>
        <text class="success-desc">已获得 {{ points }} 积分，活动结束后可发表评价</text>
        <view v-if="ended" class="btn btn-primary btn-sm success-btn" @click="goEvaluate">去评价</view>
      </view>

      <template v-else>
        <view class="btn btn-primary btn-block submit-btn" :class="{ 'btn-disabled': submitting }" @click="submit">
          {{ submitting ? '签到中…' : '确认签到' }}
        </view>
      </template>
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
const points = ref(0)
const code = ref('')
const ended = ref(false)
const fromScan = ref(false)
const submitting = ref(false)
const success = ref(false)

onLoad(async (options) => {
  id.value = Number(options.id || 0)
  if (options.code) {
    try {
      code.value = decodeURIComponent(options.code).slice(0, 4)
    } catch (e) {
      code.value = String(options.code).slice(0, 4)
    }
    fromScan.value = true
  }
  try {
    const detail = await get('/api/activities/' + id.value)
    activityTitle.value = detail.title
    points.value = detail.points
    ended.value = !!detail.endTime && new Date(String(detail.endTime).replace(' ', 'T')).getTime() <= Date.now()
  } catch (e) {
    ui.toast(e.message)
  }
})

async function submit() {
  if (submitting.value) return
  if (!code.value) {
    ui.toast('请输入签到码')
    return
  }
  submitting.value = true
  try {
    await activityStore.checkin(id.value, code.value.trim())
    success.value = true
    ui.toast('签到成功 +' + points.value + ' 积分')
  } catch (e) {
    ui.toast(e.message)
  } finally {
    submitting.value = false
  }
}

function goEvaluate() {
  uni.redirectTo({ url: '/pages/activity/evaluate?id=' + id.value })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; padding: 24rpx; box-sizing: border-box; }
.card { background-color: #fff; border-radius: 24rpx; padding: 36rpx 30rpx; box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); }
.section-title { font-size: 34rpx; font-weight: 700; color: #1f2430; }
.section-sub { margin: 8rpx 0 30rpx; font-size: 24rpx; color: #8a94a6; }
.code-row { display: flex; flex-direction: row; justify-content: center; }
.code-input {
  width: 480rpx; height: 120rpx; background-color: #f6f8fc; border-radius: 20rpx;
  text-align: center; font-size: 48rpx; letter-spacing: 16rpx; color: #1f2430;
}
.ph { color: #b6bfcc; font-size: 28rpx; letter-spacing: 2rpx; }
.tips { margin: 24rpx 0 30rpx; font-size: 23rpx; color: #8a94a6; text-align: center; line-height: 1.6; }
.submit-btn { height: 88rpx; }
.success-box { display: flex; flex-direction: column; align-items: center; padding: 20rpx 0; }
.success-title { margin-top: 16rpx; font-size: 32rpx; font-weight: 700; color: #16a34a; }
.success-desc { margin-top: 8rpx; font-size: 23rpx; color: #8a94a6; }
.success-btn { margin-top: 26rpx; width: 240rpx; }
</style>
