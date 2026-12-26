<template>
  <view class="page">
    <page-header title="我的" :subtitle="auth.isLoggedIn ? auth.roleLabel : '未登录'">
      <view class="icon-btn" @click="goEdit">
        <so-icon type="gear" size="20" color="#ffffff"></so-icon>
      </view>
    </page-header>

    <view class="content">
      <!-- 个人信息 -->
      <view class="profile-card" @click="goHome">
        <avatar-view :user="auth.user" size="lg"></avatar-view>
        <view class="profile-info">
          <view class="name-row">
            <text class="profile-name">{{ auth.name }}</text>
            <view class="role-tag">{{ auth.roleLabel }}</view>
          </view>
          <text class="profile-meta">{{ (auth.user && auth.user.college) || '未填写学院' }} · {{ (auth.user && auth.user.className) || '未填写班级' }}</text>
          <text class="profile-bio">{{ (auth.user && auth.user.bio) || '这个人很懒，还没有填写个性签名' }}</text>
        </view>
        <view class="points-box">
          <text class="points-value">{{ auth.points }}</text>
          <text class="points-label">积分</text>
        </view>
      </view>

      <!-- 数据概览 -->
      <view class="stats-card">
        <stat-item label="我的动态" :value="overview.posts" color="#3b6ef6" @click="go('/pages/mine/posts')"></stat-item>
        <stat-item label="我的活动" :value="overview.activities || overview.enrollments" color="#16a34a" @click="go('/pages/mine/enrollments')"></stat-item>
        <stat-item label="我的收藏" :value="overview.favorites" color="#f59e0b" @click="go('/pages/mine/favorites')"></stat-item>
        <stat-item label="未读消息" :value="unreadCount" color="#db2777" @click="goMessages"></stat-item>
      </view>

      <!-- 常用功能 -->
      <view class="menu-card">
        <view class="menu-item" @click="go('/pages/mine/posts')">
          <view class="menu-icon" style="background-color: #eaf1ff"><so-icon type="compose" size="17" color="#3b6ef6"></so-icon></view>
          <text class="menu-text">我的动态</text>
          <text class="menu-extra">{{ overview.posts }} 条</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
        <view class="menu-item" @click="go('/pages/mine/enrollments')">
          <view class="menu-icon" style="background-color: #e9f8ee"><so-icon type="calendar" size="17" color="#16a34a"></so-icon></view>
          <text class="menu-text">我的活动</text>
          <text class="menu-extra">{{ overview.activities || overview.enrollments }} 个</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
        <view class="menu-item" @click="go('/pages/mine/favorites')">
          <view class="menu-icon" style="background-color: #fff5e6"><so-icon type="star" size="17" color="#f59e0b"></so-icon></view>
          <text class="menu-text">我的收藏</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
        <view class="menu-item" @click="go('/pages/mine/evaluations')">
          <view class="menu-icon" style="background-color: #f1eaff"><so-icon type="star-filled" size="17" color="#7c3aed"></so-icon></view>
          <text class="menu-text">我的评价</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
        <view class="menu-item" @click="go('/pages/user/blocks')">
          <view class="menu-icon" style="background-color: #f1f3f8"><so-icon type="locked" size="17" color="#64748b"></so-icon></view>
          <text class="menu-text">黑名单</text>
          <text class="menu-extra">查看与管理</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
      </view>

      <!-- 教师功能 -->
      <view v-if="auth.isTeacher || auth.isAdmin" class="menu-card">
        <view class="group-title">教师功能</view>
        <view class="menu-item" @click="go('/pages/teacher/activity-edit')">
          <view class="menu-icon" style="background-color: #eaf1ff"><so-icon type="plus" size="17" color="#3b6ef6"></so-icon></view>
          <text class="menu-text">发布活动</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
      </view>

      <!-- 管理员功能 -->
      <view v-if="auth.isAdmin" class="menu-card">
        <view class="group-title">管理员功能</view>
        <view class="menu-item" @click="go('/pages/admin/review')">
          <view class="menu-icon" style="background-color: #fff5e6"><so-icon type="checkbox-filled" size="17" color="#f59e0b"></so-icon></view>
          <text class="menu-text">内容审核</text>
          <text class="menu-extra">{{ overview.pendingPosts }} 条待审</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
        <view class="menu-item" @click="go('/pages/admin/notices')">
          <view class="menu-icon" style="background-color: #eaf1ff"><so-icon type="notification-filled" size="17" color="#3b6ef6"></so-icon></view>
          <text class="menu-text">通知管理</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
        <view class="menu-item" @click="go('/pages/admin/users')">
          <view class="menu-icon" style="background-color: #e9f8ee"><so-icon type="staff" size="17" color="#16a34a"></so-icon></view>
          <text class="menu-text">用户管理</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
      </view>

      <!-- 其他 -->
      <view class="menu-card">
        <view class="menu-item" @click="go('/pages/user/edit')">
          <view class="menu-icon" style="background-color: #f3f5f9"><so-icon type="person" size="17" color="#5b6577"></so-icon></view>
          <text class="menu-text">编辑资料</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
        <view class="menu-item" @click="go('/pages/about/about')">
          <view class="menu-icon" style="background-color: #f3f5f9"><so-icon type="info" size="17" color="#5b6577"></so-icon></view>
          <text class="menu-text">关于校园圈</text>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
      </view>

      <view class="btn btn-danger btn-block logout-btn" @click="handleLogout">退出登录</view>
      <view class="version-line">校园圈 v1.0.0 · uni-app 工程</view>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { get } from '@/utils/request'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'
