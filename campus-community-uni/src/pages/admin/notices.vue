<template>
  <view class="page">
    <view class="tabs">
      <view class="tab-item" :class="{ active: tab === 'announcement' }" @click="tab = 'announcement'">公告管理</view>
      <view class="tab-item" :class="{ active: tab === 'notify' }" @click="tab = 'notify'">系统通知</view>
    </view>

    <view class="content">
      <!-- 公告管理 -->
      <template v-if="tab === 'announcement'">
        <view class="card">
          <view class="section-title">发布公告 / 轮播</view>
          <view class="field">
            <input v-model="form.title" class="field-input" placeholder="公告标题" placeholder-class="ph" />
          </view>
          <view class="field">
            <input v-model="form.content" class="field-input" placeholder="公告内容" placeholder-class="ph" />
          </view>
          <view class="field">
            <view class="chips">
              <view class="chip" :class="{ active: form.type === 'notice' }" @click="form.type = 'notice'">公告</view>
              <view class="chip" :class="{ active: form.type === 'banner' }" @click="form.type = 'banner'">首页轮播</view>
            </view>
          </view>
          <view class="field">
            <view class="cover-row">
              <image v-if="form.image" class="cover-preview" :src="imageUrl(form.image)" mode="aspectFill"></image>
              <view class="upload-btn" @click="chooseImage">
                <so-icon type="image" size="20" color="#9aa3b2"></so-icon>
                <text class="upload-text">{{ form.image ? '重新上传' : '上传图片' }}</text>
              </view>
            </view>
          </view>
          <view class="btn btn-primary btn-block" :class="{ 'btn-disabled': saving }" @click="createAnnouncement">
            {{ saving ? '发布中…' : '发布' }}
          </view>
        </view>

        <view class="section-title list-title">已有公告</view>
        <view v-if="!announcements.length" class="empty-wrap">
          <empty-state icon="📢" title="暂无公告"></empty-state>
        </view>
        <view v-for="item in announcements" :key="item.id" class="notice-card">
          <image v-if="item.image" class="notice-image" :src="imageUrl(item.image)" mode="aspectFill"></image>
          <view class="notice-body">
            <text class="notice-title">{{ item.title }}</text>
            <text class="notice-content">{{ item.content }}</text>
            <text class="notice-meta">{{ item.type === 'banner' ? '首页轮播' : '公告' }} · {{ relativeTime(item.createTime) }}</text>
          </view>
          <view class="delete-btn" @click="removeAnnouncement(item)">
            <so-icon type="trash" size="18" color="#ef4444"></so-icon>
          </view>
        </view>
      </template>

      <!-- 系统通知 -->
      <template v-else>
        <view class="card">
          <view class="section-title">发送系统通知</view>
          <view class="field">
            <input v-model="notify.title" class="field-input" placeholder="通知标题" placeholder-class="ph" />
          </view>
          <view class="field">
            <textarea v-model="notify.content" class="textarea" placeholder="通知内容" placeholder-class="ph"></textarea>
          </view>
          <view class="field">
            <text class="label">发送对象</text>
            <view class="chips">
              <view class="chip" :class="{ active: notify.target === 'all' }" @click="notify.target = 'all'">全站</view>
              <view class="chip" :class="{ active: notify.target === 'role' }" @click="notify.target = 'role'">按角色</view>
              <view class="chip" :class="{ active: notify.target === 'user' }" @click="notify.target = 'user'">指定用户</view>
            </view>
          </view>
          <view v-if="notify.target === 'role'" class="field">
            <view class="chips">
              <view class="chip" :class="{ active: notify.role === 'student' }" @click="notify.role = 'student'">学生</view>
              <view class="chip" :class="{ active: notify.role === 'teacher' }" @click="notify.role = 'teacher'">教师</view>
            </view>
          </view>
          <view v-if="notify.target === 'user'" class="field">
            <input v-model="notify.userId" class="field-input" type="number" placeholder="用户ID" placeholder-class="ph" />
          </view>
          <view class="btn btn-primary btn-block" @click="sendNotify">发送通知</view>
        </view>
      </template>
      <view class="page-bottom-space"></view>
    </view>
  </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { del, get, post, uploadImage } from '@/utils/request'
import { imageUrl, relativeTime } from '@/common/format'
import { useUiStore } from '@/stores/ui'

const ui = useUiStore()
const tab = ref('announcement')
const announcements = ref([])
const saving = ref(false)

const form = reactive({ title: '', content: '', type: 'notice', image: '' })
const notify = reactive({ title: '', content: '', target: 'all', role: 'student', userId: '' })

onShow(() => {
  loadAnnouncements()
})

