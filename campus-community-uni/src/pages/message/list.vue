<template>
  <view class="page">
    <page-header title="消息" subtitle="私信与系统通知">
      <view class="header-badge" v-if="totalUnread > 0">{{ totalUnread > 99 ? '99+' : totalUnread }}</view>
    </page-header>

    <view class="content">
      <view class="tab-bar">
        <view class="tab-item" :class="{ active: tab === 'chat' }" @click="switchTab('chat')">
          私信
          <view v-if="message.unreadMessages" class="tab-badge">{{ message.unreadMessages }}</view>
        </view>
        <view class="tab-item" :class="{ active: tab === 'notice' }" @click="switchTab('notice')">
          系统通知
          <view v-if="message.unreadNotifications" class="tab-badge">{{ message.unreadNotifications }}</view>
        </view>
      </view>

      <!-- 私信会话 -->
      <template v-if="tab === 'chat'">
        <skeleton-list v-if="loadingChat && !message.conversations.length" :rows="3"></skeleton-list>
        <view v-else-if="!message.conversations.length" class="empty-wrap">
          <empty-state icon="💬" title="还没有私信" desc="在动态详情或个人主页点击「私信」开始聊天"></empty-state>
        </view>
        <view v-else class="list-card">
          <view
            v-for="item in message.conversations"
            :key="item.id"
            class="chat-row"
            @click="openChat(item)"
          >
            <avatar-view :user="item.otherUser" size="md"></avatar-view>
            <view class="chat-info">
              <view class="chat-top">
                <text class="chat-name">{{ item.otherUser.name }}</text>
                <text class="chat-time">{{ relativeTime(item.lastTime) }}</text>
              </view>
              <text class="chat-last ellipsis">{{ item.lastMessage || '开始聊天吧' }}</text>
            </view>
            <view v-if="item.unread" class="unread-dot">{{ item.unread > 99 ? '99+' : item.unread }}</view>
          </view>
        </view>
      </template>

      <!-- 系统通知 -->
      <template v-else>
        <view class="notice-head">
          <text class="notice-count">共 {{ message.notifTotal }} 条通知</text>
          <text class="read-all" @click="readAll">全部已读</text>
        </view>
        <skeleton-list v-if="loadingNotice && !message.notifications.length" :rows="3"></skeleton-list>
        <view v-else-if="!message.notifications.length" class="empty-wrap">
          <empty-state icon="🔔" title="暂无通知" desc="互动、报名、审核结果都会在这里提醒你"></empty-state>
        </view>
        <view v-else class="list-card">
          <view
            v-for="item in message.notifications"
            :key="item.id"
            class="notice-row"
            :class="{ unread: !item.isRead }"
            @click="openNotice(item)"
          >
            <view class="notice-icon" :style="{ backgroundColor: typeColor(item.type) + '1a' }">
              <so-icon :type="typeIcon(item.type)" size="18" :color="typeColor(item.type)"></so-icon>
            </view>
            <view class="notice-body">
              <view class="notice-top">
                <text class="notice-title">{{ item.title }}</text>
                <text class="notice-time">{{ relativeTime(item.createTime) }}</text>
              </view>
              <text class="notice-content">{{ item.content }}</text>
            </view>
            <view v-if="!item.isRead" class="dot"></view>
          </view>
        </view>
      </template>

      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { relativeTime } from '@/common/format'
import { useMessageStore } from '@/stores/message'
import { useAuthGuard } from '@/utils/authGuard'

const message = useMessageStore()
const { check } = useAuthGuard()

const tab = ref('chat')
const loadingChat = ref(false)
const loadingNotice = ref(false)

const totalUnread = computed(() => message.unreadMessages + message.unreadNotifications)

onShow(() => {
  if (!check()) return
  loadChat()
  loadNotice()
})

onPullDownRefresh(async () => {
  await Promise.all([loadChat(), loadNotice()])
  uni.stopPullDownRefresh()
})

async function loadChat() {
  loadingChat.value = true
  try {
    await message.fetchConversations()
  } catch (e) {
    /* 忽略 */
  } finally {
    loadingChat.value = false
  }
}

async function loadNotice() {
  loadingNotice.value = true
  try {
    await message.fetchNotifications({ reset: true })
  } catch (e) {
    /* 忽略 */
  } finally {
    loadingNotice.value = false
  }
}

function switchTab(value) {
  tab.value = value
}

function openChat(item) {
  uni.navigateTo({ url: '/pages/message/chat?id=' + item.id + '&name=' + encodeURIComponent(item.otherUser.name) })
}

