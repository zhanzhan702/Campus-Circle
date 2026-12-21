<template>
  <view class="page">
    <page-header :title="'校园圈'" :subtitle="greeting">
      <view class="header-actions">
        <view class="icon-btn" @click="goNotice">
          <so-icon type="notification" size="20" color="#ffffff"></so-icon>
          <view v-if="unread > 0" class="icon-badge">{{ unread > 99 ? '99+' : unread }}</view>
        </view>
        <view class="icon-btn" @click="goUserHome">
          <so-icon type="person" size="20" color="#ffffff"></so-icon>
        </view>
      </view>
    </page-header>

    <view class="content">
      <!-- 搜索 -->
      <view class="search-bar" @click="goTopic">
        <so-icon type="search" size="16" color="#9aa3b2"></so-icon>
        <text class="search-placeholder">搜索动态、话题、同学</text>
        <view class="search-btn">搜索</view>
      </view>

      <!-- 轮播公告 -->
      <swiper
        v-if="banners.length"
        class="banner-swiper"
        circular
        autoplay
        :interval="4000"
        indicator-dots
        indicator-color="rgba(255,255,255,0.45)"
        indicator-active-color="#ffffff"
      >
        <swiper-item v-for="item in banners" :key="item.id" @click="openBanner(item)">
          <image class="banner-image" :src="imageUrl(item.image)" mode="aspectFill"></image>
        </swiper-item>
      </swiper>

      <!-- 话题 -->
      <view class="topic-wrap">
        <view class="topic-head">
          <text class="section-title">热门话题</text>
          <text class="topic-more" @click="goTopic">全部话题 ›</text>
        </view>
        <scroll-view scroll-x class="topic-scroll" :show-scrollbar="false">
          <view class="topic-row">
            <view
              v-for="topic in topics"
              :key="topic.name"
              class="topic-chip"
              :style="{ color: topicColor(topic.name), backgroundColor: topicColor(topic.name) + '14' }"
              @click="openTopic(topic.name)"
            >
              #{{ topic.name }}
              <text class="topic-count">{{ topic.postCount }}</text>
            </view>
          </view>
        </scroll-view>
      </view>

      <view class="home-layout">
      <view class="home-side">
      <!-- 活动推荐 -->
      <view v-if="activities.length" class="recommend-wrap">
        <view class="section-row">
          <text class="section-title">近期活动</text>
          <text class="section-more" @click="goActivity">全部活动 ›</text>
        </view>
        <view class="activity-mini" v-for="act in activities" :key="act.id" @click="openActivity(act.id)">
          <image class="mini-cover" :src="imageUrl(act.cover)" mode="aspectFill"></image>
          <view class="mini-info">
            <text class="mini-title">{{ act.title }}</text>
            <text class="mini-meta">{{ formatActivityTime(act.startTime) }} · {{ act.location }}</text>
            <view class="mini-tags">
              <view v-for="cat in actCategories(act)" :key="cat.id || cat.name" class="mini-tag">{{ cat.name }}</view>
              <text class="mini-count">{{ act.signupCount }} 人已报名</text>
            </view>
          </view>
          <so-icon type="right" size="14" color="#c3cad6"></so-icon>
        </view>
      </view>

      </view>

      <view class="home-main">
      <!-- 动态列表 -->
      <view class="feed-head">
        <text class="section-title">校园动态</text>
        <view class="sort-row">
          <view class="sort-chip" :class="{ active: sort === 'latest' }" @click="switchSort('latest')">最新</view>
          <view class="sort-chip" :class="{ active: sort === 'hot' }" @click="switchSort('hot')">最热</view>
        </view>
      </view>

      <skeleton-list v-if="showSkeleton" :rows="3"></skeleton-list>

      <template v-else>
        <post-card
          v-for="post in feed.list"
          :key="post.id"
          :post="post"
          @click="openPost(post)"
          @user="openUser"
          @like="handleLike"
          @favorite="handleFavorite"
          @comment="openPost(post, true)"
          @preview="previewPost(post, $event)"
        ></post-card>

        <view v-if="!feed.list.length" class="empty-wrap">
          <empty-state
            icon="📝"
            title="还没有动态"
            desc="来发布第一条校园动态吧"
            action-text="去发布"
            @action="goPublish"
          ></empty-state>
        </view>

        <so-load-more
          v-if="feed.list.length"
          :status="loadStatus"
          :texts="loadTexts"
          @click="loadMore"
        ></so-load-more>
      </template>

      </view>
      </view>

      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom, onShow, onShareAppMessage } from '@dcloudio/uni-app'
