<template>
  <so-popup v-model="visible" position="bottom" @close="$emit('update:modelValue', false)">
    <view class="comment-sheet">
      <view class="sheet-head">
        <text class="sheet-title">评论 {{ comments.length ? '(' + comments.length + ')' : '' }}</text>
        <view class="close-btn" @click="close">
          <so-icon type="closeempty" size="18" color="#9aa3b2"></so-icon>
        </view>
      </view>

      <scroll-view scroll-y class="comment-scroll" :scroll-into-view="scrollTarget" scroll-with-animation>
        <view v-if="!comments.length" class="comment-empty">还没有评论，来说两句吧～</view>
        <view v-for="(item, index) in comments" :id="'comment-' + index" :key="item.id" class="comment-item">
          <avatar-view :user="item.user" size="sm" clickable @click="$emit('user', item.user)"></avatar-view>
          <view class="comment-body">
            <view class="comment-top">
              <text class="comment-name">{{ item.user.name }}</text>
              <text class="comment-time">{{ relativeTime(item.createTime) }}</text>
            </view>
            <text class="comment-content">
              <text v-if="item.replyTo" class="reply-to">回复 @{{ item.replyTo.name }}：</text>{{ item.content }}
            </text>
            <view class="comment-actions">
              <view class="mini-action" @click="replyTo(item)">回复</view>
              <view class="mini-action" @click="$emit('like', item)">
                <so-icon :type="item.liked ? 'heart-filled' : 'heart'" :size="13" :color="item.liked ? '#ef4444' : '#9aa3b2'"></so-icon>
                <text class="mini-text" :style="{ color: item.liked ? '#ef4444' : '#9aa3b2' }">{{ item.likeCount || 0 }}</text>
              </view>
            </view>
          </view>
        </view>
        <view class="scroll-space"></view>
      </scroll-view>

      <view class="input-bar">
        <text v-if="replyTarget" class="reply-hint" @click="replyTarget = null">
          回复 @{{ replyTarget.user.name }} ×
        </text>
        <view class="input-row">
          <input
            v-model="content"
            class="comment-input"
            :placeholder="replyTarget ? '回复 @' + replyTarget.user.name : '说点什么…'"
            placeholder-class="ph"
            confirm-type="send"
            @confirm="submit"
          />
          <view class="send-btn" :class="{ disabled: !content.trim() }" @click="submit">发送</view>
        </view>
      </view>
    </view>
  </so-popup>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { relativeTime } from '@/common/format'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  comments: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue', 'submit', 'like', 'user'])

const content = ref('')
const replyTarget = ref(null)
const scrollTarget = ref('')

watch(
  () => props.comments.length,
  (len) => {
    if (len) scrollTarget.value = 'comment-' + (len - 1)
  }
)

function handleReplyTarget(item) {
  replyTarget.value = item
}

onMounted(() => {
  uni.$on('campus:reply-target', handleReplyTarget)
})

onUnmounted(() => {
  uni.$off('campus:reply-target', handleReplyTarget)
})

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

function close() {
  emit('update:modelValue', false)
  replyTarget.value = null
}

function replyTo(item) {
  replyTarget.value = item
}

function submit() {
  const text = content.value.trim()
  if (!text) return
  emit('submit', { content: text, parentId: replyTarget.value ? replyTarget.value.id : null })
  content.value = ''
  replyTarget.value = null
}
</script>

<style scoped>
.comment-sheet {
  background-color: #fff;
  border-radius: 28rpx 28rpx 0 0;
  padding: 24rpx 24rpx calc(20rpx + env(safe-area-inset-bottom));
  max-height: 76vh;
  display: flex;
  flex-direction: column;
}
.sheet-head { display: flex; flex-direction: row; align-items: center; justify-content: center; position: relative; padding-bottom: 16rpx; border-bottom: 1rpx solid #f4f6fa; }
.sheet-title { font-size: 28rpx; font-weight: 600; color: #1f2430; }
.close-btn { position: absolute; right: 0; top: 2rpx; padding: 8rpx; }
.comment-scroll { flex: 1; max-height: 52vh; }
.comment-empty { padding: 60rpx 0; text-align: center; color: #a6b0bf; font-size: 24rpx; }
.comment-item { display: flex; flex-direction: row; padding: 20rpx 0; border-bottom: 1rpx solid #f6f8fb; }
.comment-body { flex: 1; min-width: 0; margin-left: 16rpx; }
.comment-top { display: flex; flex-direction: row; align-items: center; }
.comment-name { font-size: 25rpx; color: #3b6ef6; font-weight: 500; }
.comment-time { margin-left: auto; font-size: 21rpx; color: #b6bfcc; }
.comment-content { display: block; margin-top: 6rpx; font-size: 26rpx; color: #2b3341; line-height: 1.6; }
.reply-to { color: #3b6ef6; }
.comment-actions { display: flex; flex-direction: row; align-items: center; margin-top: 8rpx; }
.mini-action { display: flex; flex-direction: row; align-items: center; margin-right: 30rpx; font-size: 22rpx; color: #9aa3b2; }
.mini-text { margin-left: 6rpx; font-size: 22rpx; }
.scroll-space { height: 20rpx; }
.input-bar { padding-top: 14rpx; border-top: 1rpx solid #f4f6fa; }
.reply-hint { display: block; font-size: 22rpx; color: #3b6ef6; margin-bottom: 8rpx; }
.input-row { display: flex; flex-direction: row; align-items: center; }
.comment-input {
  flex: 1; height: 72rpx; background-color: #f5f7fb; border-radius: 36rpx;
  padding: 0 28rpx; font-size: 26rpx; color: #1f2430;
}
.ph { color: #b6bfcc; }
.send-btn {
  margin-left: 16rpx; width: 120rpx; height: 72rpx; border-radius: 36rpx;
  background-color: #3b6ef6; color: #fff; font-size: 26rpx;
  display: flex; align-items: center; justify-content: center;
}
.send-btn.disabled { opacity: 0.5; }
</style>
