<template>
  <view class="page">
    <view class="content">
      <view class="filter-tabs">
        <view
          v-for="f in filters"
          :key="f.key"
          class="filter-tab"
          :class="{ active: activeFilter === f.key }"
          @click="activeFilter = f.key"
        >
          {{ f.label }}<text class="filter-count">{{ counts[f.key] }}</text>
        </view>
      </view>

      <skeleton-list v-if="loading" :rows="3"></skeleton-list>
      <template v-else>
        <view v-if="!filtered.length" class="empty-wrap">
          <empty-state icon="📅" :title="emptyTitle" :desc="emptyDesc" action-text="去活动广场" @action="goActivity"></empty-state>
        </view>

        <view v-for="item in filtered" :key="item.activityId" class="my-card">
          <view class="card-top" @click="openDetail(item)">
            <image class="mc-cover" :src="imageUrl(item.cover)" mode="aspectFill"></image>
            <view class="mc-info">
              <view class="mc-title-row">
                <text class="mc-title">{{ item.title }}</text>
                <text class="mc-status" :class="'st-' + item.displayStatus">{{ statusLabel(item.displayStatus) }}</text>
              </view>
              <text class="mc-line">发起人：{{ item.creatorName || '—' }}</text>
              <text class="mc-line">活动时间：{{ formatActivityTime(item.startTime) }} 至 {{ formatActivityTime(item.endTime) }}</text>
              <text class="mc-line">活动地点：{{ item.location || '—' }}</text>
              <view class="mc-tags">
                <text class="mc-points">+{{ item.points || 0 }} 积分</text>
                <text class="mc-role" :class="{ owner: item.role === 'owner' }">角色：{{ item.role === 'owner' ? '负责人' : '参与者' }}</text>
                <text v-if="item.role === 'participant' && item.makeupStatus === 'approved'" class="mc-makeup">已补签</text>
              </view>
            </view>
          </view>
          <view class="card-foot">
            <text class="foot-hint">{{ footHint(item) }}</text>
            <view v-if="item.role === 'owner'" class="btn btn-primary btn-sm action-btn" @click="openAttendance(item)">签到情况</view>
            <view
              v-else
              class="btn btn-sm action-btn"
              :class="[participantAction(item).cls, { 'btn-disabled': participantAction(item).disabled }]"
              @click="handleParticipant(item)"
            >{{ participantAction(item).text }}</view>
          </view>
        </view>
      </template>
      <view class="page-bottom-space"></view>
    </view>

    <!-- 负责人：签到情况弹窗（上方同活动卡片 + 大号签到码 / 二维码 + 报名名单 / 签到统计） -->
    <so-popup v-model="attVisible" position="bottom">
      <view v-if="att" class="att-sheet">
        <view class="att-head">
          <text class="att-heading">签到情况</text>
          <text class="att-close" @click="attVisible = false">关闭</text>
        </view>

        <view class="att-card">
          <image class="att-cover" :src="imageUrl(att.cover)" mode="aspectFill"></image>
          <view class="att-info">
            <view class="att-title-row">
              <text class="att-name">{{ att.title }}</text>
              <text class="att-status" :class="'st-' + att.displayStatus">{{ statusLabel(att.displayStatus) }}</text>
            </view>
            <text class="att-line">发起人：{{ att.creatorName || '—' }}</text>
            <text class="att-line">活动时间：{{ formatActivityTime(att.startTime) }} 至 {{ formatActivityTime(att.endTime) }}</text>
            <text class="att-line">活动地点：{{ att.location || '—' }}</text>
            <view class="att-tags">
              <text class="att-points">+{{ att.points || 0 }} 积分</text>
              <text class="att-role">角色：负责人</text>
            </view>
          </view>
        </view>

        <view v-if="att.signinType === 'qr'" class="att-signin att-qr">
          <text class="att-label">扫码签到</text>
          <image v-if="qrDataUrl" class="qr-img" :src="qrDataUrl" mode="aspectFit"></image>
          <text class="qr-tip">请学生用手机相机 / 微信「扫一扫」扫描二维码，打开签到页后会自动带入签到码，点击「确认签到」即可。</text>
          <text v-if="isLocalhost" class="qr-warn">当前是 localhost 地址，手机无法打开此二维码；请用局域网地址（npm run dev 终端提示）访问教师端后再展示。</text>
        </view>
        <view v-else class="att-signin att-code">
          <text class="att-label">现场签到码</text>
          <text class="signin-code-big">{{ att.signinCode || '------' }}</text>
          <text class="code-tip">请向学生公布 4 位签到码，学生在签到页输入即可签到。</text>
        </view>

        <view class="att-tabs">
          <view class="att-tab" :class="{ active: attTab === 'list' }" @click="attTab = 'list'">报名名单</view>
          <view class="att-tab" :class="{ active: attTab === 'stat' }" @click="attTab = 'stat'">签到统计</view>
          <view class="att-tab" :class="{ active: attTab === 'makeup' }" @click="attTab = 'makeup'">补签审核<text v-if="pendingMakeupCount" class="att-tab-badge">{{ pendingMakeupCount }}</text></view>
        </view>
        <view v-if="attLoading" class="att-loading">加载中…</view>
        <template v-else>
          <view v-if="attTab === 'list'">
            <view v-if="!participants.length" class="att-empty">还没有学生报名</view>
            <view v-for="p in participants" :key="p.id" class="participant">
              <avatar-view :user="p.user" size="sm"></avatar-view>
              <view class="p-info">
                <text class="p-name">{{ p.user.name }}</text>
                <text class="p-meta">{{ p.user.className }} · {{ p.remark || '无备注' }}</text>
              </view>
              <view class="tag" :class="participantTagClass(p)">
                {{ participantLabel(p) }}
              </view>
            </view>
          </view>
          <view v-else-if="attTab === 'stat'" class="stat-grid">
            <view class="stat-cell">
              <text class="stat-value">{{ stats.signupCount || 0 }}</text>
              <text class="stat-label">报名人数</text>
            </view>
            <view class="stat-cell">
              <text class="stat-value" style="color: #16a34a">{{ stats.checkedInCount || 0 }}</text>
              <text class="stat-label">已签到</text>
            </view>
            <view class="stat-cell">
              <text class="stat-value" style="color: #f59e0b">{{ stats.notCheckedCount || 0 }}</text>
              <text class="stat-label">未签到</text>
            </view>
            <view class="stat-cell">
              <text class="stat-value" style="color: #7c3aed">{{ stats.rate || 0 }}%</text>
              <text class="stat-label">签到率</text>
            </view>
          </view>
          <view v-else class="makeup-review">
            <view v-if="!makeupRequests.length" class="att-empty">还没有补签申请</view>
            <view v-for="req in makeupRequests" :key="req.enrollmentId" class="makeup-item">
              <view class="makeup-head">
                <avatar-view :user="req.user" size="sm"></avatar-view>
                <view class="p-info">
                  <text class="p-name">{{ req.user.name }}</text>
                  <text class="p-meta">{{ req.user.className }} · {{ formatActivityTime(req.makeupTime) }} 提交</text>
                </view>
                <text class="makeup-state" :class="'ms-' + req.makeupStatus">{{ makeupLabel(req.makeupStatus) }}</text>
              </view>
              <text class="makeup-reason">补签理由：{{ req.reason }}</text>
              <image class="makeup-photo" :src="imageUrl(req.image)" mode="aspectFill" @click="previewMakeup(req.image)"></image>
              <text class="makeup-photo-tip">点击图片可查看大图</text>
              <view v-if="req.makeupStatus === 'pending'" class="makeup-actions">
                <view class="btn btn-plain btn-sm makeup-btn" @click="reviewMakeup(req, 'reject')">拒绝</view>
                <view class="btn btn-primary btn-sm makeup-btn" @click="reviewMakeup(req, 'approve')">通过</view>
              </view>
              <text v-else-if="req.reviewTime" class="makeup-reviewed">{{ req.makeupStatus === 'approved' ? '已通过' : '已拒绝' }} · {{ formatActivityTime(req.reviewTime) }}</text>
            </view>
          </view>
        </template>
      </view>
    </so-popup>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import qrcode from 'qrcode-generator'
