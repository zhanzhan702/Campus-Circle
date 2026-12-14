/**
 * 页面登录守卫：受保护页面 onShow 时校验本地令牌
 */
import { onShow } from '@dcloudio/uni-app'
import { useAuthStore } from '@/stores/auth'

export function useAuthGuard() {
  const auth = useAuthStore()
  const check = () => {
    if (!auth.token) {
      uni.reLaunch({ url: '/pages/login/login' })
      return false
    }
    return true
  }
  onShow(() => {
    check()
  })
  return { auth, check }
}
