/**
 * 通用格式化工具
 */
import { BASE_URL } from '@/common/config'

function pad(n) {
  return n < 10 ? '0' + n : '' + n
}

/** 后端返回的时间字符串是 "yyyy-MM-dd HH:mm:ss" */
export function formatDateTime(value, withSeconds = false) {
  if (!value) return '-'
  const text = String(value).replace('T', ' ')
  return text.slice(0, withSeconds ? 19 : 16)
}

export function formatClock(value) {
  if (!value) return '-'
  const text = String(value).replace('T', ' ')
  return text.slice(11, 16) || text
}

/** 相对时间：刚刚 / 5 分钟前 / 3 小时前 / 昨天 20:45 / 12-01 */
export function relativeTime(value) {
  if (!value) return ''
  const time = new Date(String(value).replace(' ', 'T')).getTime()
  if (!time) return formatDateTime(value)
  const diff = Date.now() - time
  const minute = 60 * 1000
  const hour = 60 * minute
  const day = 24 * hour
  if (diff < minute) return '刚刚'
  if (diff < hour) return Math.floor(diff / minute) + ' 分钟前'
  if (diff < day) return Math.floor(diff / hour) + ' 小时前'
  if (diff < 2 * day) return '昨天 ' + formatClock(value)
  if (diff < 7 * day) return Math.floor(diff / day) + ' 天前'
  return formatDateTime(value).slice(5)
}

/** 活动时间：12-06 08:00 */
export function formatActivityTime(value) {
  if (!value) return '-'
  const text = String(value).replace('T', ' ')
  return text.slice(5, 16)
}

/** 图片地址：数据库里是 /uploads/xxx.jpg 相对路径 */
export function imageUrl(path) {
  if (!path) return ''
  if (/^https?:\/\//.test(path)) return path
  return BASE_URL + path
}

/** 逗号分隔的图片字符串 → 数组（同时补齐完整地址） */
export function splitImages(text) {
  if (!text) return []
  if (Array.isArray(text)) return text.map(imageUrl)
  return String(text).split(',').map((s) => s.trim()).filter(Boolean).map(imageUrl)
}

/** 千分位 */
export function formatNumber(value) {
  const num = Number(value)
  if (!Number.isFinite(num)) return '0'
  return String(Math.round(num)).replace(/\B(?=(\d{3})+(?!\d))/g, ',')
}

export function percent(part, total) {
  if (!total) return 0
  return Math.min(100, Math.round((part / total) * 100))
}

/** 生成随机 id（小程序无 crypto.randomUUID） */
export function randomId(prefix = 'id') {
  return prefix + '-' + Date.now().toString(36) + '-' + Math.floor(Math.random() * 1e6).toString(36)
}
