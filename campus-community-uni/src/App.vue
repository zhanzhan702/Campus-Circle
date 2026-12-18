<script setup>
import { onLaunch, onShow } from '@dcloudio/uni-app'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'

onLaunch(() => {
  const auth = useAuthStore()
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
</style>