import { formatActivityTime, imageUrl } from '@/common/format'
import { useActivityStore } from '@/stores/activity'
import { useUiStore } from '@/stores/ui'

const activityStore = useActivityStore()
const ui = useUiStore()

const list = ref([])
const loading = ref(true)
const activeFilter = ref('all')
const nowTick = ref(Date.now())
const filters = [
  { key: 'all', label: '全部活动' },
  { key: 'pending', label: '待开展' },
  { key: 'ongoing', label: '进行中' },
  { key: 'finished', label: '已结束' }
]
const STATUS_LABELS = { signup: '报名中', closed: '报名已截止', ongoing: '进行中', finished: '已结束' }

let pendingManageId = 0
let autoOpened = false

const counts = computed(() => {
  const c = { all: list.value.length, pending: 0, ongoing: 0, finished: 0 }
  list.value.forEach((item) => {
    if (c[item.phase] !== undefined) c[item.phase] += 1
  })
  return c
})
const filtered = computed(() => {
  if (activeFilter.value === 'all') return list.value
  return list.value.filter((item) => item.phase === activeFilter.value)
})
const emptyTitle = computed(() => (activeFilter.value === 'all' ? '还没有活动' : '该分类下暂无活动'))
const emptyDesc = computed(() => (activeFilter.value === 'all' ? '去活动广场报名或发布一个活动吧' : '切换上方筛选看看其他活动'))

