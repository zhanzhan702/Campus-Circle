<template>
  <view class="page">
    <view class="card">
      <view class="section-title">发布活动</view>
      <view class="section-sub">教师发布的活学生可直接报名、签到与评价</view>

      <view class="field">
        <text class="label">活动名称</text>
        <input v-model="form.title" class="field-input" placeholder="请输入活动名称" placeholder-class="ph" />
      </view>

      <view class="field">
        <text class="label">活动分类（可多选）</text>
        <view class="chips">
          <view
            v-for="item in categories"
            :key="item.id"
            class="chip"
            :class="{ active: form.categoryIds.includes(item.id) }"
            @click="toggleCategory(item.id)"
          >{{ item.name }}</view>
        </view>
        <text class="signin-tip">可选择多个活动分类（已选 {{ form.categoryIds.length }} 个）</text>
      </view>

      <view class="field">
        <text class="label">活动地点</text>
        <input v-model="form.location" class="field-input" placeholder="如 大学生活动中心" placeholder-class="ph" />
      </view>

      <view class="field">
        <text class="label">开始时间</text>
        <view class="datetime-row">
          <picker mode="date" :value="startDate" @change="startDate = $event.detail.value">
            <view class="picker-box">{{ startDate || '选择日期' }}</view>
          </picker>
          <picker mode="time" :value="startTime" @change="startTime = $event.detail.value">
            <view class="picker-box">{{ startTime || '选择时间' }}</view>
          </picker>
        </view>
      </view>

      <view class="field">
        <text class="label">结束时间</text>
        <view class="datetime-row">
          <picker mode="date" :value="endDate" @change="endDate = $event.detail.value">
            <view class="picker-box">{{ endDate || '选择日期' }}</view>
          </picker>
          <picker mode="time" :value="endTime" @change="endTime = $event.detail.value">
            <view class="picker-box">{{ endTime || '选择时间' }}</view>
          </picker>
        </view>
      </view>

      <view class="field">
        <text class="label">报名截止</text>
        <view class="datetime-row">
          <picker mode="date" :value="deadlineDate" @change="deadlineDate = $event.detail.value">
            <view class="picker-box">{{ deadlineDate || '选择日期' }}</view>
          </picker>
          <picker mode="time" :value="deadlineTime" @change="deadlineTime = $event.detail.value">
            <view class="picker-box">{{ deadlineTime || '选择时间' }}</view>
          </picker>
        </view>
      </view>

      <view class="field">
        <text class="label">人数上限（0 表示不限）</text>
        <input v-model="form.maxParticipants" class="field-input" type="number" placeholder="如 50" placeholder-class="ph" />
      </view>

      <view class="field">
        <text class="label">活动积分</text>
        <input v-model="form.points" class="field-input" type="number" placeholder="如 10" placeholder-class="ph" />
      </view>

      <view class="field switch-field">
        <text class="label">需要签到</text>
        <switch :checked="form.needSignin" color="#3b6ef6" @change="form.needSignin = $event.detail.value" />
      </view>

      <view class="field" v-if="form.needSignin">
        <text class="label">签到方式</text>
        <view class="chips">
          <view class="chip" :class="{ active: form.signinType === 'code' }" @click="form.signinType = 'code'">签到码</view>
          <view class="chip" :class="{ active: form.signinType === 'qr' }" @click="form.signinType = 'qr'">二维码</view>
        </view>
        <text class="signin-tip">{{ form.signinType === 'qr' ? '学生用手机 / 微信扫一扫二维码后打开签到页，自动带入签到码。' : '学生在签到页手动输入 4 位签到码完成签到。' }}</text>
      </view>

      <view class="field" v-if="form.needSignin">
        <text class="label">签到码（4 位数字）</text>
        <input v-model="form.signinCode" class="field-input" type="number" maxlength="4" placeholder="如 202601" placeholder-class="ph" />
        <text v-if="form.signinType === 'qr'" class="signin-tip">二维码内容会带上这个 4 位签到码（学生看不到数字，直接扫码签到）。</text>
      </view>

      <view class="field">
        <text class="label">活动封面</text>
        <view class="cover-row">
          <image v-if="form.cover" class="cover-preview" :src="imageUrl(form.cover)" mode="aspectFill"></image>
          <view class="upload-btn" @click="chooseCover">
            <so-icon type="camera" size="20" color="#9aa3b2"></so-icon>
            <text class="upload-text">{{ form.cover ? '重新上传' : '上传封面' }}</text>
          </view>
        </view>
      </view>

      <view class="field">
        <text class="label">活动介绍</text>
        <textarea v-model="form.content" class="textarea" placeholder="活动流程、注意事项等" placeholder-class="ph" maxlength="1000"></textarea>
      </view>

      <view class="btn btn-primary btn-block submit-btn" :class="{ 'btn-disabled': submitting }" @click="submit">
        {{ submitting ? '发布中…' : '发布活动' }}
      </view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { imageUrl } from '@/common/format'
import { get, post, uploadImage } from '@/utils/request'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const auth = useAuthStore()
const ui = useUiStore()
const categories = ref([])

