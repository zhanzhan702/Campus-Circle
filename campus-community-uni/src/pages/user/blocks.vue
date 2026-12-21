<template>
  <view class="page">
    <view class="content">
      <view class="info-card">
        <view class="info-icon"><so-icon type="locked" size="22" color="#3b6ef6"></so-icon></view>
        <view class="info-text">
          <text class="info-title">我的黑名单</text>
          <text class="info-desc">被拉黑的用户无法向你发起或发送私信，你也不会看到对方发布的动态。</text>
        </view>
      </view>

      <skeleton-list v-if="loading && !list.length" :rows="2"></skeleton-list>
      <view v-else-if="!list.length" class="empty-wrap">
        <empty-state icon="🛡️" title="黑名单为空" desc="在用户主页点击「加入黑名单」即可拉黑对方"></empty-state>
      </view>
      <view v-else class="list-card">
        <view v-for="item in list" :key="item.id" class="block-row">
          <avatar-view :user="item" size="sm"></avatar-view>
          <view class="block-info" @click="openUser(item)">
            <text class="block-name">{{ item.name }}</text>
            <text class="block-meta">{{ itemMeta(item) }}</text>
          </view>
          <view class="btn btn-plain btn-sm unblock-btn" @click.stop="unblock(item)">移出黑名单</view>
        </view>
      </view>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { get, del } from '@/utils/request'
import { useAuthGuard } from '@/utils/authGuard'
import { useUiStore } from '@/stores/ui'

const ui = useUiStore()
const { check } = useAuthGuard()
const list = ref([])
const loading = ref(true)

onShow(() => {
  if (!check()) return
  load()
})

async function load() {
  loading.value = true
  try {
    list.value = (await get('/api/blocks')) || []
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

function itemMeta(item) {
  return [item.account, item.college, item.className].filter(Boolean).join(' · ')
}

function openUser(item) {
  uni.navigateTo({ url: '/pages/user/home?id=' + item.id })
}

async function unblock(item) {
  const ok = await ui.confirm('确定将「' + item.name + '」移出黑名单吗？')
  if (!ok) return
  try {
    await del('/api/blocks/' + item.id)
    ui.toast('已移出黑名单')
    await load()
    uni.$emit('campus:block-changed')
  } catch (e) {
    ui.toast(e.message)
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.info-card { display: flex; flex-direction: row; align-items: flex-start; background-color: #fff; border-radius: 24rpx; padding: 24rpx; margin-bottom: 20rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.info-icon { flex-shrink: 0; width: 64rpx; height: 64rpx; border-radius: 18rpx; background-color: #eaf1ff; display: flex; align-items: center; justify-content: center; }
.info-text { flex: 1; margin-left: 16rpx; }
.info-title { display: block; font-size: 28rpx; font-weight: 700; color: #1f2430; }
.info-desc { display: block; margin-top: 6rpx; font-size: 22rpx; color: #8a94a6; line-height: 1.6; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
.list-card { background-color: #fff; border-radius: 24rpx; padding: 0 22rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.block-row { display: flex; flex-direction: row; align-items: center; padding: 22rpx 0; border-bottom: 1rpx solid #f1f4f9; }
.block-row:last-child { border-bottom: none; }
.block-info { flex: 1; min-width: 0; margin-left: 16rpx; }
.block-name { display: block; font-size: 27rpx; font-weight: 600; color: #1f2430; }
.block-meta { display: block; margin-top: 4rpx; font-size: 21rpx; color: #8a94a6; line-height: 1.45; }
.unblock-btn { margin-left: 12rpx; flex-shrink: 0; font-size: 22rpx; padding: 0 22rpx; }
</style>
