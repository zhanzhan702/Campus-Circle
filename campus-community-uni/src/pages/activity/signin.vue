<template>
  <view class="page">
    <view class="card">
      <view class="section-title">活动签到</view>
      <view class="section-sub">{{ activityTitle }}</view>

      <view v-if="success" class="success-box">
        <so-icon type="checkbox-filled" size="40" color="#16a34a"></so-icon>
        <text class="success-title">签到成功</text>
        <text class="success-desc">已获得 {{ points }} 积分，活动结束后可发表评价</text>
        <view v-if="ended" class="btn btn-primary btn-sm success-btn" @click="goEvaluate">去评价</view>
      </view>

      <template v-else>
        <template v-if="signinType === 'qr'">
          <view class="qr-panel">
            <view class="qr-icon">
              <so-icon type="scan" size="44" color="#3b6ef6"></so-icon>
            </view>
            <text class="qr-title">{{ code ? '已识别签到二维码' : '扫描签到二维码' }}</text>
            <text class="qr-sub">{{ code ? '点击下方按钮确认签到' : (isH5 ? '拍照或从相册选择负责人展示的二维码图片进行识别' : '点击下方按钮唤起扫一扫，扫描负责人展示的二维码') }}</text>
          </view>
          <view
            v-if="code"
            class="btn btn-primary btn-block submit-btn"
            :class="{ 'btn-disabled': submitting || scanning }"
            @click="submit"
          >{{ submitting ? '签到中…' : '确认签到' }}</view>
          <view
            v-else
            class="btn btn-primary btn-block submit-btn scan-btn"
            :class="{ 'btn-disabled': submitting || scanning }"
            @click="scanAndSignin"
          >{{ submitting ? '签到中…' : (scanning ? '识别中…' : (isH5 ? '拍照识别二维码' : '扫一扫签到')) }}</view>
          <view v-if="code" class="rescan-link" @click="scanAndSignin">{{ isH5 ? '重新选择二维码图片' : '重新扫一扫' }}</view>
          <view class="tips">{{ isH5 ? '点击按钮后可用手机相机拍摄负责人展示的二维码，或从相册选择二维码图片识别；也可以直接用系统相机扫码打开本页。' : '请使用「扫一扫」扫描活动负责人展示的二维码；若当前环境不支持应用内扫一扫，请用手机系统相机或微信扫一扫扫描二维码。' }}</view>
        </template>

        <template v-else-if="signinType === 'code'">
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
          <view class="tips">签到码由活动负责老师在现场公布，签到成功可获得活动积分。</view>
          <view class="btn btn-primary btn-block submit-btn" :class="{ 'btn-disabled': submitting }" @click="submit">
            {{ submitting ? '签到中…' : '确认签到' }}
          </view>
        </template>

        <view v-else class="tips">{{ loading ? '加载中…' : '签到信息加载失败，请返回重试' }}</view>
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
import jsQR from 'jsqr'

const activityStore = useActivityStore()
const ui = useUiStore()

const id = ref(0)
const activityTitle = ref('')
const points = ref(0)
const code = ref('')
const ended = ref(false)
const signinType = ref('')
const loading = ref(true)
const scanning = ref(false)
const submitting = ref(false)
const success = ref(false)
const isH5 = typeof window !== 'undefined' && typeof document !== 'undefined'