onLoad((options) => {
  pendingManageId = Number((options && options.manage) || 0)
})

onShow(() => {
  load()
})

async function load() {
  loading.value = true
  nowTick.value = Date.now()
  try {
    list.value = (await activityStore.fetchMyActivities()) || []
    if (pendingManageId && !autoOpened) {
      const target = list.value.find((item) => Number(item.activityId) === Number(pendingManageId) && item.role === 'owner')
      if (target) {
        autoOpened = true
        pendingManageId = 0
        openAttendance(target)
      }
    }
  } catch (e) {
    ui.toast(e.message)
  } finally {
    loading.value = false
  }
}

function parseTime(value) {
  if (!value) return 0
  const t = new Date(String(value).replace(' ', 'T')).getTime()
  return Number.isFinite(t) ? t : 0
}

function statusLabel(status) {
  return STATUS_LABELS[status] || '已结束'
}

function footHint(item) {
  if (item.role === 'owner') return '已报名 ' + (item.signupCount || 0) + ' 人'
  if (item.phase === 'finished') {
    if (item.enrollStatus === 'checked_in') {
      if (item.makeupStatus === 'approved') return item.evaluated ? '已补签 · 已评价' : '已补签，按签到处理'
      return item.evaluated ? '已签到 · 已评价' : '已签到'
    }
    if (item.enrollStatus === 'enrolled') {
      if (item.makeupStatus === 'pending') return '补签申请待审核'
      if (item.makeupStatus === 'approved') return '补签已通过，按签到处理'
      if (item.makeupStatus === 'rejected') return '补签未通过，未参与'
      return '活动已结束，可申请补签'
    }
    return '活动已结束'
  }
  return '报名截止：' + formatActivityTime(item.signupDeadline)
}

