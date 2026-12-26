<script setup>
import { onLaunch, onShow } from '@dcloudio/uni-app'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'

onLaunch(() => {
  const auth = useAuthStore()
  // 401/登录过期时会发出 campus:logout：立即清空 Pinia 登录态，避免登录页读到残留 token 又跳回首页形成循环
  uni.$on('campus:logout', () => {
    auth.logout()
  })
  auth.restore()
  if (auth.isLoggedIn) {
    // 启动时同步一次未读数（私信 + 通知），用于 tabBar 红点
    const message = useMessageStore()
    message.refreshUnread().catch(() => {})
    message.initSocket()
  }
  console.log('[校园圈] 应用启动，登录态：', auth.isLoggedIn ? auth.user.name : '未登录')
})

onShow(() => {
  const auth = useAuthStore()
  if (auth.isLoggedIn) {
    const message = useMessageStore()
    message.refreshUnread().catch(() => {})
    message.initSocket()
  }
})
</script>

<style>
@import './common/iconfont.css';

/* ============ 全局设计变量 ============ */
page {
  --c-primary: #3b6ef6;
  --c-primary-dark: #2554d6;
  --c-primary-light: #eaf1ff;
  --c-accent: #ff8a3d;
  --c-success: #16a34a;
  --c-success-light: #e9f8ee;
  --c-warning: #f59e0b;
  --c-warning-light: #fff5e6;
  --c-danger: #ef4444;
  --c-danger-light: #fdeaea;
  --c-pink: #db2777;
  --c-text: #1f2430;
  --c-text-2: #5b6577;
  --c-text-3: #9aa3b2;
  --c-border: #eef1f7;
  --c-bg: #f5f6fa;
  --c-card: #ffffff;
  --radius-lg: 28rpx;
  --radius: 20rpx;
  --radius-sm: 12rpx;
  --shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.06);

  background-color: var(--c-bg);
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
  color: var(--c-text);
  font-size: 28rpx;
  line-height: 1.6;
}

.row { display: flex; flex-direction: row; align-items: center; }
.row-between { display: flex; flex-direction: row; align-items: center; justify-content: space-between; }
.col { display: flex; flex-direction: column; }
.center { display: flex; align-items: center; justify-content: center; }
.flex-1 { flex: 1; min-width: 0; }
.muted { color: var(--c-text-3); font-size: 24rpx; }
.ellipsis { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }

.card {
  background-color: var(--c-card);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow);
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-sizing: border-box;
}