onLoad(async (options) => {
  id.value = Number(options.id || 0)
  if (options.code) {
    try {
      code.value = decodeURIComponent(options.code).slice(0, 4)
    } catch (e) {
      code.value = String(options.code).slice(0, 4)
    }
  }
  try {
    const detail = await get('/api/activities/' + id.value)
    activityTitle.value = detail.title
    points.value = detail.points
    signinType.value = detail.signinType === 'qr' ? 'qr' : 'code'
    ended.value = !!detail.endTime && new Date(String(detail.endTime).replace(' ', 'T')).getTime() <= Date.now()
    // 移动浏览器拍照/选图返回后可能刷新页面；已签到状态从详情中的报名记录恢复，保持「签到成功」结果页
    if (detail.enrollment && detail.enrollment.status === 'checked_in') {
      success.value = true
    }
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
})

function parseScanResult(raw) {
  const text = String(raw || '').trim()
  if (!text) return { error: '未识别到二维码内容' }
  let decoded = text
  try {
    decoded = decodeURIComponent(text)
  } catch (e) {
    /* 保留原文 */
  }
  const idMatch = decoded.match(/[?&]id=(\d+)/)
  if (idMatch && Number(idMatch[1]) !== Number(id.value)) {
    return { error: '这不是本活动的签到二维码' }
  }
  const codeMatch = decoded.match(/[?&]code=([^&#\s]+)/)
  if (codeMatch) return { code: codeMatch[1].trim() }
  if (/^\d{4,6}$/.test(decoded)) return { code: decoded }
  return { error: '这不是本活动的签到二维码' }
}

function handleScanResult(raw) {
  const parsed = parseScanResult(raw)
  if (parsed.error) {
    ui.toast(parsed.error)
    return
  }
  code.value = parsed.code
  submit()
}

function scanAndSignin() {
  if (submitting.value || scanning.value) return
  if (isH5) {
    pickQrImage()
    return
  }
  scanWithUni()
}

function scanWithUni() {
  if (typeof uni.scanCode !== 'function') {
    ui.toast('当前环境不支持应用内扫一扫，请用手机系统相机或微信扫一扫扫描二维码')
    return
  }
  scanning.value = true
  uni.scanCode({
    onlyFromCamera: false,
    scanType: ['qrCode'],
    success: (res) => {
      scanning.value = false
      handleScanResult(res && res.result)
    },
    fail: (err) => {
      scanning.value = false
      const msg = String((err && (err.errMsg || err.message)) || '')
      if (msg.toLowerCase().includes('cancel')) return
      ui.toast('当前环境不支持应用内扫一扫，请用手机系统相机或微信扫一扫扫描二维码')
    }
  })
}

function pickQrImage() {
  if (scanning.value || submitting.value) return
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  input.setAttribute('capture', 'environment')
  input.style.position = 'fixed'
  input.style.left = '-9999px'
  input.style.top = '0'
  input.onchange = () => {
    const file = input.files && input.files[0]
    if (input.parentNode) input.parentNode.removeChild(input)
    if (file) decodeQrImage(file)
  }
  document.body.appendChild(input)
  input.click()
}

function decodeQrImage(file) {
  scanning.value = true
  const objectUrl = URL.createObjectURL(file)
  const image = new Image()
  image.onload = () => {
    let raw = ''
    try {
      const maxSide = 1200
      const naturalWidth = image.naturalWidth || image.width
      const naturalHeight = image.naturalHeight || image.height
      const scale = Math.min(1, maxSide / Math.max(naturalWidth, naturalHeight))
      const canvas = document.createElement('canvas')
      canvas.width = Math.max(1, Math.round(naturalWidth * scale))
      canvas.height = Math.max(1, Math.round(naturalHeight * scale))
      const context = canvas.getContext('2d')
      context.drawImage(image, 0, 0, canvas.width, canvas.height)
      const imageData = context.getImageData(0, 0, canvas.width, canvas.height)
      const result = jsQR(imageData.data, imageData.width, imageData.height, { inversionAttempts: 'attemptBoth' })
      if (result && result.data) raw = result.data
    } catch (e) {
      raw = ''
    } finally {
      URL.revokeObjectURL(objectUrl)
      scanning.value = false
    }
    if (raw) {
      handleScanResult(raw)
    } else {
      ui.toast('未识别到二维码，请拍清晰完整的二维码图片后重试')
    }
  }
  image.onerror = () => {
    URL.revokeObjectURL(objectUrl)
    scanning.value = false
    ui.toast('二维码图片读取失败，请重新选择')
  }
  image.src = objectUrl
}

async function submit() {
  if (submitting.value || scanning.value) return
  if (!code.value) {
    ui.toast(signinType.value === 'qr' ? '请先扫描签到二维码' : '请输入签到码')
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
.qr-panel { display: flex; flex-direction: column; align-items: center; padding: 20rpx 0 8rpx; }
.qr-icon { width: 124rpx; height: 124rpx; border-radius: 28rpx; background-color: #eaf1ff; display: flex; align-items: center; justify-content: center; }
.qr-title { margin-top: 18rpx; font-size: 30rpx; font-weight: 700; color: #1f2430; }
.qr-sub { margin-top: 8rpx; font-size: 23rpx; color: #8a94a6; text-align: center; line-height: 1.5; }
.rescan-link { margin-top: 18rpx; text-align: center; font-size: 23rpx; color: #3b6ef6; }
.success-box { display: flex; flex-direction: column; align-items: center; padding: 20rpx 0; }
.success-title { margin-top: 16rpx; font-size: 32rpx; font-weight: 700; color: #16a34a; }
.success-desc { margin-top: 8rpx; font-size: 23rpx; color: #8a94a6; }
.success-btn { margin-top: 26rpx; width: 240rpx; }
</style>
