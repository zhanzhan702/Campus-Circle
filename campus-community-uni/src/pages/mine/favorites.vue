<template>
  <view class="page">
    <view class="tab-bar">
      <view class="tab-item" :class="{ active: tab === 'post' }" @click="switchTab('post')">收藏的动态</view>
      <view class="tab-item" :class="{ active: tab === 'activity' }" @click="switchTab('activity')">收藏的活动</view>
    </view>

    <view class="content">
      <skeleton-list v-if="loading" :rows="2"></skeleton-list>
      <template v-else>
        <view v-if="!current.length" class="empty-wrap">
          <empty-state icon="⭐" title="还没有收藏内容" desc="看到喜欢的动态或活动可以点收藏"></empty-state>
        </view>
        <template v-else>
          <template v-if="tab === 'post'">
            <post-card
              v-for="item in current"
              :key="item.id"
              :post="item.post"
              @click="openPost(item.post)"
              @like="likePost(item)"
              @favorite="unfavoritePost(item)"
            ></post-card>
          </template>
          <template v-else>
            <activity-card
              v-for="item in current"
              :key="item.id"
              :activity="item.activity"
              @click="openActivity(item.activity)"
            ></activity-card>
          </template>
        </template>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { get, post } from '@/utils/request'
import { useUiStore } from '@/stores/ui'

const ui = useUiStore()
const tab = ref('post')
const favorites = ref([])
const loading = ref(true)

const current = computed(() => favorites.value.filter((item) => item.targetType === tab.value))

onShow(() => {
  load()
})

async function load() {
  loading.value = true
  try {
    favorites.value = (await get('/api/my/favorites')) || []
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

function switchTab(value) {
  tab.value = value
}

function openPost(item) {
  uni.navigateTo({ url: '/pages/post/detail?id=' + item.id })
}

function openActivity(item) {
  uni.navigateTo({ url: '/pages/activity/detail?id=' + item.id })
}

async function likePost(item) {
  try {
    const res = await post('/api/posts/' + item.post.id + '/like')
    item.post.liked = res.liked
    item.post.likeCount = res.likeCount
  } catch (e) {
    ui.toast(e.message)
  }
}

async function unfavoritePost(item) {
  try {
    await post('/api/posts/' + item.post.id + '/favorite')
    ui.toast('已取消收藏')
    load()
  } catch (e) {
    ui.toast(e.message)
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.tab-bar { display: flex; flex-direction: row; background-color: #fff; padding: 8rpx; margin: 22rpx 24rpx 0; border-radius: 20rpx; }
.tab-item { flex: 1; height: 66rpx; display: flex; align-items: center; justify-content: center; font-size: 26rpx; color: #5b6577; border-radius: 16rpx; }
.tab-item.active { background-color: #eaf1ff; color: #3b6ef6; font-weight: 600; }
.content { padding: 20rpx 24rpx 0; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
