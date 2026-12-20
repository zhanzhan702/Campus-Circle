<template>
  <view class="page">
    <page-header title="活动" subtitle="发现校园里的精彩活动">
      <view class="icon-btn" @click="goPublishActivity">
        <so-icon type="plus" size="20" color="#ffffff"></so-icon>
      </view>
    </page-header>

    <view class="content">
      <view class="search-bar">
        <so-icon type="search" size="16" color="#9aa3b2"></so-icon>
        <input
          v-model="keyword"
          class="search-input"
          placeholder="搜索活动名称、地点"
          placeholder-class="ph"
          confirm-type="search"
          @confirm="handleSearch"
        />
        <text v-if="keyword" class="clear-btn" @click="clearSearch">清空</text>
      </view>

      <!-- 分类 -->
      <scroll-view scroll-x class="category-scroll" :show-scrollbar="false">
        <view class="category-row">
          <view
            class="category-chip"
            :class="{ active: activity.category === '' }"
            @click="selectCategory('')"
          >全部</view>
          <view
            v-for="item in categories"
            :key="item.id"
            class="category-chip"
            :class="{ active: activity.category === item.name }"
            @click="selectCategory(item.name)"
          >{{ item.name }}</view>
        </view>
      </scroll-view>

      <!-- 状态 -->
      <view class="status-row">
        <view
          v-for="item in statusOptions"
          :key="item.key"
          class="status-chip"
          :class="{ active: activity.status === item.key }"
          @click="selectStatus(item.key)"
        >{{ item.label }}</view>
        <text class="total-text">共 {{ activity.total }} 个活动</text>
      </view>

      <skeleton-list v-if="showSkeleton" :rows="3"></skeleton-list>

      <template v-else>
        <view v-if="activity.list.length" class="activity-grid">
          <activity-card
            v-for="item in activity.list"
            :key="item.id"
            :activity="item"
            @click="openDetail"
          ></activity-card>
        </view>

        <view v-if="!activity.list.length" class="empty-wrap">
          <empty-state icon="📅" title="没有找到活动" desc="换个分类或关键词试试"></empty-state>
        </view>

        <so-load-more
          v-if="activity.list.length"
          :status="loadStatus"
          :texts="loadTexts"
          @click="loadMore"
        ></so-load-more>
      </template>

      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app'
import { useActivityStore } from '@/stores/activity'
import { useAuthStore } from '@/stores/auth'
import { useAuthGuard } from '@/utils/authGuard'

const auth = useAuthStore()
const activity = useActivityStore()
const { check } = useAuthGuard()

const categories = computed(() => activity.categories || [])
const keyword = ref('')
const statusOptions = [
  { key: '', label: '全部' },
  { key: 'signup', label: '报名中' },
  { key: 'ongoing', label: '进行中' },
  { key: 'finished', label: '已结束' }
]

const showSkeleton = computed(() => activity.loading && !activity.list.length)
const loadTexts = { loading: '正在加载…', more: '上拉加载更多', none: '', noMore: '没有更多活动了' }
const loadStatus = computed(() => {
  if (activity.loading) return 'loading'
  if (activity.hasMore) return 'more'
  return 'noMore'
})

onLoad(() => {
  activity.fetchCategories().catch(() => {})
  activity.fetch({ reset: true })
})

onShow(() => {
  if (!check()) return
  // 返回列表时刷新：活动可能已被教师删除，报名人数也可能变化
  if (activity.loaded) activity.refresh()
})

onPullDownRefresh(async () => {
  await activity.refresh()
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  loadMore()
})

function loadMore() {
  if (!activity.hasMore || activity.loading) return
  activity.loadMore()
}

function selectCategory(name) {
  if (activity.category === name) return
  activity.setFilter({ category: name })
}

function selectStatus(key) {
  if (activity.status === key) return
  activity.setFilter({ status: key })
}

function handleSearch() {
  activity.setFilter({ keyword: keyword.value.trim() })
}

function clearSearch() {
  keyword.value = ''
  activity.setFilter({ keyword: '' })
}

function openDetail(item) {
  uni.navigateTo({ url: '/pages/activity/detail?id=' + item.id })
}

function goPublishActivity() {
  if (!auth.isTeacher && !auth.isAdmin) {
    uni.showToast({ title: '仅教师/管理员可发布活动', icon: 'none' })
    return
  }
  uni.navigateTo({ url: '/pages/teacher/activity-edit' })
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
.search-bar {
  display: flex; flex-direction: row; align-items: center;
  height: 76rpx; padding: 0 26rpx; border-radius: 38rpx;
  background-color: #fff; box-shadow: 0 6rpx 18rpx rgba(31, 41, 55, 0.05);
  margin-bottom: 20rpx;
}
.search-input { flex: 1; margin-left: 12rpx; font-size: 25rpx; color: #1f2430; }
.ph { color: #b6bfcc; }
.clear-btn { font-size: 23rpx; color: #3b6ef6; padding: 8rpx; }
.category-scroll { width: 100%; white-space: nowrap; margin-bottom: 16rpx; }
.category-row { display: inline-flex; flex-direction: row; }
.category-chip {
  display: inline-flex; align-items: center; height: 60rpx; padding: 0 26rpx;
  margin-right: 14rpx; border-radius: 30rpx; background-color: #fff;
  color: #5b6577; font-size: 25rpx;
}
.category-chip.active { background-color: #3b6ef6; color: #fff; font-weight: 500; }
.status-row { display: flex; flex-direction: row; align-items: center; margin-bottom: 20rpx; }
.status-chip {
  height: 50rpx; padding: 0 22rpx; margin-right: 12rpx; border-radius: 25rpx;
  background-color: #fff; color: #8a94a6; font-size: 22rpx; line-height: 50rpx;
}
.status-chip.active { background-color: #eaf1ff; color: #3b6ef6; font-weight: 600; }
.total-text { margin-left: auto; font-size: 22rpx; color: #9aa3b2; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
