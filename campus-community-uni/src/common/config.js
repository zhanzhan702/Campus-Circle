/**
 * 校园圈全局配置
 */

// 后端地址（Spring Boot，端口 3100）
// 优先级：VITE_API_BASE 环境变量 > H5 按当前访问主机名自动匹配 > localhost
// 手机通过 http://<电脑局域网IP>:5181 打开页面时，接口与图片会自动指向 http://<电脑局域网IP>:3100
function resolveBaseUrl() {
  const env = (import.meta.env && import.meta.env.VITE_API_BASE) || ''
  if (env) return String(env).replace(/\/+$/, '')
  if (typeof window !== 'undefined' && window.location && window.location.hostname) {
    return window.location.protocol + '//' + window.location.hostname + ':3100'
  }
  return 'http://localhost:3100'
}

export const BASE_URL = resolveBaseUrl()
export const API_PREFIX = '/api'

// 本地存储键
export const STORAGE_KEYS = {
  auth: 'campus_auth'
}

// 角色
export const ROLES = {
  student: '学生',
  teacher: '教师',
  admin: '管理员'
}

// 演示账号
export const DEMO_ACCOUNTS = [
  { account: '20240101', password: '123456', label: '学生', desc: '林晓雨' },
  { account: 'teacher', password: '123456', label: '教师', desc: '陈思远' },
  { account: 'admin', password: '123456', label: '管理员', desc: '平台管理员' }
]

// 动态类型
export const POST_TYPES = [
  { key: 'normal', label: '日常', color: '#3b6ef6', bg: '#eaf1ff' },
  { key: 'help', label: '求助', color: '#f59e0b', bg: '#fff5e6' },
  { key: 'lost', label: '失物招领', color: '#16a34a', bg: '#e9f8ee' }
]

// 动态审核状态
export const POST_STATUS = {
  pending: { label: '审核中', cls: 'tag-warning' },
  approved: { label: '已通过', cls: 'tag-success' },
  rejected: { label: '未通过', cls: 'tag-danger' },
  hidden: { label: '已隐藏', cls: 'tag-plain' }
}

// 活动分类（与后端种子数据一致）
export const ACTIVITY_CATEGORIES = [
  '思想引领', '志愿服务', '文体活动', '学术讲座', '实践实习', '社团风采', '心理健康', '劳动教育'
]

// 活动展示状态
export const ACTIVITY_STATUS = {
  signup: { label: '报名中', cls: 'tag-success' },
  ongoing: { label: '进行中', cls: 'tag-primary' },
  finished: { label: '已结束', cls: 'tag-plain' },
  closed: { label: '报名截止', cls: 'tag-warning' }
}

// 话题配色（后端话题为字符串，这里按名称取色；未命中用默认蓝）
export const TOPIC_COLORS = {
  校园日常: '#3b6ef6',
  学习打卡: '#7c3aed',
  社团招新: '#db2777',
  美食推荐: '#f59e0b',
  运动打卡: '#16a34a',
  考研上岸: '#0ea5e9',
  求职实习: '#b45309',
  校园活动: '#14b8a6',
  摄影日常: '#f97316',
  失物招领: '#64748b'
}

export const AVATAR_COLORS = [
  '#3b6ef6', '#7c3aed', '#db2777', '#f59e0b', '#16a34a',
  '#0ea5e9', '#f97316', '#6366f1', '#14b8a6', '#ef4444'
]

export function roleLabel(role) {
  return ROLES[role] || '用户'
}

export function postTypeMeta(type) {
  return POST_TYPES.find((item) => item.key === type) || POST_TYPES[0]
}

export function topicColor(topic) {
  return TOPIC_COLORS[topic] || '#3b6ef6'
}