// 学生操作按钮状态机：截止前取消报名 → 截止后签到（未开始禁用）→ 签到后评价（未结束禁用）→ 已评价；
// 活动已结束仍未签到 → 待补签（橙色）→ 补签审核中 → 已补签（可评价）/ 未参与
function participantAction(item) {
  const now = nowTick.value
  const start = parseTime(item.startTime)
  const end = parseTime(item.endTime)
  const deadline = parseTime(item.signupDeadline)
  if (item.enrollStatus === 'checked_in') {
    if (item.evaluated) return { type: 'none', text: '已评价', cls: 'btn-plain', disabled: true }
    if (now < end) return { type: 'evaluate', text: '去评价', cls: 'btn-primary', disabled: true }
    return { type: 'evaluate', text: '去评价', cls: 'btn-primary', disabled: false }
  }
  if (item.enrollStatus === 'enrolled') {
    if (now < deadline) return { type: 'cancel', text: '取消报名', cls: 'btn-plain', disabled: false }
    if (!item.needSignin) return { type: 'none', text: '已报名', cls: 'btn-plain', disabled: true }
    if (now < start) return { type: 'signin', text: '去签到', cls: 'btn-primary', disabled: true }
    if (now <= end) return { type: 'signin', text: '去签到', cls: 'btn-primary', disabled: false }
    if (item.makeupStatus === 'pending') return { type: 'none', text: '补签审核中', cls: 'btn-plain', disabled: true }
    if (item.makeupStatus === 'rejected') return { type: 'none', text: '未参与', cls: 'btn-plain', disabled: true }
    return { type: 'makeup', text: '待补签', cls: 'btn-warning', disabled: false }
  }
  return { type: 'detail', text: '查看活动', cls: 'btn-plain', disabled: false }
}

async function handleParticipant(item) {
  const action = participantAction(item)
  if (!action || action.disabled) return
  if (action.type === 'detail') return openDetail(item)
  if (action.type === 'signin') return uni.navigateTo({ url: '/pages/activity/signin?id=' + item.activityId })
  if (action.type === 'evaluate') return uni.navigateTo({ url: '/pages/activity/evaluate?id=' + item.activityId })
  if (action.type === 'makeup') return uni.navigateTo({ url: '/pages/activity/makeup?id=' + item.activityId })
  if (action.type === 'cancel') {
    const ok = await ui.confirm('确定取消报名「' + item.title + '」吗？')
    if (!ok) return
    try {
      await activityStore.cancel(item.activityId)
      ui.toast('已取消报名')
      await load()
    } catch (e) {
      ui.toast(e.message)
      await load()
    }
  }
}

function openDetail(item) {
  uni.navigateTo({ url: '/pages/activity/detail?id=' + item.activityId })
}

function goActivity() {
  uni.switchTab({ url: '/pages/activity/list' })
}

// ---------------- 负责人的「签到情况」弹窗 ----------------
const attVisible = ref(false)
const att = ref(null)
const attTab = ref('list')
const attLoading = ref(false)
const participants = ref([])
const stats = ref({})
const makeupRequests = ref([])
const reviewing = ref(false)
const pendingMakeupCount = computed(() => makeupRequests.value.filter((r) => r.makeupStatus === 'pending').length)
const qrDataUrl = ref('')
const isLocalhost = ref(false)

function buildQr(item) {
  try {
    const origin = typeof window !== 'undefined' && window.location ? window.location.origin : ''
    const link = origin + '/#/pages/activity/signin?id=' + item.activityId + '&code=' + encodeURIComponent(item.signinCode || '')
    const qr = qrcode(0, 'M')
    qr.addData(link)
    qr.make()
    qrDataUrl.value = qr.createDataURL(8, 8)
    const host = typeof window !== 'undefined' && window.location ? window.location.hostname : ''
    isLocalhost.value = host === 'localhost' || host === '127.0.0.1'
  } catch (e) {
    qrDataUrl.value = ''
  }
}

async function openAttendance(item) {
  att.value = item
  attTab.value = 'list'
  participants.value = []
  stats.value = {}
  makeupRequests.value = []
  qrDataUrl.value = ''
  if (item.signinType === 'qr') buildQr(item)
  attVisible.value = true
  await loadAttendanceData(item.activityId)
}

