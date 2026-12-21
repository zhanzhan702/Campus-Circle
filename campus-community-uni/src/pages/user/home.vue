<template>
  <view class="page">
    <view class="profile-head">
      <view class="head-bg"></view>
      <view class="head-content">
        <avatar-view :user="profile" size="lg"></avatar-view>
        <view class="head-info">
          <view class="name-row">
            <text class="name">{{ profile.name || '同学' }}</text>
            <view class="role-tag">{{ roleLabel(profile.role) }}</view>
          </view>
          <text class="meta">{{ profile.college }} · {{ profile.className }}</text>
          <text class="bio">{{ profile.bio || '这个人很懒，还没有填写个性签名' }}</text>
        </view>
      </view>
      <view class="head-actions">
        <template v-if="!isSelf">
          <view v-if="profile.blocked" class="btn btn-sm action-btn" @click="toggleBlock">{{ blocking ? '处理中…' : '移出黑名单' }}</view>
          <template v-else>
            <view v-if="profile.blockedBy" class="btn btn-plain btn-sm action-btn blocked-action" @click="blockedTip">无法私信</view>
            <view v-else class="btn btn-primary btn-sm action-btn" @click="startChat">私信 TA</view>
            <view class="btn btn-sm block-action-btn" @click="toggleBlock">{{ blocking ? '处理中…' : '加入黑名单' }}</view>
          </template>
        </template>
        <view v-else class="btn btn-primary btn-sm action-btn" @click="goEdit">编辑资料</view>
      </view>
      <text v-if="!isSelf && profile.blocked" class="block-state-tip">已拉黑：对方无法私信你，你也不会看到 TA 的动态</text>
      <text v-else-if="!isSelf && profile.blockedBy" class="block-state-tip">对方已将你加入黑名单，暂无法向其发起私信</text>
      <view class="points-line">
        <text class="points-value">{{ profile.points || 0 }}</text>
        <text class="points-label">活动积分 · {{ total }} 条动态</text>
      </view>
    </view>

    <view class="content">
      <view class="section-title">TA 的动态</view>
      <skeleton-list v-if="loading && !list.length" :rows="2"></skeleton-list>
      <template v-else>
        <view v-if="!list.length" class="empty-wrap">
          <empty-state icon="📝" title="还没有发布动态" desc="TA 还没有发布过动态"></empty-state>
        </view>
        <post-card
          v-for="item in list"
          :key="item.id"
          :post="item"
          @click="openPost"
          @like="like"
          @favorite="favorite"
          @user="() => {}"
        ></post-card>
        <so-load-more
          v-if="list.length"
          :status="hasMore ? 'more' : 'noMore'"
          :texts="{ loading: '加载中…', more: '上拉加载更多', noMore: '没有更多动态了' }"
          @click="loadMore"
        ></so-load-more>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onReachBottom } from '@dcloudio/uni-app'
import { get, post, del } from '@/utils/request'
import { roleLabel } from '@/common/config'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'
import { useUiStore } from '@/stores/ui'

const auth = useAuthStore()
const message = useMessageStore()
const ui = useUiStore()

const userId = ref(0)
const profile = ref({})
const list = ref([])
const page = ref(0)
const total = ref(0)
const hasMore = ref(true)
const loading = ref(false)
const blocking = ref(false)

const isSelf = computed(() => userId.value === auth.userId)

onLoad((options) => {
  userId.value = Number(options.id || auth.userId)
  loadProfile()
  fetchPosts(true)
})

onReachBottom(() => {
  if (hasMore.value) fetchPosts()
})

async function loadProfile() {
  try {
    profile.value = await get('/api/users/' + userId.value)
  } catch (e) {
    // 兜底：用当前登录用户信息
    if (userId.value === auth.userId) profile.value = auth.user
    ui.toast(e.message)
  }
}