async function loadAnnouncements() {
  try {
    const res = await get('/api/announcements', { page: 1, pageSize: 20 })
    announcements.value = res.list || res || []
  } catch (e) {
    ui.toast(e.message)
  }
}

function chooseImage() {
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    success: async (res) => {
      try {
        const data = await uploadImage(res.tempFilePaths[0])
        form.image = data.url
      } catch (e) {
        ui.toast(e.message)
      }
    }
  })
}

async function createAnnouncement() {
  if (saving.value) return
  if (!form.title.trim()) {
    ui.toast('请填写标题')
    return
  }
  saving.value = true
  try {
    await post('/api/announcements', { ...form })
    ui.toast('发布成功')
    form.title = ''
    form.content = ''
    form.image = ''
    loadAnnouncements()
  } catch (e) {
    ui.toast(e.message)
  } finally {
    saving.value = false
  }
}

async function removeAnnouncement(item) {
  const ok = await new Promise((resolve) => {
    uni.showModal({
      title: '删除公告',
      content: '确定删除「' + item.title + '」？',
      success: (res) => resolve(!!res.confirm)
    })
  })
  if (!ok) return
  try {
    await del('/api/announcements/' + item.id)
    ui.toast('已删除')
    loadAnnouncements()
  } catch (e) {
    ui.toast(e.message)
  }
}

async function sendNotify() {
  if (!notify.title.trim() || !notify.content.trim()) {
    ui.toast('请填写通知标题和内容')
    return
  }
  try {
    await post('/api/admin/notifications', {
      title: notify.title.trim(),
      content: notify.content.trim(),
      target: notify.target,
      role: notify.target === 'role' ? notify.role : undefined,
      userId: notify.target === 'user' ? Number(notify.userId) : undefined
    })
    ui.toast('通知已发送')
    notify.title = ''
    notify.content = ''
  } catch (e) {
    ui.toast(e.message)
  }
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.tabs { display: flex; flex-direction: row; background-color: #fff; padding: 8rpx; margin: 22rpx 24rpx 0; border-radius: 20rpx; }
.tab-item { flex: 1; height: 66rpx; display: flex; align-items: center; justify-content: center; font-size: 25rpx; color: #5b6577; border-radius: 16rpx; }
.tab-item.active { background-color: #eaf1ff; color: #3b6ef6; font-weight: 600; }
.content { padding: 20rpx 24rpx 0; }
.card { background-color: #fff; border-radius: 24rpx; padding: 26rpx; margin-bottom: 20rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.section-title { font-size: 29rpx; font-weight: 700; color: #1f2430; margin-bottom: 16rpx; }
.list-title { margin: 6rpx 0 14rpx; }
.field { margin-bottom: 18rpx; }
.label { display: block; font-size: 23rpx; color: #5b6577; margin-bottom: 10rpx; }
.field-input { height: 82rpx; background-color: #f6f8fc; border-radius: 16rpx; padding: 0 24rpx; font-size: 26rpx; color: #1f2430; }
.ph { color: #b6bfcc; }
.textarea { width: 100%; height: 170rpx; background-color: #f6f8fc; border-radius: 16rpx; padding: 18rpx; font-size: 26rpx; color: #1f2430; box-sizing: border-box; }
.chips { display: flex; flex-direction: row; flex-wrap: wrap; }
.chip { height: 54rpx; padding: 0 24rpx; margin: 0 12rpx 10rpx 0; border-radius: 27rpx; background-color: #f3f5f9; color: #5b6577; font-size: 23rpx; line-height: 54rpx; }
.chip.active { background-color: #3b6ef6; color: #fff; }
.cover-row { display: flex; flex-direction: row; align-items: center; }
.cover-preview { width: 200rpx; height: 120rpx; border-radius: 14rpx; margin-right: 16rpx; background-color: #eef1f7; }
.upload-btn { width: 190rpx; height: 120rpx; border-radius: 14rpx; border: 2rpx dashed #d5dbe6; display: flex; flex-direction: column; align-items: center; justify-content: center; }
.upload-text { margin-top: 6rpx; font-size: 21rpx; color: #9aa3b2; }
.notice-card { display: flex; flex-direction: row; align-items: center; background-color: #fff; border-radius: 20rpx; padding: 18rpx; margin-bottom: 16rpx; }
.notice-image { width: 130rpx; height: 90rpx; border-radius: 12rpx; background-color: #eef1f7; }
.notice-body { flex: 1; min-width: 0; margin-left: 16rpx; }
.notice-title { display: block; font-size: 26rpx; font-weight: 600; color: #1f2430; }
.notice-content { display: block; margin-top: 4rpx; font-size: 22rpx; color: #8a94a6; }
.notice-meta { display: block; margin-top: 6rpx; font-size: 20rpx; color: #b6bfcc; }
.delete-btn { padding: 12rpx; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; }
</style>