async function loadAttendanceData(activityId) {
  attLoading.value = true
  try {
    const [p, s, m] = await Promise.all([
      activityStore.fetchParticipants(activityId),
      activityStore.fetchStatistics(activityId),
      activityStore.fetchMakeupRequests(activityId)
    ])
    participants.value = p || []
    stats.value = s || {}
    makeupRequests.value = m || []
  } catch (e) {
    ui.toast(e.message)
  } finally {
    attLoading.value = false
  }
}

function participantLabel(p) {
  if (p.makeupStatus === 'approved') return '已补签'
  if (p.makeupStatus === 'pending') return '补签审核中'
  if (p.makeupStatus === 'rejected') return '未参与'
  return p.status === 'checked_in' ? '已签到' : '未签到'
}

function participantTagClass(p) {
  if (p.makeupStatus === 'pending') return 'tag-warning'
  if (p.makeupStatus === 'approved' || p.status === 'checked_in') return 'tag-success'
  return 'tag-plain'
}

function makeupLabel(status) {
  if (status === 'pending') return '待审核'
  if (status === 'approved') return '已通过'
  if (status === 'rejected') return '已拒绝'
  return ''
}

async function reviewMakeup(req, action) {
  if (reviewing.value) return
  const name = (req.user && req.user.name) || '学生'
  const text = action === 'approve'
    ? '确定通过「' + name + '」的补签申请吗？通过后将按已签到处理，可参与评价并计入签到统计。'
    : '确定拒绝「' + name + '」的补签申请吗？拒绝后该学生将显示「未参与」，且不能再次申请。'
  const ok = await ui.confirm(text)
  if (!ok) return
  reviewing.value = true
  try {
    await activityStore.reviewMakeup(att.value.activityId, req.enrollmentId, action)
    ui.toast(action === 'approve' ? '已通过补签申请' : '已拒绝补签申请')
    await loadAttendanceData(att.value.activityId)
  } catch (e) {
    ui.toast(e.message)
  } finally {
    reviewing.value = false
  }
}

function previewMakeup(url) {
  const src = imageUrl(url)
  uni.previewImage({ urls: [src], current: src })
}
</script>