const startDate = ref('')
const startTime = ref('')
const endDate = ref('')
const endTime = ref('')
const deadlineDate = ref('')
const deadlineTime = ref('')
const submitting = ref(false)

const form = reactive({
  title: '',
  categoryIds: [],
  location: '',
  maxParticipants: '50',
  points: '10',
  needSignin: true,
  signinCode: '',
  signinType: 'code',
  cover: '',
  content: ''
})

onLoad(async () => {
  try {
    categories.value = (await get('/api/activity-categories')) || []
    if (!form.categoryIds.length) {
      const fallback = categories.value.find((item) => item.name === '志愿服务') || categories.value[0]
      if (fallback) form.categoryIds = [fallback.id]
    }
  } catch (e) {
    ui.toast(e.message)
  }
})

function toggleCategory(id) {
  const index = form.categoryIds.indexOf(id)
  if (index >= 0) form.categoryIds.splice(index, 1)
  else form.categoryIds.push(id)
}

function today(offset = 0) {
  const d = new Date(Date.now() + offset * 86400000)
  const p = (n) => (n < 10 ? '0' + n : '' + n)
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate())
}

// 默认：3 天后开始
startDate.value = today(3)
endDate.value = today(3)
deadlineDate.value = today(2)
startTime.value = '09:00'
endTime.value = '11:30'
deadlineTime.value = '18:00'

async function chooseCover() {
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    success: async (res) => {
      try {
        const data = await uploadImage(res.tempFilePaths[0])
        form.cover = data.url
      } catch (e) {
        ui.toast(e.message)
      }
    }
  })
}

async function submit() {
  if (submitting.value) return
  if (!form.title.trim() || !form.location.trim()) {
    ui.toast('请填写活动名称与地点')
    return
  }
  if (!form.categoryIds.length) {
    ui.toast('请选择至少一个活动分类')
    return
  }
  submitting.value = true
  try {
    const payload = {
      title: form.title.trim(),
      categoryIds: form.categoryIds,
      location: form.location.trim(),
      startTime: startDate.value + ' ' + startTime.value + ':00',
      endTime: endDate.value + ' ' + endTime.value + ':00',
      signupDeadline: deadlineDate.value + ' ' + deadlineTime.value + ':00',
      maxParticipants: Number(form.maxParticipants) || 0,
      points: Number(form.points) || 0,
      needSignin: form.needSignin,
      signinCode: form.signinCode,
      signinType: form.needSignin ? form.signinType : 'code',
      cover: form.cover,
      content: form.content,
      intro: form.content.slice(0, 60)
    }
    const res = await post('/api/activities', payload)
    ui.toast('活动发布成功')
    setTimeout(() => {
      uni.redirectTo({ url: '/pages/mine/enrollments?manage=' + (res.id || '') })
    }, 600)
  } catch (e) {
    ui.toast(e.message)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; padding: 24rpx; box-sizing: border-box; }
.card { background-color: #fff; border-radius: 24rpx; padding: 30rpx; box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); }
.section-title { font-size: 34rpx; font-weight: 700; color: #1f2430; }
.section-sub { margin: 8rpx 0 24rpx; font-size: 23rpx; color: #9aa3b2; }
.field { margin-bottom: 22rpx; }
.label { display: block; font-size: 24rpx; color: #5b6577; margin-bottom: 10rpx; }
.field-input { height: 84rpx; background-color: #f6f8fc; border-radius: 16rpx; padding: 0 24rpx; font-size: 27rpx; color: #1f2430; }
.ph { color: #b6bfcc; }
.chips { display: flex; flex-direction: row; flex-wrap: wrap; }
.signin-tip { display: block; margin-top: 8rpx; font-size: 22rpx; color: #9aa3b2; line-height: 1.5; }
.chip { height: 56rpx; padding: 0 22rpx; margin: 0 12rpx 12rpx 0; border-radius: 28rpx; background-color: #f3f5f9; color: #5b6577; font-size: 23rpx; line-height: 56rpx; }
.chip.active { background-color: #3b6ef6; color: #fff; }
.datetime-row { display: flex; flex-direction: row; }
.picker-box { height: 84rpx; min-width: 240rpx; margin-right: 16rpx; padding: 0 24rpx; background-color: #f6f8fc; border-radius: 16rpx; font-size: 26rpx; color: #1f2430; line-height: 84rpx; }
.switch-field { display: flex; flex-direction: row; align-items: center; justify-content: space-between; }
.cover-row { display: flex; flex-direction: row; align-items: center; }
.cover-preview { width: 220rpx; height: 130rpx; border-radius: 14rpx; margin-right: 16rpx; background-color: #eef1f7; }
.upload-btn { width: 200rpx; height: 130rpx; border-radius: 14rpx; border: 2rpx dashed #d5dbe6; display: flex; flex-direction: column; align-items: center; justify-content: center; }
.upload-text { margin-top: 6rpx; font-size: 21rpx; color: #9aa3b2; }
.textarea { width: 100%; height: 240rpx; background-color: #f6f8fc; border-radius: 16rpx; padding: 20rpx; font-size: 26rpx; color: #1f2430; box-sizing: border-box; }
.submit-btn { margin-top: 10rpx; height: 88rpx; }
</style>