async function fetchPosts(reset = false) {
  if (loading.value) return
  loading.value = true
  try {
    const next = reset ? 1 : page.value + 1
    const res = await get('/api/posts', { userId: userId.value, page: next, pageSize: 10 })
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
  if (hasMore.value) fetchPosts()
}

function openPost(item) {
  uni.navigateTo({ url: '/pages/post/detail?id=' + item.id })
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

async function startChat() {
  try {
    const conv = await message.openConversationWith(userId.value)
    uni.navigateTo({
      url: '/pages/message/chat?id=' + conv.id + '&name=' + encodeURIComponent(profile.value.name || '同学')
    })
  } catch (e) {
    ui.toast(e.message)
  }
}

function blockedTip() {
  ui.toast('对方已将你加入黑名单，暂无法私信')
}

async function toggleBlock() {
  if (blocking.value || isSelf.value) return
  const blocked = !!profile.value.blocked
  const name = profile.value.name || '对方'
  const ok = await ui.confirm(blocked
    ? '确定将「' + name + '」移出黑名单吗？'
    : '确定将「' + name + '」加入黑名单吗？加入后对方无法向你发起或发送私信，你也不会看到对方发布的动态。')
  if (!ok) return
  blocking.value = true
  try {
    if (blocked) await del('/api/blocks/' + userId.value)
    else await post('/api/blocks/' + userId.value)
    ui.toast(blocked ? '已移出黑名单' : '已加入黑名单')
    await loadProfile()
    page.value = 0
    hasMore.value = true
    list.value = []
    await fetchPosts(true)
    uni.$emit('campus:block-changed')
  } catch (e) {
    ui.toast(e.message)
  } finally {
    blocking.value = false
  }
}

function goEdit() {
  uni.navigateTo({ url: '/pages/user/edit' })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.profile-head { position: relative; padding: 40rpx 32rpx 30rpx; background: linear-gradient(135deg, #3b6ef6, #6f97ff); }
.head-bg { position: absolute; right: -80rpx; top: -100rpx; width: 320rpx; height: 320rpx; border-radius: 50%; background-color: rgba(255, 255, 255, 0.12); }
.head-content { position: relative; display: flex; flex-direction: row; align-items: center; }
.head-info { flex: 1; min-width: 0; margin-left: 22rpx; }
.name-row { display: flex; flex-direction: row; align-items: center; }
.name { font-size: 40rpx; font-weight: 700; color: #fff; }
.role-tag { margin-left: 14rpx; height: 38rpx; padding: 0 14rpx; border-radius: 19rpx; background-color: rgba(255, 255, 255, 0.24); color: #fff; font-size: 21rpx; line-height: 38rpx; }
.meta { display: block; margin-top: 8rpx; font-size: 23rpx; color: rgba(255, 255, 255, 0.82); }
.bio { display: block; margin-top: 6rpx; font-size: 22rpx; color: rgba(255, 255, 255, 0.7); }
.head-actions { position: relative; display: flex; flex-direction: row; flex-wrap: wrap; align-items: center; margin-top: 22rpx; }
.action-btn { width: 200rpx; background: #fff; color: #3b6ef6; box-shadow: none; }
.block-action-btn { width: 200rpx; margin-left: 16rpx; background-color: rgba(255, 255, 255, 0.22); color: #fff; }
.blocked-action { opacity: 0.55; }
.block-state-tip { display: block; position: relative; margin-top: 14rpx; font-size: 22rpx; color: #ffe4c4; line-height: 1.5; }
.points-line { position: relative; display: flex; flex-direction: row; align-items: baseline; margin-top: 20rpx; }
.points-value { font-size: 44rpx; font-weight: 700; color: #ffe08a; }
.points-label { margin-left: 12rpx; font-size: 22rpx; color: rgba(255, 255, 255, 0.8); }
.content { padding: 22rpx 24rpx 0; }
.section-title { font-size: 30rpx; font-weight: 700; color: #1f2430; margin-bottom: 16rpx; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
