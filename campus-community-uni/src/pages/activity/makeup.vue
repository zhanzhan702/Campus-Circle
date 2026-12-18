<template>
  <view class="page">
    <view class="head-card">
      <view class="head-badge">补</view>
      <view class="head-text">
        <text class="head-title">补签申请</text>
        <text class="head-desc">活动已结束，未签到同学可提交补签理由与到场图片，由活动负责人审核。</text>
      </view>
    </view>

    <view v-if="loading" class="card loading-card">加载中…</view>
    <template v-else>
      <view class="card info-card">
        <text class="label">关联活动</text>
        <text class="activity-title">{{ activityTitle || '—' }}</text>
        <text v-if="activityTime" class="activity-time">{{ activityTime }}</text>
      </view>

      <view v-if="blockedMessage" class="card blocked-card">
        <text class="blocked-title">暂不能提交补签</text>
        <text class="blocked-desc">{{ blockedMessage }}</text>
        <view class="btn btn-plain btn-sm blocked-btn" @click="goBack">返回</view>
      </view>

      <template v-else>
        <view class="card form-card">
          <view class="field">
            <text class="label">补签理由 <text class="required">*</text></text>
            <textarea
              v-model="reason"
              class="textarea"
              maxlength="200"
              placeholder="请说明未按时签到的原因，如：现场人多网络不好，没签上"
              placeholder-class="ph"
            />
            <text class="count">{{ reason.length }}/200</text>
          </view>

          <view class="field">
            <text class="label">到场图片 <text class="required">*</text></text>
            <view class="upload-row">
              <view v-if="image" class="preview-wrap">
                <image class="preview" :src="imageUrl(image)" mode="aspectFill" @click="previewImage"></image>
                <view class="remove-btn" @click.stop="image = ''">×</view>
              </view>
              <view v-else class="upload-btn" @click="chooseImage">
                <text class="plus">+</text>
                <text class="upload-text">{{ uploading ? '上传中…' : '上传到场图片' }}</text>
              </view>
            </view>
            <text class="hint">请上传能证明你到场参加活动的图片（现场照片 / 活动合影等）。</text>
          </view>
        </view>

        <view class="btn btn-primary submit-btn" :class="{ 'btn-disabled': submitting || uploading }" @click="submit">
          {{ submitting ? '提交中…' : '提交补签申请' }}
        </view>
        <text class="foot-tip">提交后由活动负责人审核：通过后按已签到处理，可参与评价；未通过则显示未参与，且不能再次申请。</text>
      </template>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { get, uploadImage } from '@/utils/request'
import { formatActivityTime, imageUrl } from '@/common/format'
import { useActivityStore } from '@/stores/activity'
import { useUiStore } from '@/stores/ui'

const activityStore = useActivityStore()
const ui = useUiStore()

const id = ref(0)
const loading = ref(true)
const activityTitle = ref('')
const activityTime = ref('')
const blockedMessage = ref('')
const reason = ref('')
const image = ref('')
const uploading = ref(false)
const submitting = ref(false)

function parseTime(value) {
  if (!value) return 0
  const t = new Date(String(value).replace(' ', 'T')).getTime()
  return Number.isFinite(t) ? t : 0
}

onLoad(async (options) => {
  id.value = Number(options.id || 0)
  try {
    const detail = await get('/api/activities/' + id.value)
    activityTitle.value = detail.title
    activityTime.value = '活动时间：' + formatActivityTime(detail.startTime) + ' 至 ' + formatActivityTime(detail.endTime)
    const enrollment = detail.enrollment
    const makeupStatus = enrollment ? enrollment.makeupStatus : ''
    if (!detail.enrolled || !enrollment) {
      blockedMessage.value = '你还没有报名该活动，无法申请补签。'
    } else if (enrollment.status === 'checked_in') {
      blockedMessage.value = '你已签到，无需申请补签。'
    } else if (makeupStatus === 'pending') {
      blockedMessage.value = '补签申请已提交，请等待负责人审核。'
    } else if (makeupStatus === 'approved') {
      blockedMessage.value = '补签已通过，无需重复申请。'
    } else if (makeupStatus === 'rejected') {
      blockedMessage.value = '补签申请未通过，不能再次申请。'
    } else if (!detail.needSignin) {
      blockedMessage.value = '该活动无需签到，无法申请补签。'
    } else if (!parseTime(detail.endTime) || Date.now() <= parseTime(detail.endTime)) {
      blockedMessage.value = '活动尚未结束，暂不能申请补签。'
    }
  } catch (e) {
    blockedMessage.value = e.message || '活动信息加载失败'
  } finally {
    loading.value = false
  }
})

function chooseImage() {
  if (uploading.value) return
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    success: async (res) => {
      uploading.value = true
      try {
        const data = await uploadImage(res.tempFilePaths[0])
        image.value = data.url
      } catch (e) {
        ui.toast(e.message)
      } finally {
        uploading.value = false
      }
    }
  })
}

