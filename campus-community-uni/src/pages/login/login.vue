<template>
  <view class="login-page">
    <view class="bg-deco deco-a"></view>
    <view class="bg-deco deco-b"></view>

    <view class="brand">
      <view class="brand-logo">
        <text class="logo-text">圈</text>
      </view>
      <text class="brand-title">校园圈</text>
      <text class="brand-sub">校园信息与活动交互平台</text>
    </view>

    <view class="form-card">
      <view class="form-title">账号登录</view>
      <view class="form-tip">使用学号 / 工号登录，登录后可发动态、报名活动、收发私信</view>

      <view class="input-box">
        <so-icon type="person" size="18" color="#8a94a6"></so-icon>
        <input v-model="account" class="input" placeholder="请输入学号或工号" placeholder-class="ph" :disabled="auth.loading" />
      </view>
      <view class="input-box">
        <so-icon type="locked" size="18" color="#8a94a6"></so-icon>
        <input
          v-model="password"
          class="input"
          :password="!showPassword"
          placeholder="请输入密码"
          placeholder-class="ph"
          :disabled="auth.loading"
          confirm-type="done"
          @confirm="handleLogin"
        />
        <view class="eye" @click="showPassword = !showPassword">
          <so-icon :type="showPassword ? 'eye' : 'eye-slash'" size="18" color="#8a94a6"></so-icon>
        </view>
      </view>

      <view v-if="auth.lastError" class="error-tip">{{ auth.lastError }}</view>

      <view class="btn btn-primary btn-block login-btn" :class="{ 'btn-disabled': auth.loading }" @click="handleLogin">
        <text v-if="!auth.loading">登 录</text>
        <text v-else>登录中…</text>
      </view>

      <view class="register-line">
        还没有账号？
        <text class="register-link" @click="goRegister">立即注册</text>
      </view>

      <view class="demo-block">
        <text class="demo-label">演示账号（点击填充）</text>
        <view class="demo-row">
          <view v-for="item in demoAccounts" :key="item.account" class="demo-chip" @click="fillDemo(item)">
            <text class="demo-chip-label">{{ item.label }}</text>
            <text class="demo-chip-name">{{ item.account }}</text>
          </view>
        </view>
      </view>
    </view>

    <view class="footer-tip">
      <view class="pulse-dot"></view>
      <text class="footer-text">数据来自 Spring Boot + MySQL 真实接口</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { DEMO_ACCOUNTS } from '@/common/config'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'

const auth = useAuthStore()
const demoAccounts = DEMO_ACCOUNTS
const account = ref('')
const password = ref('')
const showPassword = ref(false)

onLoad(() => {
  auth.restore()
  if (auth.token && auth.user) {
    uni.switchTab({ url: '/pages/index/index' })
  }
})

function fillDemo(item) {
  account.value = item.account
  password.value = item.password
}

function goRegister() {
  uni.navigateTo({ url: '/pages/register/register' })
}

async function handleLogin() {
  if (auth.loading) return
  if (!account.value || !password.value) {
    uni.showToast({ title: '请输入账号和密码', icon: 'none' })
    return
  }
  try {
    await auth.login(account.value.trim(), password.value)
    useMessageStore().refreshUnread().catch(() => {})
    useMessageStore().initSocket()
    uni.showToast({ title: '欢迎回来，' + auth.name, icon: 'none' })
    setTimeout(() => {
      uni.switchTab({ url: '/pages/index/index' })
    }, 300)
  } catch (err) {
    // 错误信息已写入 auth.lastError
    console.error('[login] 登录异常', err)
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  min-height: 100vh;
  padding: calc(var(--status-bar-height, 0px) + 80rpx) 48rpx calc(40rpx + env(safe-area-inset-bottom));
  box-sizing: border-box;
  background: linear-gradient(180deg, #3b6ef6 0%, #5b8cff 34%, #f5f6fa 64%, #f5f6fa 100%);
  overflow: hidden;
}
.bg-deco { position: absolute; border-radius: 50%; background-color: rgba(255, 255, 255, 0.1); }
.deco-a { width: 420rpx; height: 420rpx; top: -160rpx; right: -140rpx; }
.deco-b { width: 240rpx; height: 240rpx; top: 220rpx; left: -120rpx; background-color: rgba(255, 255, 255, 0.08); }
.brand { position: relative; margin-bottom: 44rpx; }
.brand-logo {
  width: 116rpx; height: 116rpx; border-radius: 34rpx;
  background-color: rgba(255, 255, 255, 0.22);
  display: flex; align-items: center; justify-content: center; margin-bottom: 24rpx;
}
.logo-text { font-size: 60rpx; color: #fff; font-weight: 700; }
.brand-title { display: block; font-size: 52rpx; font-weight: 700; color: #fff; letter-spacing: 2rpx; }
.brand-sub { display: block; margin-top: 10rpx; font-size: 24rpx; color: rgba(255, 255, 255, 0.8); }
.form-card {
  position: relative; background-color: #fff; border-radius: 32rpx;
  padding: 44rpx 40rpx 34rpx; box-shadow: 0 24rpx 60rpx rgba(31, 65, 148, 0.18);
}
.form-title { font-size: 36rpx; font-weight: 700; color: #1f2430; }
.form-tip { margin: 10rpx 0 30rpx; font-size: 22rpx; color: #9aa3b2; line-height: 1.6; }
.input-box {
  display: flex; flex-direction: row; align-items: center; height: 92rpx;
  padding: 0 26rpx; background-color: #f6f8fc; border-radius: 20rpx;
  margin-bottom: 20rpx; border: 2rpx solid transparent;
}
.input { flex: 1; height: 92rpx; margin-left: 16rpx; font-size: 28rpx; color: #1f2430; background-color: transparent; }
.ph { color: #b6bfcc; font-size: 26rpx; }
.eye { padding: 10rpx; }
.error-tip { margin: -4rpx 0 16rpx; font-size: 24rpx; color: #ef4444; }
.login-btn { margin-top: 10rpx; height: 92rpx; border-radius: 46rpx; letter-spacing: 8rpx; }
.register-line { margin-top: 22rpx; text-align: center; font-size: 24rpx; color: #8a94a6; }
.register-link { color: #3b6ef6; font-weight: 500; }
.demo-block { margin-top: 28rpx; padding-top: 24rpx; border-top: 1rpx solid #f0f3f8; }
.demo-label { font-size: 22rpx; color: #9aa3b2; }
.demo-row { display: flex; flex-direction: row; margin-top: 14rpx; }
.demo-chip {
  flex: 1; margin-right: 14rpx; padding: 12rpx 0; border-radius: 16rpx;
  background-color: #f6f8fc; display: flex; flex-direction: column; align-items: center;
}
.demo-chip:last-child { margin-right: 0; }
.demo-chip:active { background-color: #eaf1ff; }
.demo-chip-label { font-size: 22rpx; color: #5b6577; }
.demo-chip-name { margin-top: 4rpx; font-size: 24rpx; color: #3b6ef6; font-weight: 600; }
.footer-tip { display: flex; flex-direction: row; align-items: center; justify-content: center; margin-top: 36rpx; }
.footer-text { margin-left: 12rpx; font-size: 22rpx; color: #8a94a6; }
</style>