<style scoped>
.page { min-height: 100vh; background-color: #f5f6fa; }
.content { padding: 22rpx 24rpx 0; }
.filter-tabs { display: flex; flex-direction: row; align-items: center; margin-bottom: 20rpx; background-color: #fff; border-radius: 24rpx; padding: 8rpx; box-shadow: 0 6rpx 18rpx rgba(31, 41, 55, 0.04); }
.filter-tab { flex: 1; text-align: center; height: 64rpx; line-height: 64rpx; border-radius: 18rpx; font-size: 24rpx; color: #5b6577; white-space: nowrap; }
.filter-tab.active { background-color: #3b6ef6; color: #fff; font-weight: 600; }
.filter-count { margin-left: 6rpx; font-size: 21rpx; opacity: 0.75; }
.my-card { background-color: #fff; border-radius: 24rpx; padding: 20rpx; margin-bottom: 22rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, 0.05); }
.card-top { display: flex; flex-direction: row; }
.mc-cover { width: 200rpx; height: 112rpx; border-radius: 16rpx; flex-shrink: 0; background-color: #eef1f7; }
.mc-info { flex: 1; min-width: 0; margin-left: 18rpx; }
.mc-title-row { display: flex; flex-direction: row; align-items: flex-start; }
.mc-title { flex: 1; min-width: 0; font-size: 29rpx; font-weight: 700; color: #1f2430; line-height: 1.35; }
.mc-status { margin-left: 12rpx; flex-shrink: 0; font-size: 20rpx; padding: 4rpx 12rpx; border-radius: 16rpx; white-space: nowrap; }
.st-signup { background-color: #e9f8ee; color: #16a34a; }
.st-closed { background-color: #fff5e6; color: #b45309; }
.st-ongoing { background-color: #eaf1ff; color: #3b6ef6; }
.st-finished { background-color: #f1f3f8; color: #5b6577; }
.mc-line { display: block; margin-top: 5rpx; font-size: 22rpx; color: #8a94a6; line-height: 1.45; }
.mc-tags { display: flex; flex-direction: row; align-items: center; margin-top: 8rpx; }
.mc-points { font-size: 22rpx; color: #f59e0b; font-weight: 600; }
.mc-role { margin-left: 14rpx; font-size: 21rpx; color: #3b6ef6; background-color: #eaf1ff; padding: 2rpx 10rpx; border-radius: 12rpx; }
.mc-role.owner { color: #7c3aed; background-color: #f1eaff; }
.card-foot { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-top: 14rpx; padding-top: 14rpx; border-top: 1rpx solid #f1f4f9; }
.foot-hint { font-size: 21rpx; color: #9aa3b2; flex: 1; min-width: 0; margin-right: 12rpx; }
.action-btn { width: 210rpx; height: 60rpx; border-radius: 30rpx; font-size: 24rpx; flex-shrink: 0; }
.empty-wrap { background-color: #fff; border-radius: 24rpx; margin-bottom: 20rpx; }

.att-sheet { background-color: #fff; border-radius: 28rpx 28rpx 0 0; padding: 24rpx 28rpx calc(30rpx + env(safe-area-inset-bottom)); max-height: 86vh; overflow-y: auto; box-sizing: border-box; }
.att-head { display: flex; flex-direction: row; align-items: center; justify-content: space-between; margin-bottom: 14rpx; }
.att-heading { font-size: 32rpx; font-weight: 700; color: #1f2430; }
.att-close { font-size: 24rpx; color: #3b6ef6; padding: 8rpx; }
.att-card { display: flex; flex-direction: row; background-color: #f7f9fd; border-radius: 20rpx; padding: 16rpx; }
.att-cover { width: 150rpx; height: 84rpx; border-radius: 12rpx; background-color: #eef1f7; flex-shrink: 0; }
.att-info { flex: 1; min-width: 0; margin-left: 14rpx; }
.att-title-row { display: flex; flex-direction: row; align-items: flex-start; }
.att-name { flex: 1; min-width: 0; font-size: 27rpx; font-weight: 700; color: #1f2430; line-height: 1.35; }
.att-status { margin-left: 10rpx; flex-shrink: 0; font-size: 20rpx; padding: 4rpx 12rpx; border-radius: 16rpx; white-space: nowrap; }
.att-line { display: block; margin-top: 4rpx; font-size: 21rpx; color: #8a94a6; line-height: 1.45; }
.att-tags { display: flex; flex-direction: row; align-items: center; margin-top: 8rpx; }
.att-points { font-size: 21rpx; color: #f59e0b; font-weight: 600; }
.att-role { margin-left: 12rpx; font-size: 20rpx; color: #7c3aed; }
.att-signin { display: flex; flex-direction: column; align-items: center; margin-top: 20rpx; padding: 22rpx 16rpx; background-color: #f7f9fd; border-radius: 20rpx; }
.att-label { font-size: 23rpx; color: #5b6577; font-weight: 600; }
.att-code .signin-code-big { margin: 12rpx 0 6rpx; font-size: 104rpx; font-weight: 800; letter-spacing: 22rpx; padding-left: 22rpx; color: #1f2430; line-height: 1.25; font-family: 'JetBrains Mono', 'Consolas', monospace; }
.code-tip { font-size: 21rpx; color: #8a94a6; }
.qr-img { width: 360rpx; height: 360rpx; margin-top: 14rpx; background-color: #fff; }
.qr-tip { margin-top: 12rpx; font-size: 22rpx; color: #8a94a6; text-align: center; line-height: 1.5; }
.qr-warn { margin-top: 10rpx; font-size: 21rpx; color: #ef4444; text-align: center; line-height: 1.5; }
.att-tabs { display: flex; flex-direction: row; background-color: #f3f5f9; border-radius: 16rpx; padding: 6rpx; margin-top: 20rpx; }
.att-tab { flex: 1; text-align: center; height: 58rpx; line-height: 58rpx; border-radius: 12rpx; font-size: 25rpx; color: #5b6577; }
.att-tab.active { background-color: #fff; color: #3b6ef6; font-weight: 600; box-shadow: 0 2rpx 8rpx rgba(31, 41, 55, 0.06); }
.att-tab-badge { display: inline-block; min-width: 28rpx; height: 28rpx; line-height: 28rpx; margin-left: 4rpx; padding: 0 6rpx; border-radius: 14rpx; background-color: #f59e0b; color: #fff; font-size: 19rpx; box-sizing: border-box; }
.mc-makeup { margin-left: 10rpx; font-size: 21rpx; color: #16a34a; background-color: #e9f8ee; padding: 2rpx 10rpx; border-radius: 12rpx; }
.makeup-review { margin-top: 14rpx; }
.makeup-item { padding: 16rpx 0; border-bottom: 1rpx solid #f1f4f9; }
.makeup-head { display: flex; flex-direction: row; align-items: center; }
.makeup-state { flex-shrink: 0; margin-left: 10rpx; padding: 4rpx 14rpx; border-radius: 14rpx; font-size: 21rpx; }
.ms-pending { background-color: #fff5e6; color: #d97706; }
.ms-approved { background-color: #e9f8ee; color: #16a34a; }
.ms-rejected { background-color: #f1f3f8; color: #5b6577; }
.makeup-reason { display: block; margin-top: 12rpx; font-size: 24rpx; color: #1f2430; line-height: 1.5; word-break: break-all; }
.makeup-photo { display: block; margin-top: 10rpx; width: 320rpx; height: 240rpx; border-radius: 16rpx; background-color: #eef1f7; }
.makeup-photo-tip { display: block; margin-top: 6rpx; font-size: 20rpx; color: #9aa3b2; }
.makeup-actions { display: flex; flex-direction: row; justify-content: flex-end; margin-top: 12rpx; }
.makeup-btn { margin-left: 14rpx; min-width: 150rpx; }
.makeup-reviewed { display: block; margin-top: 10rpx; font-size: 21rpx; color: #9aa3b2; text-align: right; }
.att-loading { padding: 30rpx 0; text-align: center; color: #9aa3b2; font-size: 23rpx; }
.att-empty { padding: 26rpx 0; text-align: center; color: #9aa3b2; font-size: 23rpx; }
.participant { display: flex; flex-direction: row; align-items: center; padding: 16rpx 0; border-bottom: 1rpx solid #f1f4f9; }
.p-info { flex: 1; min-width: 0; margin-left: 14rpx; }
.p-name { display: block; font-size: 25rpx; font-weight: 600; color: #1f2430; }
.p-meta { display: block; font-size: 21rpx; color: #8a94a6; }
.stat-grid { display: flex; flex-direction: row; flex-wrap: wrap; margin-top: 18rpx; }
.stat-cell { width: 25%; display: flex; flex-direction: column; align-items: center; padding: 12rpx 0; box-sizing: border-box; }
.stat-value { font-size: 36rpx; font-weight: 700; color: #1f2430; }
.stat-label { margin-top: 4rpx; font-size: 21rpx; color: #8a94a6; }

@media screen and (min-width: 960px) {
  .my-card { padding: 22px; }
  .mc-title { font-size: 19px; }
  .mc-line { font-size: 14px; }
  .filter-tab { font-size: 15px; }
  .mc-status { font-size: 13px; }
  .action-btn { width: 140px; }
  .mc-cover { width: 148px; height: 83px; }
  .att-cover { width: 112px; height: 63px; }
  .att-sheet { max-height: 80vh; }
  .makeup-photo { width: 280px; height: 210px; }
  .qr-img { width: 260px; height: 260px; }
  .att-code .signin-code-big { font-size: 84px; }
}
</style>
