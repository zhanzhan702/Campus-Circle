<template>
  <view class="page">
    <view class="card">
      <view class="section-title">填写报名信息</view>
      <view class="section-sub">{{ activityTitle }}</view>

      <view class="field">
        <text class="label">姓名</text>
        <input v-model="form.name" class="field-input" placeholder="请输入姓名" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">学号</text>
        <input v-model="form.studentNo" class="field-input" placeholder="请输入学号" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">班级</text>
        <input v-model="form.className" class="field-input" placeholder="请输入班级" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">手机号</text>
        <input v-model="form.phone" class="field-input" placeholder="便于活动通知（选填）" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">备注</text>
        <input v-model="form.remark" class="field-input" placeholder="如特长、可参与时间（选填）" placeholder-class="ph" />
      </view>

      <view class="tips">
        <so-icon type="info" size="14" color="#3b6ef6"></so-icon>
        <text class="tips-text">报名成功后请留意活动时间与签到码，活动结束前完成签到可获得 {{ points }} 积分。</text>
      </view>

      <view class="btn btn-primary btn-block submit-btn" :class="{ 'btn-disabled': submitting }" @click="submit">
        {{ submitting ? '提交中…' : '确认报名' }}
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { get } from '@/utils/request'
import { useActivityStore } from '@/stores/activity'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const activityStore = useActivityStore()
const auth = useAuthStore()
const ui = useUiStore()

const id = ref(0)
const activityTitle = ref('')
const points = ref(0)
const submitting = ref(false)
const form = reactive({
  name: auth.name || '',
  studentNo: (auth.user && auth.user.account) || '',
  className: (auth.user && auth.user.className) || '',
  phone: (auth.user && auth.user.phone) || '',
  remark: ''
})

onLoad(async (options) => {
  id.value = Number(options.id || 0)
  try {
    const detail = await get('/api/activities/' + id.value)
    activityTitle.value = detail.title
    points.value = detail.points
  } catch (e) {
    ui.toast(e.message)
  }
})

async function submit() {
  if (submitting.value) return
  if (!form.name) {
    ui.toast('请填写姓名')
    return
  }
  submitting.value = true
  try {
    const remark = [form.studentNo, form.className, form.phone, form.remark]
      .filter(Boolean)
      .join(' / ')
    await activityStore.enroll(id.value, '学号 ' + form.studentNo + '，' + form.className + (form.remark ? '，' + form.remark : ''))
    ui.toast('报名成功')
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
.card { background-color: #fff; border-radius: 24rpx; padding: 30rpx; box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); }
.section-title { font-size: 34rpx; font-weight: 700; color: #1f2430; }
.section-sub { margin: 8rpx 0 26rpx; font-size: 24rpx; color: #8a94a6; }
.field { margin-bottom: 20rpx; }
.label { display: block; font-size: 24rpx; color: #5b6577; margin-bottom: 10rpx; }
.field-input { height: 84rpx; background-color: #f6f8fc; border-radius: 16rpx; padding: 0 24rpx; font-size: 27rpx; color: #1f2430; }
.ph { color: #b6bfcc; }
.tips { display: flex; flex-direction: row; align-items: flex-start; background-color: #eaf1ff; border-radius: 16rpx; padding: 18rpx; margin: 8rpx 0 24rpx; }
.tips-text { flex: 1; margin-left: 10rpx; font-size: 22rpx; color: #3b6ef6; line-height: 1.6; }
.submit-btn { height: 88rpx; }
</style>