import { useAuthGuard } from '@/utils/authGuard'

const auth = useAuthStore()
const message = useMessageStore()
const { check } = useAuthGuard()

const overview = ref({
  posts: 0,
  enrollments: 0,
  favorites: 0,
  notifications: 0,
  unreadMessages: 0,
  points: 0,
  pendingPosts: 0
})
// 未读消息 = 私信未读 + 系统通知未读；直接读取 message store，WebSocket 推送更新后数字即时变化
const unreadCount = computed(() => (Number(message.unreadMessages) || 0) + (Number(message.unreadNotifications) || 0))

onShow(() => {
  if (!check()) return
  loadOverview()
  message.refreshUnread().catch(() => {})
})

async function loadOverview() {
  try {
    const data = await get('/api/my/overview')
    overview.value = { ...overview.value, ...data }
  } catch (e) {
    /* 忽略 */
  }
}

function go(url) {
  uni.navigateTo({ url })
}

function goHome() {
  uni.navigateTo({ url: '/pages/user/home?id=' + auth.userId })
}

function goEdit() {
  uni.navigateTo({ url: '/pages/user/edit' })
}

function goMessages() {
  uni.switchTab({ url: '/pages/message/list' })
}

function handleLogout() {
  uni.showModal({
    title: '退出登录',
    content: '退出后需要重新登录，确定退出？',
    success: async (res) => {
      if (!res.confirm) return
      auth.logout()
      uni.removeTabBarBadge({ index: 3, fail: () => {} })
      uni.reLaunch({ url: '/pages/login/login' })
    }
  })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.icon-btn {
  width: 64rpx; height: 64rpx; border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.2);
  display: flex; align-items: center; justify-content: center;
}
.profile-card {
  display: flex; flex-direction: row; align-items: center;
  background-color: #fff; border-radius: 24rpx; padding: 28rpx;
  box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.06); margin-bottom: 20rpx;
}
.profile-info { flex: 1; min-width: 0; margin-left: 22rpx; }
.name-row { display: flex; flex-direction: row; align-items: center; }
.profile-name { font-size: 34rpx; font-weight: 700; color: #1f2430; }
.role-tag {
  margin-left: 12rpx; height: 38rpx; padding: 0 14rpx; border-radius: 19rpx;
  background-color: #eaf1ff; color: #3b6ef6; font-size: 21rpx; line-height: 38rpx;
}
.profile-meta { display: block; margin-top: 8rpx; font-size: 22rpx; color: #8a94a6; }
.profile-bio { display: block; margin-top: 6rpx; font-size: 22rpx; color: #b6bfcc; }
.points-box { display: flex; flex-direction: column; align-items: center; padding-left: 16rpx; }
.points-value { font-size: 40rpx; font-weight: 700; color: #f59e0b; }
.points-label { font-size: 20rpx; color: #9aa3b2; }
.stats-card {
  display: flex; flex-direction: row; align-items: center;
  background-color: #fff; border-radius: 24rpx; padding: 26rpx 10rpx;
  box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); margin-bottom: 20rpx;
}
.menu-card {
  background-color: #fff; border-radius: 24rpx; padding: 8rpx 26rpx;
  box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.05); margin-bottom: 20rpx;
}
.group-title { padding: 18rpx 0 6rpx; font-size: 22rpx; color: #9aa3b2; }
.menu-item { display: flex; flex-direction: row; align-items: center; padding: 24rpx 0; border-bottom: 1rpx solid #f6f8fb; }
.menu-item:last-child { border-bottom: none; }
.menu-icon { width: 60rpx; height: 60rpx; border-radius: 18rpx; display: flex; align-items: center; justify-content: center; margin-right: 20rpx; }
.menu-text { flex: 1; font-size: 27rpx; color: #1f2430; }
.menu-extra { margin-right: 10rpx; font-size: 22rpx; color: #9aa3b2; }
.logout-btn { margin-top: 10rpx; height: 88rpx; }
.version-line { margin-top: 26rpx; text-align: center; font-size: 21rpx; color: #b6bfcc; }
</style>
