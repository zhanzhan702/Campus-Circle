<template>
  <view class="page">
    <view class="card">
      <view class="section-title">注册新账号</view>
      <view class="section-sub">注册后默认以学生身份登录，教师账号可联系管理员开通</view>

      <view class="field">
        <text class="label">学号 / 工号</text>
        <input v-model="form.account" class="field-input" placeholder="如 20240122" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">姓名</text>
        <input v-model="form.name" class="field-input" placeholder="请输入真实姓名" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">密码</text>
        <input v-model="form.password" class="field-input" password placeholder="至少 6 位" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">学院</text>
        <input v-model="form.college" class="field-input" placeholder="如 计算机与大数据学院" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">班级</text>
        <input v-model="form.className" class="field-input" placeholder="如 软件工程2401" placeholder-class="ph" />
      </view>

      <view class="role-row">
        <text class="label">注册身份</text>
        <view class="role-chips">
          <view class="role-chip" :class="{ active: form.role === 'student' }" @click="form.role = 'student'">学生</view>
          <view class="role-chip" :class="{ active: form.role === 'teacher' }" @click="form.role = 'teacher'">教师</view>
        </view>
      </view>

      <view v-if="error" class="error-tip">{{ error }}</view>
      <view class="btn btn-primary btn-block submit-btn" :class="{ 'btn-disabled': loading }" @click="handleRegister">
        {{ loading ? '注册中…' : '注册并登录' }}
      </view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'

const auth = useAuthStore()
const loading = ref(false)
const error = ref('')
const form = reactive({
  account: '',
  name: '',
  password: '',
  role: 'student',
  college: '计算机与大数据学院',
  className: ''
})

async function handleRegister() {
  if (loading.value) return
  error.value = ''
  if (!form.account || !form.name || !form.password) {
    error.value = '请填写账号、姓名和密码'
    return
  }
  if (form.password.length < 6) {
    error.value = '密码至少 6 位'
    return
  }
  loading.value = true
  try {
    await auth.register({ ...form })
    useMessageStore().refreshUnread().catch(() => {})
    useMessageStore().initSocket()
    uni.showToast({ title: '注册成功', icon: 'success' })
    setTimeout(() => uni.switchTab({ url: '/pages/index/index' }), 400)
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; padding: 24rpx; box-sizing: border-box; }
.card { background-color: #fff; border-radius: 28rpx; padding: 32rpx; box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); }
.section-title { font-size: 34rpx; font-weight: 700; color: #1f2430; }
.section-sub { margin: 8rpx 0 28rpx; font-size: 23rpx; color: #9aa3b2; line-height: 1.6; }
.field { margin-bottom: 22rpx; }
.label { display: block; font-size: 24rpx; color: #5b6577; margin-bottom: 10rpx; }
.field-input {
  height: 84rpx; background-color: #f6f8fc; border-radius: 16rpx;
  padding: 0 24rpx; font-size: 27rpx; color: #1f2430;
}
.ph { color: #b6bfcc; }
.role-row { display: flex; flex-direction: row; align-items: center; margin: 8rpx 0 26rpx; }
.role-chips { display: flex; flex-direction: row; margin-left: 20rpx; }
.role-chip {
  height: 60rpx; padding: 0 34rpx; margin-right: 16rpx; border-radius: 30rpx;
  background-color: #f5f7fb; color: #5b6577; font-size: 25rpx; line-height: 60rpx;
}
.role-chip.active { background-color: #3b6ef6; color: #fff; }
.error-tip { font-size: 24rpx; color: #ef4444; margin-bottom: 16rpx; }
.submit-btn { height: 88rpx; }
</style>