function previewImage() {
  if (!image.value) return
  uni.previewImage({ urls: [imageUrl(image.value)], current: imageUrl(image.value) })
}

function goBack() {
  const pages = getCurrentPages()
  if (pages.length > 1) uni.navigateBack()
  else uni.redirectTo({ url: '/pages/mine/enrollments' })
}

async function submit() {
  if (submitting.value) return
  const text = reason.value.trim()
  if (!text) {
    ui.toast('请填写补签理由')
    return
  }
  if (text.length > 200) {
    ui.toast('补签理由不能超过 200 字')
    return
  }
  if (!image.value) {
    ui.toast('请上传到场图片')
    return
  }
  submitting.value = true
  try {
    await activityStore.applyMakeup(id.value, { reason: text, image: image.value })
    ui.toast('补签申请已提交，请等待负责人审核')
    setTimeout(goBack, 1000)
  } catch (e) {
    ui.toast(e.message)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; padding: 24rpx; box-sizing: border-box; }
.head-card { display: flex; flex-direction: row; align-items: center; padding: 28rpx 30rpx; margin-bottom: 20rpx; border-radius: 24rpx; background: linear-gradient(135deg, #fff7ec, #ffe9cc); }
.head-badge { width: 76rpx; height: 76rpx; border-radius: 22rpx; background-color: #f59e0b; color: #fff; font-size: 38rpx; font-weight: 700; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.head-text { flex: 1; margin-left: 20rpx; }
.head-title { display: block; font-size: 32rpx; font-weight: 700; color: #92400e; }
.head-desc { display: block; margin-top: 6rpx; font-size: 22rpx; color: #b45309; line-height: 1.5; }
.card { background-color: #fff; border-radius: 24rpx; padding: 30rpx; margin-bottom: 20rpx; box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); }
.loading-card { text-align: center; font-size: 24rpx; color: #8a94a6; padding: 60rpx 0; }
.label { display: block; font-size: 25rpx; color: #5b6577; font-weight: 600; margin-bottom: 12rpx; }
.activity-title { display: block; font-size: 30rpx; font-weight: 700; color: #1f2430; line-height: 1.4; }
.activity-time { display: block; margin-top: 8rpx; font-size: 22rpx; color: #8a94a6; }
.blocked-card { display: flex; flex-direction: column; align-items: center; padding: 44rpx 30rpx; }
.blocked-title { font-size: 29rpx; font-weight: 700; color: #1f2430; }
.blocked-desc { margin-top: 14rpx; font-size: 24rpx; color: #8a94a6; line-height: 1.6; text-align: center; }
.blocked-btn { margin-top: 24rpx; min-width: 200rpx; }
.field { margin-bottom: 26rpx; }
.field:last-child { margin-bottom: 0; }
.required { color: #ef4444; }
.textarea { width: 100%; height: 220rpx; padding: 20rpx; border-radius: 16rpx; background-color: #f6f8fc; font-size: 25rpx; color: #1f2430; box-sizing: border-box; }
.ph { color: #b6bfcc; font-size: 24rpx; }
.count { display: block; margin-top: 6rpx; text-align: right; font-size: 21rpx; color: #9aa3b2; }
.upload-row { display: flex; flex-direction: row; align-items: center; }
.upload-btn { width: 240rpx; height: 240rpx; border-radius: 16rpx; border: 2rpx dashed #d5dbe6; display: flex; flex-direction: column; align-items: center; justify-content: center; background-color: #fafbfd; }
.plus { font-size: 60rpx; color: #b6bfcc; line-height: 1; }
.upload-text { margin-top: 10rpx; font-size: 22rpx; color: #8a94a6; }
.preview-wrap { position: relative; width: 240rpx; height: 240rpx; }
.preview { width: 240rpx; height: 240rpx; border-radius: 16rpx; background-color: #eef1f7; }
.remove-btn { position: absolute; right: -12rpx; top: -12rpx; width: 44rpx; height: 44rpx; border-radius: 50%; background-color: rgba(31, 41, 55, 0.72); color: #fff; font-size: 32rpx; line-height: 40rpx; text-align: center; }
.hint { display: block; margin-top: 12rpx; font-size: 21rpx; color: #9aa3b2; line-height: 1.5; }
.submit-btn { height: 88rpx; }
.foot-tip { display: block; margin: 16rpx 8rpx 0; font-size: 21rpx; color: #9aa3b2; line-height: 1.6; text-align: center; }

@media screen and (min-width: 960px) {
  .page { padding: 24px; }
  .head-card { padding: 22px 24px; }
  .head-title { font-size: 22px; }
  .head-desc { font-size: 14px; }
  .card { padding: 24px; }
  .label { font-size: 14px; }
  .activity-title { font-size: 19px; }
  .activity-time, .hint, .count, .upload-text { font-size: 13px; }
  .textarea { font-size: 14px; height: 130px; }
  .upload-btn, .preview-wrap, .preview { width: 140px; height: 140px; }
  .plus { font-size: 36px; }
  .submit-btn { height: 52px; }
  .foot-tip { font-size: 13px; }
}
</style>
