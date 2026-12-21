<template>
  <view class="page">
    <view class="search-bar">
      <so-icon type="search" size="16" color="#9aa3b2"></so-icon>
      <input
        v-model="keyword"
        class="search-input"
        placeholder="搜索动态、话题、同学"
        placeholder-class="ph"
        confirm-type="search"
        @confirm="doSearch"
      />
      <text v-if="keyword" class="clear-btn" @click="clearSearch">清空</text>
      <text class="search-btn" @click="doSearch">搜索</text>
    </view>

    <view class="content">
      <template v-if="!currentTopic && !searching">
        <view class="section-title">全部话题</view>
        <view class="topic-grid">
          <view
            v-for="item in topics"
            :key="item.name"
            class="topic-card"
            :style="{ borderColor: topicColor(item.name) + '33' }"
            @click="openTopic(item.name)"
          >
            <view class="topic-dot" :style="{ backgroundColor: topicColor(item.name) }"></view>
            <text class="topic-name">#{{ item.name }}</text>
            <text class="topic-count">{{ item.postCount }} 条动态</text>
          </view>
        </view>
      </template>

      <template v-else>
        <view class="current-row">
          <text class="section-title">
            {{ currentTopic ? '#' + currentTopic : '搜索「' + keyword + '」' }}
          </text>
          <text class="back-all" @click="backAll">全部话题</text>
        </view>

        <template v-if="searching">
          <view class="result-block">
            <view class="result-head">
              <text class="result-title">相关用户</text>
              <text class="result-count">{{ userTotal }} 位</text>
            </view>
            <skeleton-list v-if="userLoading && !userList.length" :rows="1"></skeleton-list>
            <view v-else-if="userList.length" class="user-list">
              <view v-for="user in userList" :key="user.id" class="user-row" @click="openUser(user)">
                <avatar-view :user="user" size="sm"></avatar-view>
                <view class="user-info">
                  <view class="user-line">
                    <text class="user-name">{{ user.name }}</text>
                    <text class="user-role" :class="'role-' + user.role">{{ roleLabel(user.role) }}</text>
                  </view>
                  <text class="user-meta">{{ userMeta(user) }}</text>
                </view>
                <text class="user-arrow">›</text>
              </view>
              <text v-if="userTotal > userList.length" class="user-more-tip">共 {{ userTotal }} 位，仅显示前 {{ userList.length }} 位，请输入更精确的关键词</text>
            </view>
            <view v-else-if="!userLoading" class="user-empty">没有找到相关用户</view>
          </view>
          <view class="result-head posts-head">
            <text class="result-title">相关动态</text>
            <text class="result-count">{{ total }} 条</text>
          </view>
        </template>

        <skeleton-list v-if="loading && !list.length" :rows="2"></skeleton-list>
        <template v-else>
          <post-card
            v-for="item in list"
            :key="item.id"
            :post="item"
            @click="openPost"
            @user="openUser"
            @like="like"
            @favorite="favorite"
            @comment="openPost"
            @preview="preview"
          ></post-card>
          <view v-if="!list.length" class="empty-wrap">
            <empty-state
              icon="🔍"
              :title="searching && userList.length ? '暂无相关动态' : '没有找到相关动态'"
              desc="换个关键词或话题试试"
            ></empty-state>
          </view>
          <so-load-more
            v-if="list.length"
            :status="loadStatus"
            :texts="loadTexts"
            @click="loadMore"
          ></so-load-more>
        </template>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onReachBottom, onUnload } from '@dcloudio/uni-app'
import { get, post } from '@/utils/request'
import { topicColor } from '@/common/config'
import { imageUrl } from '@/common/format'
import { useFeedStore } from '@/stores/feed'
import { useUiStore } from '@/stores/ui'

const feed = useFeedStore()
const ui = useUiStore()

const topics = computed(() => feed.topics || [])
const currentTopic = ref('')
const keyword = ref('')
const searching = ref(false)
const userList = ref([])
const userTotal = ref(0)
const userLoading = ref(false)
let userSeq = 0
const list = ref([])
const page = ref(0)
const total = ref(0)
const loading = ref(false)
const hasMore = ref(true)

const loadTexts = { loading: '正在加载…', more: '上拉加载更多', noMore: '没有更多动态了' }
const loadStatus = computed(() => {
  if (loading.value) return 'loading'
  if (hasMore.value) return 'more'
  return 'noMore'
})

onLoad((options) => {
  if (options.topic) {
    currentTopic.value = decodeURIComponent(options.topic)
    fetchList(true)
  }
  if (options.keyword) {
    keyword.value = decodeURIComponent(options.keyword)
    doSearch()
  }
  feed.fetchTopics().catch(() => {})
})

onReachBottom(() => {
  loadMore()
})

function onBlockChanged() {
  if (searching.value) {
    fetchList(true)
    fetchUsers()
  } else if (currentTopic.value) {
    fetchList(true)
  }
}
uni.$on('campus:block-changed', onBlockChanged)
onUnload(() => {
  uni.$off('campus:block-changed', onBlockChanged)
})

