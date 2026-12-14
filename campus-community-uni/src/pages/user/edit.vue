<template>
  <view class="page">
    <view class="card">
      <view class="section-title">编辑资料</view>
      <view class="section-sub">资料会展示在你的个人主页与动态中</view>

      <view class="field">
        <text class="label">姓名</text>
        <input v-model="form.name" class="field-input" placeholder="请输入姓名" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">个性签名</text>
        <input v-model="form.bio" class="field-input" placeholder="一句话介绍自己" placeholder-class="ph" maxlength="60" />
      </view>
      <view class="field">
        <text class="label">学院</text>
        <input v-model="form.college" class="field-input" placeholder="如 计算机与大数据学院" placeholder-class="ph" />
      </view>
      <view class="field">
        <text class="label">班级</text>
        <input v-model="form.className" class="field-input" placeholder="如 软件工程2401" placeholder-class="ph" />
      </view>

      <view class="field">
        <text class="label">头像颜色</text>
        <view class="color-row">
          <view
            v-for="color in colors"
            :key="color"
            class="color-dot"
            :class="{ active: form.avatarColor === color }"
            :style="{ backgroundColor: color }"
            @click="form.avatarColor = color"
          ></view>
        </view>
      </view>

      <view class="btn btn-primary btn-block save-btn" :class="{ 'btn-disabled': saving }" @click="save">
        {{ saving ? '保存中…' : '保存资料' }}
      </view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { AVATAR_COLORS } from '@/common/config'
import { useAuthStore } from '@/stores/auth'
import { useUiStore } from '@/stores/ui'

const auth = useAuthStore()
const ui = useUiStore()
const colors = AVATAR_COLORS
const saving = ref(false)
const form = reactive({
  name: '',
  bio: '',
  college: '',
  className: '',
  avatarColor: '#3b6ef6'
})

onLoad(() => {
  const user = auth.user || {}
  form.name = user.name || ''
  form.bio = user.bio || ''
  form.college = user.college || ''
  form.className = user.className || ''
  form.avatarColor = user.avatarColor || '#3b6ef6'
})

async function save() {
  if (saving.value) return
  if (!form.name.trim()) {
    ui.toast('姓名不能为空')
    return
  }
  saving.value = true
  try {
    await auth.updateProfile({
      name: form.name.trim(),
      bio: form.bio.trim(),
      college: form.college.trim(),
      className: form.className.trim(),
      avatarColor: form.avatarColor
    })
    ui.toast('资料已保存')
    setTimeout(() => uni.navigateBack(), 500)
  } catch (e) {
    ui.toast(e.message)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; padding: 24rpx; box-sizing: border-box; }
.card { background-color: #fff; border-radius: 24rpx; padding: 32rpx 30rpx; box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); }
.section-title { font-size: 34rpx; font-weight: 700; color: #1f2430; }
.section-sub { margin: 8rpx 0 26rpx; font-size: 23rpx; color: #9aa3b2; }
.field { margin-bottom: 20rpx; }
.label { display: block; font-size: 24rpx; color: #5b6577; margin-bottom: 10rpx; }
.field-input { height: 84rpx; background-color: #f6f8fc; border-radius: 16rpx; padding: 0 24rpx; font-size: 27rpx; color: #1f2430; }
.ph { color: #b6bfcc; }
.color-row { display: flex; flex-direction: row; flex-wrap: wrap; }
.color-dot { width: 64rpx; height: 64rpx; border-radius: 50%; margin: 0 18rpx 12rpx 0; border: 4rpx solid transparent; }
.color-dot.active { border-color: #1f2430; }
.save-btn { margin-top: 16rpx; height: 88rpx; }
</style>
