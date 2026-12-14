<template>
  <view class="page">
    <view class="search-bar">
      <so-icon type="search" size="16" color="#9aa3b2"></so-icon>
      <input
        v-model="keyword"
        class="search-input"
        placeholder="搜索姓名 / 学号 / 工号"
        placeholder-class="ph"
        confirm-type="search"
        @confirm="search"
      />
      <text class="search-btn" @click="search">搜索</text>
    </view>

    <view class="content">
      <view class="count-line">共 {{ total }} 个用户</view>
      <skeleton-list v-if="loading && !list.length" :rows="3"></skeleton-list>
      <template v-else>
        <view v-if="!list.length" class="empty-wrap">
          <empty-state icon="👥" title="没有找到用户"></empty-state>
        </view>
        <view v-for="item in list" :key="item.id" class="user-row">
          <avatar-view :user="item" size="md"></avatar-view>
          <view class="user-info">
            <view class="name-row">
              <text class="name">{{ item.name }}</text>
              <view class="role-tag" :style="{ backgroundColor: roleColor(item.role) + '1a', color: roleColor(item.role) }">
                {{ roleLabel(item.role) }}
              </view>
            </view>
            <text class="meta">{{ item.account }} · {{ item.college }} · {{ item.className }}</text>
          </view>
          <view class="switch-wrap">
            <switch :checked="item.status === 1" color="#3b6ef6" @change="toggleStatus(item, $event)" />
            <text class="switch-label">{{ item.status === 1 ? '正常' : '禁用' }}</text>
          </view>
        </view>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import { get, post } from '@/utils/request'
import { roleLabel } from '@/common/config'
import { useUiStore } from '@/stores/ui'

const ui = useUiStore()
const list = ref([])
const total = ref(0)
const page = ref(0)
const hasMore = ref(true)
const loading = ref(false)
const keyword = ref('')

onLoad(() => {
  fetchList(true)
})

onReachBottom(() => {
  if (hasMore.value) fetchList()
})

async function fetchList(reset = false) {
  if (loading.value) return
  loading.value = true
  try {
    const next = reset ? 1 : page.value + 1
    const res = await get('/api/admin/users', {
      page: next,
      pageSize: 20,
      keyword: keyword.value.trim() || undefined
    })
    const items = res.list || []
    list.value = reset ? items : list.value.concat(items)
    page.value = next
    total.value = res.total || 0
    hasMore.value = list.value.length < total.value
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

function search() {
  list.value = []
  fetchList(true)
}

async function toggleStatus(item, event) {
  const status = event.detail.value ? 1 : 0
  try {
    await post('/api/admin/users/' + item.id + '/status', { status })
    item.status = status
    ui.toast(status === 1 ? '已启用账号' : '已禁用账号')
  } catch (e) {
    ui.toast(e.message)
    item.status = status === 1 ? 0 : 1
  }
}

function roleColor(role) {
  if (role === 'admin') return '#f59e0b'
  if (role === 'teacher') return '#16a34a'
  return '#3b6ef6'
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.search-bar {
  display: flex; flex-direction: row; align-items: center;
  height: 76rpx; margin: 22rpx 24rpx 0; padding: 0 26rpx;
  background-color: #fff; border-radius: 38rpx; box-shadow: 0 6rpx 18rpx rgba(31, 41, 55, 0.05);
}
.search-input { flex: 1; margin-left: 12rpx; font-size: 25rpx; color: #1f2430; }
.ph { color: #b6bfcc; }
.search-btn { font-size: 24rpx; color: #3b6ef6; padding: 8rpx; }
.content { padding: 18rpx 24rpx 0; }
.count-line { font-size: 22rpx; color: #9aa3b2; margin-bottom: 14rpx; }
.user-row { display: flex; flex-direction: row; align-items: center; background-color: #fff; border-radius: 20rpx; padding: 20rpx 22rpx; margin-bottom: 14rpx; box-shadow: 0 6rpx 18rpx rgba(31, 41, 55, 0.04); }
.user-info { flex: 1; min-width: 0; margin-left: 16rpx; }
.name-row { display: flex; flex-direction: row; align-items: center; }
.name { font-size: 27rpx; font-weight: 600; color: #1f2430; }
.role-tag { margin-left: 10rpx; height: 34rpx; padding: 0 12rpx; border-radius: 17rpx; font-size: 19rpx; line-height: 34rpx; }
.meta { display: block; margin-top: 6rpx; font-size: 21rpx; color: #9aa3b2; }
.switch-wrap { display: flex; flex-direction: column; align-items: center; }
.switch-label { margin-top: 2rpx; font-size: 19rpx; color: #9aa3b2; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