async function openNotice(item) {
  if (!item.isRead) await message.markRead(item.id).catch(() => {})
  if (item.refType === 'post' && item.refId) {
    uni.navigateTo({ url: '/pages/post/detail?id=' + item.refId })
    return
  }
  if (item.refType === 'activity' && item.refId) {
    uni.navigateTo({ url: '/pages/activity/detail?id=' + item.refId })
    return
  }
  if (item.refType === 'announcement') {
    uni.navigateTo({ url: '/pages/notice/list' })
  }
}

async function readAll() {
  try {
    await message.markAllRead()
    uni.showToast({ title: '已全部标记为已读', icon: 'none' })
  } catch (e) {
    uni.showToast({ title: e.message, icon: 'none' })
  }
}

function typeIcon(type) {
  const map = {
    system: 'info',
    activity: 'calendar',
    social: 'chatbubble',
    admin: 'staff',
    points: 'medal',
    survey: 'list'
  }
  return map[type] || 'notification'
}

function typeColor(type) {
  const map = {
    system: '#3b6ef6',
    activity: '#16a34a',
    social: '#db2777',
    admin: '#f59e0b',
    points: '#f97316',
    survey: '#7c3aed'
  }
  return map[type] || '#3b6ef6'
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.header-badge {
  min-width: 48rpx; height: 48rpx; padding: 0 14rpx; border-radius: 24rpx;
  background-color: rgba(255, 255, 255, 0.25); color: #fff;
  font-size: 24rpx; line-height: 48rpx; text-align: center;
}
.tab-bar { display: flex; flex-direction: row; background-color: #fff; border-radius: 20rpx; padding: 8rpx; margin-bottom: 20rpx; }
.tab-item {
  flex: 1; height: 68rpx; border-radius: 16rpx; display: flex; flex-direction: row;
  align-items: center; justify-content: center; font-size: 27rpx; color: #5b6577; position: relative;
}
.tab-item.active { background-color: #eaf1ff; color: #3b6ef6; font-weight: 600; }
.tab-badge {
  min-width: 30rpx; height: 30rpx; padding: 0 8rpx; margin-left: 8rpx; border-radius: 15rpx;
  background-color: #ef4444; color: #fff; font-size: 18rpx; line-height: 30rpx; text-align: center;
}
.list-card { background-color: #fff; border-radius: 24rpx; overflow: hidden; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.chat-row { display: flex; flex-direction: row; align-items: center; padding: 24rpx; border-bottom: 1rpx solid #f6f8fb; }
.chat-row:last-child { border-bottom: none; }
.chat-info { flex: 1; min-width: 0; margin-left: 18rpx; }
.chat-top { display: flex; flex-direction: row; align-items: center; }
.chat-name { font-size: 28rpx; font-weight: 600; color: #1f2430; }
.chat-time { margin-left: auto; font-size: 21rpx; color: #b6bfcc; }
.chat-last { display: block; margin-top: 6rpx; font-size: 24rpx; color: #8a94a6; }
.unread-dot {
  min-width: 36rpx; height: 36rpx; padding: 0 10rpx; margin-left: 14rpx; border-radius: 18rpx;
  background-color: #ef4444; color: #fff; font-size: 20rpx; line-height: 36rpx; text-align: center;
}
.notice-head { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 14rpx; }
.notice-count { font-size: 22rpx; color: #9aa3b2; }
.read-all { font-size: 23rpx; color: #3b6ef6; }
.notice-row { display: flex; flex-direction: row; align-items: flex-start; padding: 24rpx; border-bottom: 1rpx solid #f6f8fb; position: relative; }
.notice-row:last-child { border-bottom: none; }
.notice-row.unread { background-color: #fafcff; }
.notice-icon { width: 70rpx; height: 70rpx; border-radius: 20rpx; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.notice-body { flex: 1; min-width: 0; margin-left: 16rpx; }
.notice-top { display: flex; flex-direction: row; align-items: center; }
.notice-title { font-size: 27rpx; font-weight: 600; color: #1f2430; }
.notice-time { margin-left: auto; font-size: 21rpx; color: #b6bfcc; }
.notice-content { display: block; margin-top: 6rpx; font-size: 24rpx; color: #8a94a6; line-height: 1.6; }
.dot { position: absolute; right: 18rpx; bottom: 26rpx; width: 14rpx; height: 14rpx; border-radius: 50%; background-color: #ef4444; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
