<template>
  <view class="page">
    <scroll-view scroll-y class="message-scroll" :scroll-into-view="scrollTarget" scroll-with-animation>
      <view class="message-list">
        <view
          v-for="item in messages"
          :key="item.id"
          :id="'msg-' + item.id"
          class="message-row"
          :class="{ mine: item.isMine }"
        >
          <avatar-view v-if="!item.isMine" :user="{ name: otherName, avatarColor: otherColor }" size="sm"></avatar-view>
          <view class="bubble-wrap">
            <view v-if="item.type === 'activity'" class="activity-bubble" @click="openActivity(item.extra)">
              <view class="mini-head">分享了一个活动</view>
              <text class="mini-title">{{ item.content }}</text>
              <text class="mini-more">点击查看活动详情 ›</text>
            </view>
            <image v-else-if="item.type === 'image'" class="image-bubble" :src="imageUrl(item.extra)" mode="widthFix" @click="preview(item.extra)"></image>
            <view v-else class="bubble" :class="{ mine: item.isMine }">
              <text class="bubble-text">{{ item.content }}</text>
            </view>
            <text class="bubble-time">{{ relativeTime(item.createTime) }}</text>
          </view>
          <avatar-view v-if="item.isMine" :user="auth.user" size="sm"></avatar-view>
        </view>
        <view v-if="!messages.length" class="empty-tip">还没有聊天记录，打个招呼吧～</view>
      </view>
      <view class="scroll-space"></view>
    </scroll-view>

    <view class="input-bar">
      <view class="plus-btn" @click="openActivityPicker">
        <so-icon type="plus" size="20" color="#5b6577"></so-icon>
      </view>
      <input v-model="content" class="chat-input" placeholder="发消息…" placeholder-class="ph" confirm-type="send" @confirm="send" />
      <view class="send-btn" :class="{ disabled: !content.trim() }" @click="send">发送</view>
    </view>

    <so-popup v-model="pickerVisible" position="bottom">
      <view class="picker">
        <view class="picker-head">
          <text class="picker-title">分享活动</text>
          <text class="picker-close" @click="pickerVisible = false">关闭</text>
        </view>
        <scroll-view scroll-y class="picker-list">
          <view v-for="act in activityOptions" :key="act.id" class="picker-item" @click="shareActivity(act)">
            <image class="picker-cover" :src="imageUrl(act.cover)" mode="aspectFill"></image>
            <view class="picker-info">
              <text class="picker-name">{{ act.title }}</text>
              <text class="picker-meta">{{ act.location }} · {{ act.signupCount }} 人报名</text>
            </view>
          </view>
          <view v-if="!activityOptions.length" class="empty-tip">暂无活动可分享</view>
        </scroll-view>
      </view>
    </so-popup>
  </view>
</template>

