<template>
  <view class="page">
    <view v-if="loading" class="loading-wrap">
      <skeleton-list :rows="2"></skeleton-list>
    </view>

    <template v-else-if="post">
      <view class="content">
        <post-card
          :post="post"
          :clamp="false"
          @like="handleLike"
          @favorite="handleFavorite"
          @user="openUser"
          @comment="focusComment"
          @preview="previewPostImage"
        ></post-card>

        <view class="comment-card">
          <view class="section-row">
            <text class="section-title">评论 {{ post.commentCount || 0 }}</text>
            <text v-if="!post.isMine" class="comment-hint" @click="startChat">私信作者 ›</text>
          </view>
          <view v-if="!comments.length" class="comment-empty">还没有评论，来抢沙发～</view>
          <view v-for="item in comments" :key="item.id" class="comment-item">
            <avatar-view :user="item.user" size="sm" clickable @click="openUser(item.user)"></avatar-view>
            <view class="comment-body">
              <view class="comment-top">
                <text class="comment-name">{{ item.user.name }}</text>
                <text class="comment-time">{{ relativeTime(item.createTime) }}</text>
              </view>
              <text class="comment-content">
                <text v-if="item.replyTo" class="reply-to">回复 @{{ item.replyTo.name }}：</text>{{ item.content }}
              </text>
              <view class="comment-actions">
                <view class="mini-action" @click="reply(item)">回复</view>
                <view class="mini-action" @click="likeComment(item)">
                  <so-icon :type="item.liked ? 'heart-filled' : 'heart'" :size="13" :color="item.liked ? '#ef4444' : '#9aa3b2'"></so-icon>
                  <text class="mini-text" :style="{ color: item.liked ? '#ef4444' : '#9aa3b2' }">{{ item.likeCount || 0 }}</text>
                </view>
              </view>
            </view>
          </view>
        </view>
        <view class="page-space"></view>
      </view>

      <!-- 底部固定输入栏：直接输入发送即评论；点某条评论的「回复」后输入即回复 -->
      <view class="bottom-bar">
        <view v-if="replyTarget" class="reply-chip" @click="cancelReply">
          <text class="reply-chip-text">回复 @{{ replyTarget.user.name }}</text>
          <text class="reply-chip-close">×</text>
        </view>
        <view class="bar-main">
          <view class="bar-tool" @click="handleLike">
            <so-icon :type="post.liked ? 'heart-filled' : 'heart'" size="19" :color="post.liked ? '#ef4444' : '#5b6577'"></so-icon>
            <text class="tool-count" :style="{ color: post.liked ? '#ef4444' : '#8a94a6' }">{{ post.likeCount }}</text>
          </view>
          <view class="bar-tool" @click="handleFavorite">
            <so-icon :type="post.favorited ? 'star-filled' : 'star'" size="19" :color="post.favorited ? '#f59e0b' : '#5b6577'"></so-icon>
          </view>
          <view v-if="!post.isMine" class="bar-tool" @click="startChat">
            <so-icon type="chatbubble" size="18" color="#5b6577"></so-icon>
          </view>
          <input
            v-model="content"
            class="comment-input"
            :focus="inputFocus"
            :placeholder="replyTarget ? '回复 @' + replyTarget.user.name : '写评论…'"
            placeholder-class="ph"
            confirm-type="send"
            :disabled="sending"
            @confirm="sendComment"
            @blur="inputFocus = false"
          />
          <view class="send-btn" :class="{ disabled: !content.trim() || sending }" @click="sendComment">
            {{ sending ? '发送中' : '发送' }}
          </view>
        </view>
      </view>
    </template>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { get, post as httpPost } from '@/utils/request'
import { imageUrl, relativeTime } from '@/common/format'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'
import { useUiStore } from '@/stores/ui'

const auth = useAuthStore()
const message = useMessageStore()
const ui = useUiStore()

const postId = ref(0)
const post = ref(null)
const comments = ref([])
const loading = ref(true)
const content = ref('')
const replyTarget = ref(null)
const inputFocus = ref(false)
const sending = ref(false)

onLoad((options) => {
  postId.value = Number(options.id || 0)
  load()
})

