<template>
  <view class="page">
    <page-header title="发布动态" subtitle="分享你的校园生活">
      <view class="draft-tip">发布后需审核</view>
    </page-header>

    <view class="content">
      <view class="card">
        <textarea
          v-model="content"
          class="editor"
          placeholder="这一刻的想法…"
          placeholder-class="ph"
          maxlength="1000"
          auto-height
        ></textarea>
        <view class="counter">{{ content.length }}/1000</view>

        <!-- 图片九宫格 -->
        <view class="image-wrap">
          <view v-for="(img, index) in images" :key="img" class="image-item">
            <image :src="imageUrl(img)" class="image-thumb" mode="aspectFill"></image>
            <view class="remove-btn" @click="removeImage(index)">
              <so-icon type="closeempty" size="14" color="#ffffff"></so-icon>
            </view>
          </view>
          <view v-if="images.length < 9" class="add-image" @click="chooseImage">
            <so-icon type="plus" size="26" color="#9aa3b2"></so-icon>
            <text class="add-text">图片</text>
          </view>
        </view>

        <view class="type-row">
          <text class="row-label">动态类型</text>
          <view class="type-chips">
            <view
              v-for="item in postTypes"
              :key="item.key"
              class="type-chip"
              :class="{ active: type === item.key }"
              :style="type === item.key ? { backgroundColor: item.color, color: '#fff' } : {}"
              @click="type = item.key"
            >{{ item.label }}</view>
          </view>
        </view>

        <view class="topic-row">
          <text class="row-label">选择话题（可多选）</text>
          <view class="topic-chips">
            <view
              v-for="topic in topics"
              :key="topic.id || topic.name"
              class="topic-chip"
              :class="{ active: topicIds.includes(topic.id) }"
              @click="toggleTopic(topic.id)"
            >#{{ topic.name }}</view>
          </view>
        </view>
      </view>

      <view class="notice-card">
        <so-icon type="info" size="14" color="#f59e0b"></so-icon>
        <text class="notice-text">根据平台规范，动态发布后需要管理员审核通过才会展示在广场，审核结果会通过系统通知告知你。</text>
      </view>

      <view class="btn btn-primary btn-block publish-btn" :class="{ 'btn-disabled': submitting }" @click="submit">
        {{ submitting ? '发布中…' : '发布动态' }}
      </view>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { onLoad, onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { POST_TYPES } from '@/common/config'
import { imageUrl } from '@/common/format'
import { post, uploadImage } from '@/utils/request'
import { useAuthStore } from '@/stores/auth'
import { useFeedStore } from '@/stores/feed'
import { useUiStore } from '@/stores/ui'
import { useAuthGuard } from '@/utils/authGuard'

const auth = useAuthStore()
const feed = useFeedStore()
const ui = useUiStore()
const { check } = useAuthGuard()

const postTypes = POST_TYPES
const content = ref('')
const images = ref([])
const type = ref('normal')
const topicIds = ref([])
const submitting = ref(false)
const topics = ref([])

onLoad(() => {
  feed.fetchTopics().then((list) => {
    topics.value = (list || []).slice(0, 10)
  }).catch(() => {})
})

onShow(() => {
  check()
})

function toggleTopic(id) {
  const index = topicIds.value.indexOf(id)
  if (index >= 0) topicIds.value.splice(index, 1)
  else topicIds.value.push(id)
}

function chooseImage() {
  uni.chooseImage({
    count: 9 - images.value.length,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: async (res) => {
      const paths = res.tempFilePaths || []
      for (const path of paths) {
        try {
          const data = await uploadImage(path)
          images.value.push(data.url)
        } catch (e) {
          ui.toast(e.message)
        }
      }
    }
  })
}

function removeImage(index) {
  images.value.splice(index, 1)
}

async function submit() {
  if (submitting.value) return
  if (!content.value.trim() && !images.value.length) {
    ui.toast('请输入内容或选择图片')
    return
  }
  submitting.value = true
  try {
    await post('/api/posts', {
      content: content.value.trim(),
      images: images.value,
      type: type.value,
      topicIds: topicIds.value
    })
    ui.toast('发布成功，等待管理员审核')
    content.value = ''
    images.value = []
    type.value = 'normal'
    topicIds.value = []
    uni.$emit('campus:post-created')
    setTimeout(() => {
      uni.switchTab({ url: '/pages/index/index' })
    }, 800)
  } catch (e) {
    ui.toast(e.message)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.draft-tip {
  height: 52rpx; padding: 0 20rpx; border-radius: 26rpx;
  background-color: rgba(255, 255, 255, 0.2); color: #fff;
  font-size: 22rpx; line-height: 52rpx;
}
.card { background-color: #fff; border-radius: 24rpx; padding: 28rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.editor { width: 100%; min-height: 220rpx; font-size: 29rpx; color: #1f2430; line-height: 1.7; }
.ph { color: #b6bfcc; }
.counter { text-align: right; font-size: 21rpx; color: #b6bfcc; margin-top: 6rpx; }
.image-wrap { display: flex; flex-wrap: wrap; margin-top: 18rpx; }
.image-item { position: relative; width: 30.5%; margin: 0 3% 3% 0; }
.image-item:nth-child(3n) { margin-right: 0; }
.image-thumb { width: 100%; height: 190rpx; border-radius: 14rpx; background-color: #eef1f7; }
.remove-btn {
  position: absolute; top: -10rpx; right: -10rpx; width: 40rpx; height: 40rpx;
  border-radius: 50%; background-color: rgba(0, 0, 0, 0.55);
  display: flex; align-items: center; justify-content: center;
}
.add-image {
  width: 30.5%; height: 190rpx; border-radius: 14rpx;
  background-color: #f6f8fc; border: 2rpx dashed #d5dbe6;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
}
.add-text { margin-top: 6rpx; font-size: 21rpx; color: #9aa3b2; }
.type-row { display: flex; flex-direction: row; align-items: center; margin-top: 26rpx; }
.row-label { width: 130rpx; font-size: 25rpx; color: #5b6577; flex-shrink: 0; }
.type-chips { display: flex; flex-direction: row; flex-wrap: wrap; flex: 1; }
.type-chip {
  height: 54rpx; padding: 0 24rpx; margin: 0 12rpx 8rpx 0; border-radius: 27rpx;
  background-color: #f3f5f9; color: #5b6577; font-size: 23rpx; line-height: 54rpx;
}
.topic-row { display: flex; flex-direction: row; margin-top: 20rpx; }
.topic-chips { display: flex; flex-direction: row; flex-wrap: wrap; flex: 1; }
.topic-chip {
  height: 50rpx; padding: 0 20rpx; margin: 0 12rpx 10rpx 0; border-radius: 25rpx;
  background-color: #f3f5f9; color: #5b6577; font-size: 22rpx; line-height: 50rpx;
}
.topic-chip.active { background-color: #eaf1ff; color: #3b6ef6; font-weight: 600; }
.notice-card {
  display: flex; flex-direction: row; align-items: flex-start;
  background-color: #fff8ec; border-radius: 18rpx; padding: 20rpx 22rpx; margin: 20rpx 0;
}
.notice-text { flex: 1; margin-left: 10rpx; font-size: 22rpx; color: #b45309; line-height: 1.6; }
.publish-btn { height: 88rpx; }

@media screen and (min-width: 960px) {
  .image-thumb { height: auto; aspect-ratio: 1 / 1; }
}
</style>