.btn {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 84rpx;
  border-radius: 42rpx;
  font-size: 28rpx;
  font-weight: 600;
  transition: transform 0.15s ease, opacity 0.15s ease;
  box-sizing: border-box;
}
.btn:active { transform: scale(0.97); opacity: 0.9; }
.btn-primary { background: linear-gradient(135deg, #3b6ef6, #6f97ff); color: #fff; box-shadow: 0 10rpx 22rpx rgba(59, 110, 246, 0.28); }
.btn-ghost { background-color: var(--c-primary-light); color: var(--c-primary); }
.btn-plain { background-color: #f3f5f9; color: var(--c-text-2); }
.btn-danger { background-color: var(--c-danger-light); color: var(--c-danger); }
.btn-warning { background-color: #fff3e0; color: #d97706; font-weight: 600; }
.btn-sm { height: 64rpx; border-radius: 32rpx; font-size: 25rpx; padding: 0 28rpx; }
.btn-block { width: 100%; }
.btn-disabled { opacity: 0.5; }

.tag { display: inline-flex; align-items: center; height: 40rpx; padding: 0 16rpx; border-radius: 20rpx; font-size: 22rpx; line-height: 1; white-space: nowrap; flex-shrink: 0; }
.tag-primary { background-color: var(--c-primary-light); color: var(--c-primary); }
.tag-success { background-color: var(--c-success-light); color: var(--c-success); }
.tag-warning { background-color: var(--c-warning-light); color: #b45309; }
.tag-danger { background-color: var(--c-danger-light); color: var(--c-danger); }
.tag-plain { background-color: #f1f3f8; color: var(--c-text-2); }

.avatar {
  width: 80rpx; height: 80rpx; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-size: 32rpx; font-weight: 700; flex-shrink: 0;
}
.avatar-sm { width: 60rpx; height: 60rpx; font-size: 26rpx; }
.avatar-lg { width: 120rpx; height: 120rpx; font-size: 46rpx; }

.divider { height: 1rpx; background-color: var(--c-border); margin: 20rpx 0; }
.fade-up { animation: fade-up 0.3s ease both; }
@keyframes fade-up { from { opacity: 0; transform: translateY(14rpx); } to { opacity: 1; transform: translateY(0); } }
.pulse-dot { width: 14rpx; height: 14rpx; border-radius: 50%; background-color: #22c55e; animation: pulse 1.4s ease-in-out infinite; }
@keyframes pulse { 0%,100% { transform: scale(1); box-shadow: 0 0 0 0 rgba(34,197,94,.5); } 50% { transform: scale(1.15); box-shadow: 0 0 0 10rpx rgba(34,197,94,0); } }

.safe-bottom { padding-bottom: calc(24rpx + env(safe-area-inset-bottom)); }
.page-bottom-space { height: 40rpx; }

/* 数字 / 时间 */
.mono { font-family: 'JetBrains Mono', 'Consolas', monospace; }

/* ============ 响应式：桌面端（≥960px），手机端保持原有布局 ============ */
@media screen and (min-width: 960px) {
  html, body { background-color: #e9edf6; }

  /* 页面整体收拢为居中版心，不再把 750rpx 的移动端布局横向拉满整个屏幕 */
  uni-page-body { max-width: 1120px; margin-left: auto; margin-right: auto; box-shadow: 0 0 60px rgba(31, 41, 55, 0.06); }
  uni-page[data-page="pages/index/index"] uni-page-body { max-width: 1200px; }
  uni-page[data-page="pages/activity/list"] uni-page-body { max-width: 1120px; }
  uni-page[data-page="pages/login/login"] uni-page-body { max-width: 780px; }

  uni-page[data-page="pages/admin/notices"] uni-page-body,
  uni-page[data-page="pages/admin/review"] uni-page-body,
  uni-page[data-page="pages/admin/users"] uni-page-body { max-width: 1000px; }

  uni-page[data-page="pages/mine/mine"] uni-page-body,
  uni-page[data-page="pages/post/detail"] uni-page-body,
  uni-page[data-page="pages/message/chat"] uni-page-body,
  uni-page[data-page="pages/message/list"] uni-page-body,
  uni-page[data-page="pages/notice/list"] uni-page-body,
  uni-page[data-page="pages/topic/topic"] uni-page-body,
  uni-page[data-page="pages/user/home"] uni-page-body,
  uni-page[data-page="pages/user/blocks"] uni-page-body,
  uni-page[data-page="pages/activity/detail"] uni-page-body,
  uni-page[data-page="pages/mine/favorites"] uni-page-body,
  uni-page[data-page="pages/mine/enrollments"] uni-page-body { max-width: 900px; }

  uni-page[data-page="pages/mine/posts"] uni-page-body,
  uni-page[data-page="pages/mine/evaluations"] uni-page-body,
  uni-page[data-page="pages/publish/publish"] uni-page-body { max-width: 860px; }

  uni-page[data-page="pages/teacher/activity-edit"] uni-page-body,
  uni-page[data-page="pages/about/about"] uni-page-body { max-width: 780px; }

  uni-page[data-page="pages/register/register"] uni-page-body,
  uni-page[data-page="pages/activity/signup"] uni-page-body,
  uni-page[data-page="pages/activity/signin"] uni-page-body,
  uni-page[data-page="pages/activity/evaluate"] uni-page-body,
  uni-page[data-page="pages/activity/makeup"] uni-page-body,
  uni-page[data-page="pages/user/edit"] uni-page-body { max-width: 640px; }

  /* 桌面端内容区留白更宽 */
  .content { padding-left: 28px !important; padding-right: 28px !important; padding-top: 22px !important; }

  /* 底部 tabBar：窄屏仍贴底全宽；桌面端收拢为居中的底部导航坞 */
  uni-tabbar.uni-tabbar-bottom .uni-tabbar {
    left: 50% !important;
    right: auto !important;
    transform: translateX(-50%);
    width: min(760px, calc(100vw - 48px)) !important;
    border-radius: 24px 24px 0 0 !important;
    box-shadow: 0 -10px 34px rgba(31, 41, 55, 0.14);
    overflow: hidden;
  }

  /* 底部弹层在桌面端限宽居中 */
  .so-popup-panel.panel-bottom {
    max-width: 680px;
    margin: 0 auto;
    border-radius: 24px 24px 0 0;
    overflow: hidden;
  }

  /* 活动详情 / 动态详情的固定底栏：与 900px 版心对齐，而不是铺满整屏 */
  uni-page[data-page="pages/activity/detail"] .bottom-bar,
  uni-page[data-page="pages/post/detail"] .bottom-bar {
    left: 50% !important;
    right: auto !important;
    transform: translateX(-50%);
    width: 100%;
    max-width: 900px;
    box-sizing: border-box;
  }
}

/* 桌面端活动列表：两列卡片栅格（活动卡片组件在子组件内，用全局规则覆盖高度） */
@media screen and (min-width: 960px) {
  .activity-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 22px; align-items: start; }
  .activity-grid .activity-card { margin-bottom: 0 !important; }

  /* 电脑端图片框保持原图比例：活动封面 750×420（不再拉成扁长条） */
  .activity-card .cover-wrap { height: auto !important; }
  .activity-card .cover { height: auto !important; aspect-ratio: 750 / 420; }

  /* 动态图片九宫格：上传原图多为 600×600 方图，电脑端用方形框 */
  .image-grid .grid-image { height: auto !important; aspect-ratio: 1 / 1; }
  .image-grid .grid-item.single { width: 340px; }
  .image-grid.count-2 .grid-item { width: 240px; }
}
</style>