<script setup>
import { nextTick, onUnmounted, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { get } from '@/utils/request'
import { imageUrl, relativeTime } from '@/common/format'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'
import { useUiStore } from '@/stores/ui'
import { onSocketEvent } from '@/utils/socket'

const auth = useAuthStore()
const message = useMessageStore()
const ui = useUiStore()

const conversationId = ref(0)
const otherName = ref('')
const otherColor = ref('#3b6ef6')
const messages = ref([])
const content = ref('')
const scrollTarget = ref('')
const pickerVisible = ref(false)
const activityOptions = ref([])
let offSocketMessage = null
let offSocketOpen = null

onLoad((options) => {
  conversationId.value = Number(options.id || 0)
  otherName.value = options.name ? decodeURIComponent(options.name) : '同学'
  loadMessages()
  loadConversationsForColor()
  // WebSocket 实时推送：对方发来消息立即追加；重连成功后重新拉一次补齐断线期间的消息
  offSocketMessage = onSocketEvent('message', onSocketMessage)
  offSocketOpen = onSocketEvent('open', () => {
    if (conversationId.value) loadMessages()
  })
})

onShow(() => {
  if (conversationId.value) loadMessages()
})

onUnmounted(() => {
  if (offSocketMessage) offSocketMessage()
  if (offSocketOpen) offSocketOpen()
})

function onSocketMessage(data) {
  if (!data || Number(data.conversationId) !== Number(conversationId.value)) return
  const incoming = data.message
  if (incoming && incoming.id && !messages.value.some((item) => item.id === incoming.id)) {
    messages.value = messages.value.concat([incoming])
    nextTick(() => {
      scrollTarget.value = 'msg-' + incoming.id
    })
  }
  // GET messages 会把该会话标记已读，后端随后推送 unread 事件同步未读红点
  loadMessages()
}

async function loadConversationsForColor() {
  try {
    const list = await message.fetchConversations()
    const conv = (list || []).find((item) => item.id === conversationId.value)
    if (conv && conv.otherUser) {
      otherName.value = conv.otherUser.name
      otherColor.value = conv.otherUser.avatarColor
    }
  } catch (e) {
    /* 忽略 */
  }
}

async function loadMessages() {
  if (!conversationId.value) return
  try {
    const list = await message.fetchMessages(conversationId.value)
    const newList = list || []
    const changed = newList.length !== messages.value.length
    messages.value = newList
    if (changed) {
      await nextTick()
      if (newList.length) scrollTarget.value = 'msg-' + newList[newList.length - 1].id
    }
  } catch (e) {
    /* 忽略加载错误 */
  }
}

async function send() {
  const text = content.value.trim()
  if (!text) return
  try {
    await message.sendMessage(conversationId.value, { content: text, type: 'text' })
    content.value = ''
    await loadMessages()
  } catch (e) {
    ui.toast(e.message)
  }
}

async function openActivityPicker() {
  pickerVisible.value = true
  try {
    const res = await get('/api/activities', { page: 1, pageSize: 10 })
    activityOptions.value = res.list || []
  } catch (e) {
    ui.toast(e.message)
  }
}

async function shareActivity(act) {
  pickerVisible.value = false
  try {
    await message.sendMessage(conversationId.value, {
      content: act.title,
      type: 'activity',
      extra: String(act.id)
    })
    await loadMessages()
  } catch (e) {
    ui.toast(e.message)
  }
}

function openActivity(activityId) {
  if (!activityId) return
  uni.navigateTo({ url: '/pages/activity/detail?id=' + activityId })
}

function preview(url) {
  uni.previewImage({ urls: [imageUrl(url)] })
}
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  /* H5 有 44px 导航栏、小程序自带原生导航/ tabBar：用窗高减去窗口占用高度，避免页面比屏幕长 */
  height: calc(100vh - var(--window-top, 0px) - var(--window-bottom, 0px));
  overflow: hidden;
  background-color: #f5f6fa;
  box-sizing: border-box;
}
.message-scroll { flex: 1; min-height: 0; height: 0; }
.message-list { padding: 24rpx 24rpx 0; }
.message-row { display: flex; flex-direction: row; align-items: flex-start; margin-bottom: 28rpx; }
.message-row.mine { justify-content: flex-end; }
.bubble-wrap { max-width: 70%; margin: 0 14rpx; display: flex; flex-direction: column; }
.mine .bubble-wrap { align-items: flex-end; }
.bubble { background-color: #fff; border-radius: 20rpx; padding: 18rpx 22rpx; }
.bubble.mine { background-color: #3b6ef6; }
.bubble-text { font-size: 27rpx; color: #2b3341; line-height: 1.6; white-space: pre-wrap; }
.bubble.mine .bubble-text { color: #fff; }
.bubble-time { margin-top: 6rpx; font-size: 20rpx; color: #b6bfcc; }
.activity-bubble { background-color: #fff; border-radius: 18rpx; padding: 20rpx; border: 2rpx solid #eaf1ff; }
.mini-head { font-size: 21rpx; color: #9aa3b2; }
.mini-title { display: block; margin-top: 8rpx; font-size: 26rpx; font-weight: 600; color: #1f2430; }
.mini-more { display: block; margin-top: 8rpx; font-size: 21rpx; color: #3b6ef6; }
.image-bubble { width: 320rpx; border-radius: 16rpx; }
.empty-tip { padding: 60rpx 0; text-align: center; font-size: 24rpx; color: #a6b0bf; }
.scroll-space { height: 30rpx; }
.input-bar {
  flex-shrink: 0;
  display: flex; flex-direction: row; align-items: center;
  background-color: #fff; padding: 16rpx 24rpx calc(16rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -6rpx 20rpx rgba(31, 41, 55, 0.06);
}
.plus-btn { width: 64rpx; height: 64rpx; border-radius: 50%; background-color: #f3f5f9; display: flex; align-items: center; justify-content: center; }
.chat-input { flex: 1; height: 72rpx; margin: 0 16rpx; padding: 0 24rpx; background-color: #f5f7fb; border-radius: 36rpx; font-size: 26rpx; }
.ph { color: #b6bfcc; }
.send-btn { width: 110rpx; height: 68rpx; border-radius: 34rpx; background-color: #3b6ef6; color: #fff; font-size: 25rpx; display: flex; align-items: center; justify-content: center; }
.send-btn.disabled { opacity: 0.5; }
.picker { background-color: #fff; border-radius: 28rpx 28rpx 0 0; padding: 24rpx; max-height: 70vh; }
.picker-head { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 16rpx; }
.picker-title { font-size: 28rpx; font-weight: 700; color: #1f2430; }
.picker-close { font-size: 23rpx; color: #3b6ef6; }
.picker-list { max-height: 56vh; }
.picker-item { display: flex; flex-direction: row; align-items: center; padding: 16rpx 0; border-bottom: 1rpx solid #f6f8fb; }
.picker-cover { width: 140rpx; height: 96rpx; border-radius: 12rpx; background-color: #eef1f7; }
.picker-info { flex: 1; min-width: 0; margin-left: 16rpx; }
.picker-name { display: block; font-size: 26rpx; font-weight: 600; color: #1f2430; }
.picker-meta { display: block; margin-top: 6rpx; font-size: 21rpx; color: #9aa3b2; }
</style>