async function load() {
  loading.value = true
  try {
    const [detail, commentList] = await Promise.all([
      get('/api/posts/' + postId.value),
      get('/api/posts/' + postId.value + '/comments')
    ])
    post.value = detail
    comments.value = commentList || []
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

async function reloadComments() {
  try {
    comments.value = (await get('/api/posts/' + postId.value + '/comments')) || []
    if (post.value) post.value.commentCount = comments.value.length
  } catch (e) {
    /* 忽略 */
  }
}

function focusComment() {
  inputFocus.value = true
}

function reply(item) {
  replyTarget.value = item
  inputFocus.value = true
}

function cancelReply() {
  replyTarget.value = null
  inputFocus.value = false
}

async function sendComment() {
  const text = content.value.trim()
  if (!text || sending.value) return
  sending.value = true
  try {
    await httpPost('/api/posts/' + postId.value + '/comments', {
      content: text,
      parentId: replyTarget.value ? replyTarget.value.id : null
    })
    content.value = ''
    replyTarget.value = null
    inputFocus.value = false
    await reloadComments()
    ui.toast('评论成功')
  } catch (e) {
    ui.toast(e.message)
  } finally {
    sending.value = false
  }
}

async function likeComment(item) {
  try {
    const res = await httpPost('/api/comments/' + item.id + '/like')
    item.liked = res.liked
    item.likeCount = res.likeCount
  } catch (e) {
    ui.toast(e.message)
  }
}

async function handleLike() {
  try {
    const res = await httpPost('/api/posts/' + postId.value + '/like')
    post.value.liked = res.liked
    post.value.likeCount = res.likeCount
  } catch (e) {
    ui.toast(e.message)
  }
}

async function handleFavorite() {
  try {
    const res = await httpPost('/api/posts/' + postId.value + '/favorite')
    post.value.favorited = res.favorited
    ui.toast(res.favorited ? '已收藏' : '已取消收藏')
  } catch (e) {
    ui.toast(e.message)
  }
}

function previewPostImage(index) {
  const urls = (post.value.images || []).map(imageUrl)
  if (urls.length) uni.previewImage({ urls, current: urls[index] })
}

function openUser(user) {
  if (!user || !user.id) return
  uni.navigateTo({ url: '/pages/user/home?id=' + user.id })
}

async function startChat() {
  if (!post.value || !post.value.user) return
  if (post.value.user.id === auth.userId) {
    ui.toast('不能给自己发私信')
    return
  }
  try {
    const conv = await message.openConversationWith(post.value.user.id)
    uni.navigateTo({
      url: '/pages/message/chat?id=' + conv.id + '&name=' + encodeURIComponent(post.value.user.name)
    })
  } catch (e) {
    ui.toast(e.message)
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; padding-bottom: calc(120rpx + env(safe-area-inset-bottom)); box-sizing: border-box; }
.content { padding: 22rpx 24rpx 0; }
.page-space { height: 20rpx; }
.loading-wrap { padding: 24rpx; }
.comment-card { background-color: #fff; border-radius: 24rpx; padding: 26rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.section-row { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 12rpx; }
.section-title { font-size: 28rpx; font-weight: 700; color: #1f2430; }
.comment-hint { font-size: 23rpx; color: #3b6ef6; }
.comment-empty { padding: 50rpx 0; text-align: center; color: #a6b0bf; font-size: 24rpx; }
.comment-item { display: flex; flex-direction: row; padding: 20rpx 0; border-bottom: 1rpx solid #f6f8fb; }
.comment-item:last-child { border-bottom: none; }
.comment-body { flex: 1; min-width: 0; margin-left: 16rpx; }
.comment-top { display: flex; flex-direction: row; align-items: center; }
.comment-name { font-size: 25rpx; color: #3b6ef6; font-weight: 500; }
.comment-time { margin-left: auto; font-size: 21rpx; color: #b6bfcc; }
.comment-content { display: block; margin-top: 6rpx; font-size: 26rpx; color: #2b3341; line-height: 1.6; }
.reply-to { color: #3b6ef6; }
.comment-actions { display: flex; flex-direction: row; align-items: center; margin-top: 8rpx; }
.mini-action { display: flex; flex-direction: row; align-items: center; margin-right: 30rpx; font-size: 22rpx; color: #9aa3b2; }
.mini-text { margin-left: 6rpx; font-size: 22rpx; }

/* 底部固定输入栏 */
.bottom-bar {
  position: fixed; left: 0; right: 0; bottom: 0;
  background-color: #fff;
  padding: 12rpx 20rpx calc(12rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -6rpx 20rpx rgba(31, 41, 55, 0.08);
  box-sizing: border-box;
}
.reply-chip {
  display: flex; flex-direction: row; align-items: center;
  height: 50rpx; margin-bottom: 8rpx;
  padding: 0 16rpx; border-radius: 25rpx;
  background-color: #eaf1ff; color: #3b6ef6;
  align-self: flex-start; max-width: 100%;
}
.reply-chip-text { font-size: 22rpx; }
.reply-chip-close { margin-left: 10rpx; font-size: 26rpx; line-height: 1; }
.bar-main { display: flex; flex-direction: row; align-items: center; }
.bar-tool {
  display: flex; flex-direction: row; align-items: center;
  padding: 8rpx; margin-right: 12rpx; flex-shrink: 0;
}
.tool-count { margin-left: 4rpx; font-size: 21rpx; }
.comment-input {
  flex: 1; height: 72rpx; margin: 0 10rpx;
  padding: 0 24rpx; border-radius: 36rpx;
  background-color: #f5f7fb; font-size: 26rpx; color: #1f2430;
}
.ph { color: #b6bfcc; font-size: 24rpx; }
.send-btn {
  width: 108rpx; height: 68rpx; flex-shrink: 0;
  border-radius: 34rpx; background-color: #3b6ef6; color: #fff;
  font-size: 25rpx; display: flex; align-items: center; justify-content: center;
}
.send-btn.disabled { opacity: 0.45; }
</style>
