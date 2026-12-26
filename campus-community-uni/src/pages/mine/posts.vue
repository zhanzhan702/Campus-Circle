<template>
  <view class="page">
    <view class="content">
      <skeleton-list v-if="loading" :rows="3"></skeleton-list>
      <template v-else>
        <view v-if="!list.length" class="empty-wrap">
          <empty-state icon="📝" title="还没有发布动态" desc="去发布你的第一条校园动态吧" action-text="去发布" @action="goPublish"></empty-state>
        </view>
        <post-card
          v-for="item in list"
          :key="item.id"
          :post="item"
          @click="openDetail"
          @like="like"
          @favorite="favorite"
          @user="openUser"
        ></post-card>
      </template>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { get, post } from '@/utils/request'
import { useUiStore } from '@/stores/ui'

const ui = useUiStore()
const list = ref([])
const loading = ref(true)

onShow(() => {
  load()
})

async function load() {
  loading.value = true
  try {
    const res = await get('/api/my/posts', { page: 1, pageSize: 100 })
    // 接口返回分页对象 {list,total,page,pageSize}，模板需要的是动态数组
    list.value = Array.isArray(res) ? res : (res.list || [])
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

function openDetail(item) {
  uni.navigateTo({ url: '/pages/post/detail?id=' + item.id })
}

function openUser(user) {
  uni.navigateTo({ url: '/pages/user/home?id=' + user.id })
}

async function like(item) {
  try {
    const res = await post('/api/posts/' + item.id + '/like')
    item.liked = res.liked
    item.likeCount = res.likeCount
  } catch (e) {
    ui.toast(e.message)
  }
}

async function favorite(item) {
  try {
    const res = await post('/api/posts/' + item.id + '/favorite')
    item.favorited = res.favorited
  } catch (e) {
    ui.toast(e.message)
  }
}

function goPublish() {
  uni.switchTab({ url: '/pages/publish/publish' })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