import { get } from '@/utils/request'
import { useAuthStore } from '@/stores/auth'
import { useFeedStore } from '@/stores/feed'
import { useMessageStore } from '@/stores/message'
import { useUiStore } from '@/stores/ui'
import { imageUrl, formatActivityTime } from '@/common/format'
import { topicColor } from '@/common/config'
import { useAuthGuard } from '@/utils/authGuard'

const auth = useAuthStore()
const feed = useFeedStore()
const message = useMessageStore()
const ui = useUiStore()
const { check } = useAuthGuard()

const banners = ref([])
const notices = ref([])
const activities = ref([])
const topics = computed(() => feed.topics || [])
const unread = computed(() => message.unreadNotifications + message.unreadMessages)
const sort = computed(() => feed.sort)
const showSkeleton = computed(() => feed.loading && !feed.list.length)

const loadTexts = { loading: '正在加载…', more: '上拉加载更多', noMore: '没有更多动态了' }
const loadStatus = computed(() => {
  if (feed.loading) return 'loading'
  if (feed.hasMore) return 'more'
  return 'noMore'
})

const greeting = computed(() => {
  const hour = new Date().getHours()
  let word = '你好'
  if (hour < 6) word = '夜深了'
  else if (hour < 12) word = '早上好'
  else if (hour < 18) word = '下午好'
  else word = '晚上好'
  return word + '，' + auth.name + '，今天也要元气满满'
})

let needRefresh = false

onLoad(() => {
  loadHome()
  feed.fetch({ reset: true })
  feed.fetchTopics().catch(() => {})
  message.refreshUnread().catch(() => {})
})

onShow(() => {
  if (!check()) return
  message.refreshUnread().catch(() => {})
  if (needRefresh) {
    needRefresh = false
    feed.fetch({ reset: true })
  }
})

onPullDownRefresh(async () => {
  await Promise.all([loadHome(), feed.refresh()])
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  loadMore()
})

async function loadHome() {
  try {
    const data = await get('/api/home')
    banners.value = data.banners || []
    notices.value = data.notices || []
    activities.value = data.activities || []
    if (data.stats) {
      ui.setUnread(data.stats.messages || 0, data.stats.notifications || 0)
    }
  } catch (e) {
    /* 首页聚合失败不阻断信息流 */
  }
}

function loadMore() {
  if (!feed.hasMore || feed.loading) return
  feed.loadMore()
}

function switchSort(value) {
  if (feed.sort === value) return
  feed.sort = value
  feed.list = []
  feed.fetch({ reset: true })
}

function openPost(post, focusComment = false) {
  uni.navigateTo({
    url: '/pages/post/detail?id=' + post.id + (focusComment ? '&focus=1' : '')
  })
}

function openUser(user) {
  uni.navigateTo({ url: '/pages/user/home?id=' + user.id })
}

function actCategories(act) {
  const list = Array.isArray(act.categories) && act.categories.length ? act.categories : (act.category ? [{ name: act.category }] : [])
  return list.slice(0, 2)
}

function openTopic(name) {
  uni.navigateTo({ url: '/pages/topic/topic?topic=' + encodeURIComponent(name) })
}

function goTopic() {
  uni.navigateTo({ url: '/pages/topic/topic' })
}

function goPublish() {
  uni.switchTab({ url: '/pages/publish/publish' })
}

function goNotice() {
  uni.navigateTo({ url: '/pages/notice/list' })
}

function goUserHome() {
  uni.navigateTo({ url: '/pages/user/home?id=' + auth.userId })
}

function goActivity() {
  uni.switchTab({ url: '/pages/activity/list' })
}

function openActivity(id) {
  uni.navigateTo({ url: '/pages/activity/detail?id=' + id })
}

function openBanner(item) {
  if (item.activityId) {
    uni.navigateTo({ url: '/pages/activity/detail?id=' + item.activityId })
    return
  }
  uni.navigateTo({ url: '/pages/notice/list' })
}

async function handleLike(post) {
  try {
    await feed.toggleLike(post.id)
  } catch (e) {
    ui.toast(e.message)
  }
}

async function handleFavorite(post) {
  try {
    const res = await feed.toggleFavorite(post.id)
    ui.toast(res.favorited ? '已收藏' : '已取消收藏')
  } catch (e) {
    ui.toast(e.message)
  }
}

function previewPost(post, index) {
  const urls = (post.images || []).map(imageUrl)
  uni.previewImage({ urls, current: urls[index] })
}

// 发布成功后回到首页时自动刷新
uni.$on('campus:post-created', () => {
  needRefresh = true
})

// 拉黑/移除黑名单后回到首页时自动刷新动态流与热门动态
uni.$on('campus:block-changed', () => {
  needRefresh = true
})

