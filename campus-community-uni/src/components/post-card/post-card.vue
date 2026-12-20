<template>
  <view class="post-card fade-up" @click="$emit('click', post)">
    <view class="post-head">
      <avatar-view :user="post.user" size="sm" clickable @click.stop="$emit('user', post.user)"></avatar-view>
      <view class="head-info">
        <view class="name-row">
          <text class="user-name">{{ post.user.name }}</text>
          <view class="type-tag" :style="{ color: typeMeta.color, backgroundColor: typeMeta.bg }">
            {{ typeMeta.label }}
          </view>
        </view>
        <text class="post-time">
          {{ post.user.className }} · {{ relativeTime(post.createTime) }}
        </text>
      </view>
    </view>

    <view v-if="postTopics.length" class="post-topics">
      <view
        v-for="topic in postTopics"
        :key="topic.id || topic.name"
        class="topic-chip"
        :style="{ color: topicColor(topic.name), backgroundColor: topicColor(topic.name) + '14' }"
      >#{{ topic.name }}</view>
    </view>

    <text class="post-content" :class="{ 'line-clamp': clamp }">{{ post.content }}</text>

    <image-grid
      v-if="post.images && post.images.length"
      :images="post.images"
      @preview="$emit('preview', $event)"
    ></image-grid>

    <view class="post-actions">
      <view class="action-item" @click.stop="$emit('like', post)">
        <so-icon :type="post.liked ? 'heart-filled' : 'heart'" :color="post.liked ? '#ef4444' : '#8a94a6'" size="16"></so-icon>
        <text class="action-text" :style="{ color: post.liked ? '#ef4444' : '#8a94a6' }">{{ post.likeCount || 0 }}</text>
      </view>
      <view class="action-item" @click.stop="$emit('comment', post)">
        <so-icon type="chatbubble" color="#8a94a6" size="16"></so-icon>
        <text class="action-text">{{ post.commentCount || 0 }}</text>
      </view>
      <view class="action-item" @click.stop="$emit('favorite', post)">
        <so-icon :type="post.favorited ? 'star-filled' : 'star'" :color="post.favorited ? '#f59e0b' : '#8a94a6'" size="16"></so-icon>
        <text class="action-text">收藏</text>
      </view>
      <view class="action-item action-right">
        <so-icon type="eye" color="#b6bfcc" size="14"></so-icon>
        <text class="action-text muted">{{ post.viewCount || 0 }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'
import { postTypeMeta, topicColor } from '@/common/config'
import { relativeTime } from '@/common/format'

const props = defineProps({
  post: { type: Object, required: true },
  clamp: { type: Boolean, default: true }
})
defineEmits(['click', 'user', 'like', 'comment', 'favorite', 'preview'])

const typeMeta = computed(() => postTypeMeta(props.post.type))
const postTopics = computed(() => {
  const list = props.post.topics
  if (Array.isArray(list) && list.length) return list
  return props.post.topic ? [{ id: 0, name: props.post.topic }] : []
})
</script>

<style scoped>
.post-card {
  background-color: #fff;
  border-radius: 24rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05);
  box-sizing: border-box;
}
.post-head { display: flex; flex-direction: row; align-items: flex-start; }
.head-info { flex: 1; min-width: 0; margin-left: 16rpx; }
.name-row { display: flex; flex-direction: row; align-items: center; }
.user-name { font-size: 28rpx; font-weight: 600; color: #1f2430; }
.type-tag { margin-left: 12rpx; height: 34rpx; padding: 0 12rpx; border-radius: 17rpx; font-size: 20rpx; line-height: 34rpx; white-space: nowrap; flex-shrink: 0; }
.post-time { display: block; margin-top: 4rpx; font-size: 22rpx; color: #9aa3b2; }
.post-topics { display: flex; flex-direction: row; flex-wrap: wrap; margin-top: 12rpx; }
.topic-chip {
  height: 42rpx; padding: 0 16rpx; margin: 0 8rpx 6rpx 0; border-radius: 21rpx;
  font-size: 22rpx; line-height: 42rpx; flex-shrink: 0; white-space: nowrap;
}
.post-content {
  display: block;
  margin: 18rpx 0 16rpx;
  font-size: 28rpx;
  color: #2b3341;
  line-height: 1.65;
  white-space: pre-wrap;
}
.line-clamp {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 4;
  overflow: hidden;
}
.post-actions {
  display: flex; flex-direction: row; align-items: center;
  margin-top: 18rpx; padding-top: 16rpx; border-top: 1rpx solid #f4f6fa;
}
.action-item { display: flex; flex-direction: row; align-items: center; margin-right: 44rpx; }
.action-item:active { opacity: 0.6; }
.action-right { margin-right: 0; margin-left: auto; }
.action-text { margin-left: 8rpx; font-size: 24rpx; color: #8a94a6; }
</style>