async function fetchList(reset = false) {
  if (loading.value) return
  if (reset) {
    page.value = 0
    hasMore.value = true
  }
  loading.value = true
  try {
    const next = page.value + 1
    const res = await get('/api/posts', {
      page: next,
      pageSize: 10,
      topic: currentTopic.value || undefined,
      keyword: keyword.value || undefined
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

function loadMore() {
  if (!hasMore.value || loading.value) return
  fetchList()
}

function openTopic(name) {
  currentTopic.value = name
  keyword.value = ''
  searching.value = false
  resetUsers()
  fetchList(true)
}

function backAll() {
  currentTopic.value = ''
  keyword.value = ''
  searching.value = false
  list.value = []
  resetUsers()
}

function doSearch() {
  const text = keyword.value.trim()
  if (!text) return
  currentTopic.value = ''
  searching.value = true
  userList.value = []
  userTotal.value = 0
  fetchUsers()
  fetchList(true)
}

function clearSearch() {
  keyword.value = ''
  if (searching.value) {
    searching.value = false
    list.value = []
    resetUsers()
  }
}

function resetUsers() {
  userSeq++
  userList.value = []
  userTotal.value = 0
  userLoading.value = false
}

async function fetchUsers() {
  const text = keyword.value.trim()
  const seq = ++userSeq
  if (!text) return
  userLoading.value = true
  try {
    const res = await get('/api/users/search', { keyword: text, page: 1, pageSize: 20 })
    if (seq !== userSeq) return
    userList.value = res.list || []
    userTotal.value = res.total || 0
  } catch (e) {
    if (seq === userSeq) ui.toast(e.message)
  } finally {
    if (seq === userSeq) userLoading.value = false
  }
}

function roleLabel(role) {
  if (role === 'teacher') return '教师'
  if (role === 'admin') return '管理员'
  return '学生'
}

function userMeta(user) {
  return [user.account, user.college, user.className].filter(Boolean).join(' · ')
}

function openPost(item) {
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
    ui.toast(res.favorited ? '已收藏' : '已取消收藏')
  } catch (e) {
    ui.toast(e.message)
  }
}

function preview(item, index) {
  const urls = (item.images || []).map(imageUrl)
  uni.previewImage({ urls, current: urls[index] })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.search-bar {
  display: flex; flex-direction: row; align-items: center;
  height: 76rpx; margin: 22rpx 24rpx 0; padding: 0 26rpx;
  background-color: #fff; border-radius: 38rpx;
  box-shadow: 0 6rpx 18rpx rgba(31, 41, 55, 0.05);
}
.search-input { flex: 1; margin-left: 12rpx; font-size: 25rpx; color: #1f2430; }
.ph { color: #b6bfcc; }
.clear-btn { font-size: 23rpx; color: #3b6ef6; padding: 8rpx; }
.search-btn { font-size: 24rpx; color: #3b6ef6; font-weight: 600; padding: 8rpx 0 8rpx 14rpx; }
.content { padding: 22rpx 24rpx 0; }
.section-title { font-size: 30rpx; font-weight: 700; color: #1f2430; margin-bottom: 16rpx; }
.topic-grid { display: flex; flex-wrap: wrap; }
.topic-card {
  width: 48.5%; margin: 0 3% 18rpx 0; padding: 22rpx 20rpx;
  background-color: #fff; border-radius: 20rpx; border: 2rpx solid #eaf1ff;
  box-sizing: border-box;
}
.topic-card:nth-child(2n) { margin-right: 0; }
.topic-dot { width: 16rpx; height: 16rpx; border-radius: 50%; margin-bottom: 10rpx; }
.topic-name { display: block; font-size: 28rpx; font-weight: 600; color: #1f2430; }
.topic-count { display: block; margin-top: 6rpx; font-size: 21rpx; color: #9aa3b2; }
.current-row { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 16rpx; }
.back-all { font-size: 23rpx; color: #3b6ef6; }
.result-block { margin-bottom: 22rpx; }
.result-head { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 12rpx; }
.result-title { font-size: 26rpx; font-weight: 700; color: #1f2430; }
.result-count { font-size: 21rpx; color: #9aa3b2; }
.posts-head { margin-top: 6rpx; }
.user-list { background-color: #fff; border-radius: 24rpx; padding: 0 22rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.user-row { display: flex; flex-direction: row; align-items: center; padding: 20rpx 0; border-bottom: 1rpx solid #f1f4f9; }
.user-row:last-child { border-bottom: none; }
.user-info { flex: 1; min-width: 0; margin-left: 16rpx; }
.user-line { display: flex; flex-direction: row; align-items: center; }
.user-name { font-size: 28rpx; font-weight: 600; color: #1f2430; }
.user-role { margin-left: 10rpx; padding: 2rpx 12rpx; border-radius: 12rpx; font-size: 20rpx; line-height: 1.5; }
.role-student { background-color: #eaf1ff; color: #3b6ef6; }
.role-teacher { background-color: #e9f8ee; color: #16a34a; }
.role-admin { background-color: #fff5e6; color: #b45309; }
.user-meta { display: block; margin-top: 4rpx; font-size: 22rpx; color: #8a94a6; line-height: 1.45; }
.user-arrow { margin-left: 12rpx; font-size: 36rpx; color: #c3cad6; line-height: 1; }
.user-empty { padding: 24rpx 0; text-align: center; font-size: 23rpx; color: #9aa3b2; background-color: #fff; border-radius: 20rpx; }
.user-more-tip { display: block; padding: 16rpx 0 20rpx; font-size: 21rpx; color: #9aa3b2; text-align: center; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