onShareAppMessage(() => ({
  title: '校园圈 - 校园信息与活动交互平台',
  path: '/pages/index/index'
}))
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.header-actions { display: flex; flex-direction: row; align-items: center; }
.icon-btn {
  position: relative; width: 64rpx; height: 64rpx; border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.2);
  display: flex; align-items: center; justify-content: center; margin-left: 16rpx;
}
.icon-badge {
  position: absolute; top: -6rpx; right: -8rpx; min-width: 30rpx; height: 30rpx;
  padding: 0 6rpx; border-radius: 15rpx; background-color: #ef4444;
  color: #fff; font-size: 18rpx; line-height: 30rpx; text-align: center;
}
.search-bar {
  display: flex; flex-direction: row; align-items: center;
  height: 76rpx; padding: 0 12rpx 0 26rpx; border-radius: 38rpx;
  background-color: #fff; box-shadow: 0 6rpx 18rpx rgba(31, 41, 55, 0.05);
  margin-bottom: 22rpx;
}
.search-placeholder { flex: 1; margin-left: 12rpx; font-size: 25rpx; color: #b6bfcc; }
.search-btn {
  height: 56rpx; padding: 0 28rpx; border-radius: 28rpx;
  background-color: #3b6ef6; color: #fff; font-size: 24rpx; line-height: 56rpx;
}
.banner-swiper { height: 280rpx; border-radius: 24rpx; overflow: hidden; margin-bottom: 24rpx; }
.banner-image { width: 100%; height: 280rpx; }
.topic-wrap { margin-bottom: 22rpx; }
.topic-head { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 14rpx; }
.section-title { font-size: 30rpx; font-weight: 700; color: #1f2430; }
.topic-more, .section-more { font-size: 23rpx; color: #3b6ef6; }
.topic-scroll { width: 100%; white-space: nowrap; }
.topic-row { display: inline-flex; flex-direction: row; align-items: center; }
.topic-chip {
  display: inline-flex; flex-direction: row; align-items: center;
  height: 60rpx; padding: 0 24rpx; margin-right: 14rpx; border-radius: 30rpx;
  font-size: 25rpx; font-weight: 500; white-space: nowrap; flex-shrink: 0;
}
.topic-count { margin-left: 8rpx; font-size: 20rpx; opacity: 0.75; }
.recommend-wrap { margin-bottom: 22rpx; }
.section-row { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 14rpx; }
.activity-mini {
  display: flex; flex-direction: row; align-items: center;
  background-color: #fff; border-radius: 22rpx; padding: 18rpx;
  margin-bottom: 14rpx; box-shadow: 0 6rpx 18rpx rgba(31, 41, 55, 0.04);
}
.mini-cover { width: 168rpx; height: 120rpx; border-radius: 14rpx; background-color: #eef1f7; }
.mini-info { flex: 1; min-width: 0; margin: 0 16rpx; }
.mini-title { display: block; font-size: 28rpx; font-weight: 600; color: #1f2430; }
.mini-meta { display: block; margin-top: 6rpx; font-size: 22rpx; color: #8a94a6; }
.mini-tags { display: flex; flex-direction: row; align-items: center; margin-top: 10rpx; }
.mini-tag {
  height: 34rpx; padding: 0 12rpx; border-radius: 17rpx;
  background-color: #eaf1ff; color: #3b6ef6; font-size: 20rpx; line-height: 34rpx;
  white-space: nowrap; flex-shrink: 0;
}
.mini-count { margin-left: 12rpx; font-size: 21rpx; color: #9aa3b2; white-space: nowrap; }
.feed-head { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin: 6rpx 0 18rpx; }
.sort-row { display: flex; flex-direction: row; }
.sort-chip {
  height: 52rpx; padding: 0 24rpx; margin-left: 12rpx; border-radius: 26rpx;
  background-color: #fff; color: #8a94a6; font-size: 23rpx; line-height: 52rpx;
}
.sort-chip.active { background-color: #eaf1ff; color: #3b6ef6; font-weight: 600; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; margin-bottom: 20rpx; }

/* ============ 桌面端（≥960px）：主信息流 + 侧栏两栏布局 ============ */
@media screen and (min-width: 960px) {
  .home-layout { display: grid; grid-template-columns: minmax(0, 1fr) 360px; column-gap: 24px; align-items: start; }
  .home-main { grid-column: 1; grid-row: 1; min-width: 0; }
  .home-side { grid-column: 2; grid-row: 1; min-width: 0; }
  .banner-swiper { width: 820px; max-width: 100%; height: 361px; margin-left: auto; margin-right: auto; margin-bottom: 20px; border-radius: 22px; }
  .banner-image { width: 100%; height: 361px; }
  .recommend-wrap { margin-bottom: 0; }
  .feed-head { margin-top: 0; }
  .activity-mini { padding: 14px; }
  .mini-cover { width: 96px; height: 54px; }
  .topic-wrap { margin-bottom: 18px; }
}
</style>
