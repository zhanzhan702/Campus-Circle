# -*- coding: utf-8 -*-
"""第三章 WEB前端详细设计和实现"""
from report_lib import code_block, figure, h1, h2, h3, para, table

SHOTS = r'D:\Code\vite\期末项目考核\campus-community-uni\_shots\final'


def build(doc):
    h1(doc, '三 WEB前端详细设计和实现')

    para(doc,
         '本章按「配置文件—页面—子组件—状态管理—接口与异常—动态交互」的顺序说明实现细节。'
         '前端工程共 57 个源文件、约 8500 行代码（含注释与样式），其中 28 个页面、13 个子组件、5 个 Pinia Store；'
         '后端工程 78 个 Java 文件、约 7200 行代码，包含 15 个实体与仓库、12 个 Service、13 个 Controller 以及 23 个单元/集成测试。')

    # ================= 3.1 配置文件 =================
    h2(doc, '3.1 主要配置文件及说明')
    para(doc,
         'uni-app 工程的核心配置是 pages.json（页面与 tabBar）和 manifest.json（应用与平台信息），'
         '再加上 Vite 配置、应用入口与请求工具类。各文件职责见表 3-1。')
    table(doc,
          ['文件', '作用', '关键配置'],
          [
              ['src/pages.json', '注册 28 个页面、5 个 tabBar、窗口样式、下拉刷新', 'navigationStyle: custom；tabBar 5 项；首页/活动/消息开启下拉刷新'],
              ['src/manifest.json', '应用名称、版本、H5 路由模式、小程序配置', 'H5 使用 hash 路由；mp-weixin 关闭域名校验'],
              ['vite.config.js', 'Vite + uni 插件、开发服务器端口', 'port 5181；文件监听改为轮询避免 Windows EBUSY'],
              ['src/main.js', '创建应用实例并挂载 Pinia', 'createSSRApp + app.use(createPinia())'],
              ['src/App.vue', '全局样式变量、启动逻辑与未读同步', 'CSS 变量、卡片/按钮/头像工具类、恢复登录态、同步未读数'],
              ['src/utils/request.js', 'uni.request 封装', '拼 baseURL、注入 Bearer 令牌、401/403/超时处理、上传封装'],
              ['src/utils/authGuard.js', '页面登录守卫', '受保护页面 onShow 校验令牌，无令牌回到登录页'],
              ['src/common/format.js', '格式化工具', '相对时间、活动时间、图片地址、千分位'],
          ],
          widths=[4.0, 6.6, 6.0],
          title='表 3-1 主要配置文件与工具类',
          aligns=['left', 'left', 'left'])

    h3(doc, '3.1.1 pages.json：页面注册与 tabBar')
    para(doc,
         'pages.json 中页面顺序决定启动页，因此把登录页放在第一位；5 个 tabBar 页面分别对应首页、活动、发布、消息、我的。'
         '带自定义导航栏的页面声明 navigationStyle: custom，由自研组件 page-header 接管顶部样式；'
         '首页、活动页与消息页开启下拉刷新，由页面中的 onPullDownRefresh 处理。')
    code_block(doc, '''
{
  "pages": [
    { "path": "pages/login/login", "style": { "navigationStyle": "custom" } },
    { "path": "pages/index/index", "style": { "navigationStyle": "custom", "enablePullDownRefresh": true } },
    { "path": "pages/activity/list", "style": { "navigationStyle": "custom", "enablePullDownRefresh": true } },
    { "path": "pages/publish/publish", "style": { "navigationStyle": "custom" } },
    { "path": "pages/message/list", "style": { "navigationStyle": "custom", "enablePullDownRefresh": true } },
    { "path": "pages/mine/mine", "style": { "navigationStyle": "custom" } },
    { "path": "pages/post/detail", "style": { "navigationBarTitleText": "动态详情" } },
    { "path": "pages/mine/enrollments", "style": { "navigationBarTitleText": "我的活动" } },
    { "path": "pages/admin/review", "style": { "navigationBarTitleText": "内容审核" } }
    // … 共 28 个页面
  ],
  "tabBar": {
    "color": "#8a94a6", "selectedColor": "#3b6ef6",
    "list": [
      { "pagePath": "pages/index/index", "text": "首页", "iconPath": "static/tabbar/home.png" },
      { "pagePath": "pages/activity/list", "text": "活动", "iconPath": "static/tabbar/activity.png" },
      { "pagePath": "pages/publish/publish", "text": "发布", "iconPath": "static/tabbar/publish.png" },
      { "pagePath": "pages/message/list", "text": "消息", "iconPath": "static/tabbar/message.png" },
      { "pagePath": "pages/mine/mine", "text": "我的", "iconPath": "static/tabbar/mine.png" }
    ]
  }
}''')

    h3(doc, '3.1.2 manifest.json 与 vite.config.js')
    para(doc,
         'manifest.json 声明应用名称、版本与各端配置：H5 使用 hash 路由，便于直接以 #/pages/... 形式访问页面；'
         '微信小程序端关闭合法域名校验，便于本地真机联调。'
         'vite.config.js 固定 H5 开发端口 5181，并把 watch 改为轮询 300 ms，避免 Windows 上截图/压缩包触发 EBUSY。')
    code_block(doc, '''
// manifest.json（节选）
{
  "name": "校园圈",
  "appid": "",
  "mp-weixin": { "appid": "", "setting": { "urlCheck": false }, "usingComponents": true },
  "h5": { "title": "校园圈", "router": { "mode": "hash" } },
  "vueVersion": "3"
}

// vite.config.js
export default defineConfig({
  plugins: [uni()],
  server: {
    port: 5181,
    host: true,
    watch: { usePolling: true, interval: 300, ignored: ['**/.*', '**/*.zip', '**/*.docx'] }
  }
})''')

    h3(doc, '3.1.3 main.js 与 App.vue：Pinia 挂载与启动逻辑')
    para(doc,
         'uni-app Vue 3 要求导出 createApp，并在其中挂载 Pinia，页面里才能直接使用 store。'
         'App.vue 的 onLaunch 恢复本地登录态并同步一次未读数；onShow 时再次同步，保证从后台切回应用时红点及时刷新。'
         'request.js 遇到 401 时会清空本地缓存并跳转登录页，同时广播事件通知 Pinia 重置登录态，'
         '避免「缓存已清、store 仍有 token」的登录页弹回问题。')
    code_block(doc, '''
// main.js
import { createSSRApp } from 'vue'
import * as Pinia from 'pinia'
import App from './App.vue'

export function createApp() {
  const app = createSSRApp(App)
  app.use(Pinia.createPinia())
  return { app, Pinia }
}

// App.vue（onLaunch / onShow）
onLaunch(() => {
  const auth = useAuthStore()
  auth.restore()
  if (auth.isLoggedIn) useMessageStore().refreshUnread().catch(() => {})
})

onShow(() => {
  if (useAuthStore().isLoggedIn) useMessageStore().refreshUnread().catch(() => {})
})''')

    # ================= 3.2 页面 =================
    h2(doc, '3.2 各个页面组件')

    h3(doc, '3.2.1 登录与注册页')
    para(doc,
         '登录页由品牌区、账号密码表单、演示账号快捷填充三部分组成，使用自定义导航栏并铺满整屏渐变背景。'
         '进入页面时先执行 auth.restore()，若本地已有令牌则直接 switchTab 进入首页；'
         '登录成功后把 token 与 user 写入 Pinia 并用 uni.setStorageSync 持久化，因此刷新页面仍保持登录。'
         '注册页支持学生/教师两种身份，注册成功后自动登录。')
    code_block(doc, '''
async login(account, password) {
  this.loading = true
  this.lastError = ''
  try {
    const res = await post('/api/auth/login', { account, password },
      { auth: false, redirectOn401: false })   // 密码错误不当作登录过期
    this.token = res.token
    this.user = res.user
    this.persist()                            // uni.setStorageSync 持久化
    return res.user
  } catch (err) {
    this.lastError = err.message
    throw err
  } finally {
    this.loading = false
  }
}''')

    h3(doc, '3.2.2 首页：信息流与聚合数据')
    para(doc,
         '首页是使用频率最高的页面，由「搜索栏—轮播公告—热门话题—近期活动—校园动态」五部分组成。'
         '页面在 onLoad 中并行请求 /api/home（轮播、公告、近期活动、热帖、未读数）与 /api/posts（动态列表），'
         '并加载话题列表；动态列表支持「最新/最热」排序、下拉刷新、上拉加载与骨架屏。'
         '点赞、收藏在卡片上直接完成，评论跳转到动态详情后在底部固定输入栏直接输入发送，私信作者则在详情页发起。')
    code_block(doc, '''
onLoad(() => {
  loadHome()                                  // /api/home：轮播/公告/活动/未读
  feed.fetch({ reset: true })                 // /api/posts：动态信息流
  feed.fetchTopics().catch(() => {})
  message.refreshUnread().catch(() => {})
})

async function loadHome() {
  const data = await get('/api/home')
  banners.value = data.banners || []
  activities.value = data.activities || []
  if (data.stats) ui.setUnread(data.stats.messages, data.stats.notifications)
}

function switchSort(value) {                  // 最新 / 最热
  feed.sort = value
  feed.list = []
  feed.fetch({ reset: true })
}''')

    h3(doc, '3.2.3 动态详情与评论输入')
    para(doc,
         '动态详情页展示动态全文、图片、点赞收藏状态与评论列表；页面底部固定一个评论输入栏，输入文字点「发送」即可评论，'
         '不再需要点按钮打开弹层。点击某条评论的「回复」后，输入栏上方出现「回复 @某某」提示条，'
         '此时输入并发送即为对该评论的回复（评论表通过 parentId 关联父评论），输入栏左侧还提供点赞、收藏、私信作者快捷入口，'
         '发送成功后评论列表立即刷新。')
    code_block(doc, '''
async function load() {
  const [detail, commentList] = await Promise.all([
    get('/api/posts/' + postId.value),
    get('/api/posts/' + postId.value + '/comments')
  ])
  post.value = detail
  comments.value = commentList || []
}

async function sendComment() {                // 底部输入栏直接发送评论 / 回复
  const text = content.value.trim()
  if (!text) return
  await httpPost('/api/posts/' + postId.value + '/comments', {
    content: text,
    parentId: replyTarget.value ? replyTarget.value.id : null
  })
  content.value = ''
  replyTarget.value = null
  await reloadComments()
  ui.toast('评论成功')
}

async function startChat() {                  // 私信作者
  const conv = await message.openConversationWith(post.value.user.id)
  uni.navigateTo({ url: '/pages/message/chat?id=' + conv.id })
}''')

    h3(doc, '3.2.4 发布动态：图片上传与审核提示')
    para(doc,
         '发布页支持文字（1000 字）、最多 9 张图片（uni.chooseImage 后逐张上传到 /api/upload）、'
         '动态类型（日常/求助/失物招领）与话题选择。由于社区内容需要审核，页面显式提示「发布后需管理员审核」，'
         '提交成功后提示「等待管理员审核」并回到首页；首页通过 uni.$emit 收到事件后刷新信息流。')
    code_block(doc, '''
function chooseImage() {
  uni.chooseImage({
    count: 9 - images.value.length,
    sizeType: ['compressed'],
    success: async (res) => {
      for (const path of res.tempFilePaths) {
        const data = await uploadImage(path)    // POST /api/upload
        images.value.push(data.url)
      }
    }
  })
}

async function submit() {
  await post('/api/posts', {
    content: content.value.trim(),
    images: images.value,
    type: type.value,
    topic: topicName.value || null
  })
  ui.toast('发布成功，等待管理员审核')
  uni.$emit('campus:post-created')
  setTimeout(() => uni.switchTab({ url: '/pages/index/index' }), 800)
}''')

    h3(doc, '3.2.5 活动列表与详情：状态机驱动的操作按钮')
    para(doc,
         '活动列表支持按分类（8 类）、展示状态（报名中/进行中/已结束）、关键词筛选，并分页加载。'
         '活动详情页展示封面、时间地点、主办与指导老师、活动介绍、评价列表；底部固定操作栏提供「点赞 / 收藏 / 咨询」入口（点赞为心形图标 + 点赞数，点击切换 liked/likeCount，活动卡片同步显示点赞数），右侧再根据「报名/签到/评价」状态显示按钮：'
         '已报名且活动进行中显示「去签到」，已签到显示「去评价」，未报名且可报名显示「立即报名」，'
         '已报名显示「取消报名」，教师/管理员则显示「管理」入口。')
    code_block(doc, '''
const canSignin = computed(() => {
  if (!detail.value) return false
  return detail.value.displayStatus === 'ongoing' &&
    detail.value.needSignin &&
    detail.value.enrollment &&
    detail.value.enrollment.status === 'enrolled'
})

// 底部按钮状态机
// checked_in          -> 去评价
// canSignin           -> 去签到
// enrolled            -> 取消报名
// displayStatus=signup-> 立即报名
// displayStatus=ongoing-> 报名已截止
// 其他                -> 已结束''')

    h3(doc, '3.2.6 报名、签到与评价')
    para(doc,
         '报名页预填姓名、学号、班级与手机号，提交后调用 POST /api/activities/{id}/enroll，后端校验重复报名与名额后写库并发送报名成功通知。'
         '签到方式分为 4 位签到码与二维码：签到码活动输入教师现场公布的数字；二维码活动不显示输入框，'
         'H5 使用「拍照识别二维码」调起相机拍照或相册选图，经 jsQR 本地解码并校验二维码归属后自动签到（无需 HTTPS/App/微信），'
         '微信小程序/App 保留 uni.scanCode 扫一扫，链接直开则显示确认签到。'
         '后端校验活动、报名状态与签到码后把报名状态置为 checked_in，按活动积分给用户加分并写积分通知；'
         '签到成功后显示「签到成功」结果页（刷新/重进也按已签到的报名记录恢复），活动结束后可进入评价页；'
         '未签到学生可在活动结束后提交补签理由与到场图片，由活动负责人审核。'
         '评价页使用星级组件与文字输入，后端只允许已签到的学生评价，且每个活动只能评价一次。')
    code_block(doc, '''
// 签到：H5 二维码图片经 jsQR 解码 / 小程序用 uni.scanCode，结果统一交给 submit
async function submit() {
  await activityStore.checkin(id.value, code.value.trim())
  success.value = true
  ui.toast('签到成功 +' + points.value + ' 积分')
}

// 评价
async function submit() {
  await activityStore.evaluate(id.value, {
    score: score.value,          // 1~5
    content: content.value.trim()
  })
  ui.toast('评价成功，感谢反馈')
}''')

    h3(doc, '3.2.7 消息中心、私信与通知')
    para(doc,
         '消息页分为「私信」与「系统通知」两个 Tab：私信列表展示对方头像、姓名、最后一条消息、时间与未读数，'
         '点击进入聊天页；聊天页按气泡形式展示双方消息，支持文字发送与「活动卡片」分享（发送 type=activity 的消息，'
         '接收方点击可跳转活动详情）。实时性由原生 WebSocket（/ws，事务提交后推送）提供：聊天页收到 message 事件立即追加消息并刷新未读，断线自动重连；REST 仍用于首屏加载与补漏。系统通知按类型（活动/互动/审核/系统）展示，'
         '支持标记已读与一键全部已读，点击通知可跳转到对应的动态或活动详情。')
    code_block(doc, '''
// 聊天页：进入页面加载历史，WebSocket 实时追加新消息
onLoad((options) => {
  conversationId.value = Number(options.id)
  loadMessages()
})

// message store：统一处理 WebSocket 事件与未读数
onSocketEvent('message', (data) => {
  applyUnreadCounts(data.unreadMessages, data.unreadNotifications)
  fetchConversations()
})

async function send() {
  await message.sendMessage(conversationId.value, { content: content.value.trim(), type: 'text' })
  content.value = ''
  await loadMessages()
}

// 分享活动卡片
await message.sendMessage(conversationId.value, {
  content: act.title, type: 'activity', extra: String(act.id)
})''')

    h3(doc, '3.2.8 我的页面：按角色展示功能菜单')
    para(doc,
         '我的页展示头像、姓名、角色标签、学院班级、个性签名与积分，并提供「我的动态/活动/收藏/未读消息」四个数据入口。'
         '未读消息直接读取 message store 的 unreadMessages + unreadNotifications，WebSocket 收到新私信/通知或已读变化时实时增减，点击进入消息页。'
         '功能菜单根据角色动态渲染：教师额外出现「发布活动/活动管理」，管理员额外出现「内容审核/通知管理/用户管理」，'
         '所有角色可进入「黑名单」；学生只看到编辑资料与关于。数据通过 /api/my/overview 一次聚合返回，减少请求次数。')
    code_block(doc, '''
async function loadOverview() {
  const data = await get('/api/my/overview')
  overview.value = { ...overview.value, ...data }
  // { posts, enrollments, favorites, notifications, unreadMessages, unreadNotifications, points, pendingPosts }
// 未读消息数字：computed(() => message.unreadMessages + message.unreadNotifications)
}

// 模板中按角色渲染
<view v-if="auth.isTeacher || auth.isAdmin" class="menu-card">教师功能…</view>
<view v-if="auth.isAdmin" class="menu-card">管理员功能…</view>''')

    h3(doc, '3.2.9 教师端：发布活动与活动管理')
    para(doc,
         '教师发布活动页包含名称、分类多选（activity_category_rel 多对多）、地点、开始/结束/报名截止时间（日期+时间选择器）、人数上限、积分、'
         '是否需要签到、签到方式（签到码/二维码）与 4 位签到码、封面上传与活动介绍，提交后进入「我的活动」。'
         '「我的活动」统一展示我报名的和发布的活动，并提供报名名单、签到统计、补签审核入口；'
         '该页会显示活动的签到码（仅活动创建教师与管理员可见），学生端查询活动详情时后端不返回签到码。'
         '对于报名未截止且尚未结束的活动，活动创建教师（或管理员）可在我的活动或详情页删除：删除前二次确认，'
         '后端校验创建者与报名截止时间后级联清理该活动的报名、评价、收藏与旧通知，并给已报名学生发送「活动已取消」通知；'
         '报名已截止或活动已结束的活动不显示删除入口，接口也会返回 400。')
    code_block(doc, '''
async function submit() {
  const payload = {
    title: form.title.trim(),
    categoryIds: form.categoryIds,
    location: form.location.trim(),
    startTime: startDate.value + ' ' + startTime.value + ':00',
    endTime: endDate.value + ' ' + endTime.value + ':00',
    signupDeadline: deadlineDate.value + ' ' + deadlineTime.value + ':00',
    maxParticipants: Number(form.maxParticipants) || 0,
    points: Number(form.points) || 0,
    needSignin: form.needSignin,
    signinCode: form.signinCode,
    cover: form.cover,
    content: form.content
  }
  const res = await post('/api/activities', payload)
  uni.redirectTo({ url: '/pages/mine/enrollments?manage=' + res.id })
}''')

    h3(doc, '3.2.10 管理员端：内容审核、通知与用户管理')
    para(doc,
         '内容审核页按状态分四个 Tab（待审核/已通过/已隐藏/未通过），每条动态显示作者、内容、图片与发布时间，'
         '管理员可执行「通过/隐藏/驳回」，驳回与隐藏需填写原因，后端会向作者发送一条 type=admin 的系统通知。'
         '通知管理页可以发布公告与首页轮播图片，也可以向全站、某个角色或指定用户发送系统通知；'
         '用户管理页支持按姓名/学号搜索用户并启用或禁用账号，被禁用账号登录时返回 403。')
    code_block(doc, '''
function review(item, action) {
  if (action === 'approve') return doReview(item, 'approve', '')
  uni.showModal({
    title: '填写' + labels[action] + '原因',
    editable: true,
    placeholderText: '请输入原因，将通过系统通知发给作者',
    success: (res) => { if (res.confirm) doReview(item, action, res.content || '') }
  })
}

async function doReview(item, action, reason) {
  await post('/api/admin/posts/' + item.id + '/review', { action, reason })
  ui.toast('操作成功，已通知作者')
  load()
}''')

    # ================= 3.3 子组件 =================
    h2(doc, '3.3 子组件')
    para(doc,
         '工程共有 13 个自研子组件，全部放在 src/components/组件名/组件名.vue 下，'
         '由 uni-app 的 easycom 机制自动注册，页面中无需 import 即可使用。组件的输入通过 props 传入，'
         '交互通过 emit 回传，跨页面共享的数据则读写 Pinia。子组件清单见表 3-2。')
    table(doc,
          ['组件', '职责', '主要 props / 事件'],
          [
              ['post-card', '动态卡片：作者、时间、话题、正文、九宫格、点赞/评论/收藏', 'props: post / clamp；emit: click/like/comment/favorite/user/preview'],
              ['activity-card', '活动卡片：封面、状态、标题、时间地点、报名人数', 'props: activity；emit: click'],
              ['image-grid', '图片九宫格：1 张大图、2~4 张两列、5 张以上三列', 'props: images；emit: preview'],
              ['comment-sheet', '评论弹层（组件保留）：列表、回复、点赞、输入发送', 'props: modelValue / comments；emit: submit/like/user'],
              ['rating-stars', '星级评分（1~5 分），支持只读与文字说明', 'props: modelValue / readonly；emit: update:modelValue'],
              ['avatar-view', '文字头像：姓名首字 + 背景色，无需图片资源', 'props: user / size / clickable；emit: click'],
              ['page-header', '自定义导航栏：渐变背景、标题、副标题、徽标、返回键', 'props: title / subtitle / badge / showBack；默认插槽'],
              ['so-icon', '字体图标（base64 内联，H5 与小程序通用）', 'props: type / size / color'],
              ['so-popup', '弹层容器，支持底部与居中两种形态', 'props: modelValue / position / maskClick'],
              ['so-load-more', '列表加载状态（加载中/上拉加载/没有更多）', 'props: status / texts；emit: click'],
              ['skeleton-list', '列表骨架屏占位', 'props: rows'],
              ['empty-state', '空状态：图标、标题、说明与操作按钮', 'props: icon / title / desc / actionText；emit: action'],
              ['stat-item', '统计数字（我的页面、活动统计）', 'props: label / value / color'],
          ],
          widths=[2.6, 8.2, 5.6],
          title='表 3-2 子组件清单',
          aligns=['left', 'left', 'left'])

    h3(doc, '3.3.1 动态卡片 post-card')
    para(doc,
         '动态卡片是信息流的核心组件，负责头像、姓名、班级、相对时间、动态类型标签、话题标签、正文（可折叠为 4 行）、'
         '九宫格图片与底部操作栏。点赞/评论/收藏按钮通过 emit 把事件交给页面处理，页面再调用接口并更新 store，'
         '因此同一个卡片组件可以同时用于首页、话题页、我的动态、收藏页与个人主页。')
    code_block(doc, '''
<post-card
  v-for="post in feed.list"
  :key="post.id"
  :post="post"
  @click="openPost(post)"
  @like="handleLike"
  @favorite="handleFavorite"
  @comment="openPost(post, true)"
  @preview="previewPost(post, $event)"
></post-card>

<!-- 组件内部：点赞按钮 -->
<view class="action-item" @click.stop="$emit('like', post)">
  <so-icon :type="post.liked ? 'heart-filled' : 'heart'"
           :color="post.liked ? '#ef4444' : '#8a94a6'" size="16"></so-icon>
  <text class="action-text">{{ post.likeCount || 0 }}</text>
</view>''')
    code_block(doc, '''
/* 正文折叠 4 行 + 图片区自适应 */
.line-clamp {
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 4;
  overflow: hidden;
}''')

    h3(doc, '3.3.2 图片九宫格 image-grid')
    para(doc,
         'image-grid 根据图片数量自动切换布局：1 张显示为大图（360 rpx 高），2~4 张两列，5 张以上三列，'
         '点击图片通过 emit('
         'preview) 交给页面调用 uni.previewImage 预览，避免每个页面重复实现。')
    code_block(doc, '''
const layoutCount = computed(() => {
  const n = list.value.length
  if (n <= 1) return 1
  if (n <= 4) return 2
  return 3
})

// 模板
<view v-for="(img, index) in list" class="grid-item" :class="{ single: layoutCount === 1 }"
      @click.stop="$emit('preview', index)">
  <image class="grid-image" :src="img" mode="aspectFill"></image>
</view>''')

    h3(doc, '3.3.3 评论输入栏与评分组件 rating-stars')
    para(doc,
         '动态详情的评论输入栏固定在页面底部：左侧是点赞/收藏/私信图标，中间是输入框，右侧是发送按钮；'
         '点击某条评论的「回复」后，输入栏上方显示「回复 @某某」提示条，发送时把 parentId 一并提交，'
         '后端返回的评论对象包含 replyTo 字段，列表中展示为「回复 @某某：内容」。'
         '组件库中的 comment-sheet 弹层保留（列表 + 输入的弹层形态），可用于需要全屏评论的场景；'
         'rating-stars 用于活动评价与评价展示，v-model 绑定 1~5 分，只读模式下不可点击，'
         '并可根据分值显示「满意/非常满意」等文字。')

    h3(doc, '3.3.4 组件通信说明')
    para(doc,
         '组件间通信分三种情况：父传子使用 props（如 post-card 的 post、image-grid 的 images），'
         '子传父使用 emit（如 post-card 的 like/favorite/comment、image-grid 的 preview），'
         '跨页面共享使用 Pinia（auth、feed、activity、message、ui）。由于页面与组件都通过 store 读写同一份状态，'
         '登录态、动态列表、活动报名状态与未读数在任意页面都能即时拿到最新值，不需要逐层透传。')

    # ================= 3.4 状态管理 =================
    h2(doc, '3.4 状态管理设计（Pinia）')
    para(doc,
         '项目使用 Pinia 而非 Vuex：它基于组合式 API、没有 mutations 样板代码，且与 Vue 3 的类型推导配合更好。'
         '五个 store 的职责划分见表 3-3：auth 负责登录态，feed 负责动态列表与点赞收藏，'
         'activity 负责活动列表、详情与报名签到评价，message 负责私信与通知未读，ui 负责 tabBar 红点与全局提示。')
    table(doc,
          ['Store', '主要状态', '主要动作', '使用页面'],
          [
              ['auth', 'token / user（含 role、points、avatarColor）', 'restore、login、register、fetchMe、updateProfile、logout', '全部页面（登录守卫、请求令牌）'],
              ['feed', '动态列表、分页、话题、排序、话题列表', 'fetch、loadMore、refresh、setTopic、fetchTopics、toggleLike、toggleFavorite', '首页、话题页、我的动态、收藏'],
              ['activity', '活动列表、筛选条件、当前详情、我的报名/评价', 'fetch、fetchDetail、enroll、cancel、removeActivity、toggleLike、toggleFavorite、checkin、evaluate、fetchParticipants、fetchStatistics', '活动列表、详情、报名签到评价、教师管理'],
              ['message', '私信会话、通知列表、两类未读数', 'refreshUnread、fetchConversations、fetchNotifications、markRead、sendMessage', '消息中心、私信、通知、我的'],
              ['ui', '未读徽标、全局提示', 'setUnread、applyBadge、toast、confirm', '全部页面（tabBar 红点、提示）'],
          ],
          widths=[1.8, 5.2, 7.2, 3.8],
          title='表 3-3 Pinia Store 职责划分',
          aligns=['center', 'left', 'left', 'left'])
    para(doc,
         '以登录态为例：登录页写入 auth.token 与 auth.user 并持久化；首页、活动页、消息页、我的页在 onShow 中读取同一份状态，'
         '未登录时跳转登录页；request.js 注入的也是这份令牌；401 时通过事件让 auth 清空并删除本地缓存，'
         '因此「登录一次、全局可用、刷新不丢、过期即退」这一整条链路都由 Pinia 与本地缓存完成。')
    para(doc,
         '动态点赞使用了「局部更新」策略：store 的 toggleLike 只修改列表中对应那条动态的 liked 与 likeCount，'
         '不重新拉取整个列表；这样点赞时不会闪烁，列表滚动位置也不会丢失。')
    code_block(doc, '''
async toggleLike(id) {
  const res = await post('/api/posts/' + id + '/like')
  const item = this.list.find((p) => p.id === id)
  if (item) {
    item.liked = res.liked          // 只更新这一条，不重拉列表
    item.likeCount = res.likeCount
  }
  return res
}''')

    # ================= 3.5 接口与异常 =================
    h2(doc, '3.5 接口调用与异常处理')
    para(doc,
         'uni.request 不会因 4xx 抛异常，必须手动判断 statusCode。request.js 统一做了四件事：'
         '拼接 baseURL、注入 Authorization、区分 401/403/超时并给中文提示、401 时清理登录态并跳登录页。'
         '登录与注册接口传入 redirectOn401: false，避免「密码错误」被当成登录过期处理。'
         '另外封装了 uploadImage 处理图片上传。')
    code_block(doc, '''
export function request(options = {}) {
  const { url, method = 'GET', data, auth = true, redirectOn401 = true } = options
  return new Promise((resolve, reject) => {
    const header = { 'Content-Type': 'application/json' }
    if (auth) {
      const token = getToken()
      if (token) header.Authorization = 'Bearer ' + token
    }
    uni.request({
      url: BASE_URL + (url.startsWith('/api') ? url : API_PREFIX + url),
      method, data, header, timeout: 12000,
      success: (res) => {
        const status = res.statusCode
        const body = res.data
        const message = (body && body.message) || '请求失败（' + status + '）'
        if (status === 401) {
          if (redirectOn401) handleUnauthorized(message)
          else clearStorage()
          reject(new Error(message)); return
        }
        if (status === 403) { reject(new Error(message || '没有权限')); return }
        if (status >= 200 && status < 300) { resolve(body); return }
        reject(new Error(message))
      },
      fail: () => reject(new Error('网络异常，无法连接后端（' + BASE_URL + '）'))
    })
  })
}''')
    para(doc,
         '页面与接口的对应关系见表 3-4。所有接口的成功响应直接返回数据对象或分页对象'
         '（{ list, total, page, pageSize }），失败响应统一为 { code, message }，由 request.js 转成 Error 抛出，'
         '页面捕获后用 uni.showToast 提示。')
    table(doc,
          ['页面', '调用接口', '对应 Store'],
          [
              ['首页', 'GET /api/home、GET /api/posts、GET /api/topics、GET unread-count', 'feed、message、ui'],
              ['动态详情', 'GET /api/posts/{id}、GET/POST comments、POST like/favorite、POST /api/messages/conversations/with/{uid}', 'feed、message'],
              ['发布动态', 'POST /api/upload、POST /api/posts', 'feed'],
              ['活动列表/详情', 'GET /api/activities、GET /api/activities/{id}、POST like/favorite、GET evaluations', 'activity'],
              ['报名/签到/评价', 'POST enroll、DELETE enroll、POST checkin、POST evaluate', 'activity'],
              ['消息中心/私信/通知', 'GET conversations、GET/POST messages、GET notifications、POST read', 'message'],
              ['我的', 'GET /api/my/overview、GET /api/my/posts|enrollments|favorites|evaluations', 'auth、activity'],
              ['教师端', 'POST /api/activities、DELETE /api/activities/{id}、GET /api/activities?mine=1、GET participants/statistics', 'activity'],
              ['管理员端', 'GET /api/admin/posts、POST review、GET /api/admin/users、POST status、POST announcements', '—（页面直接调用）'],
          ],
          widths=[3.0, 9.6, 3.4],
          title='表 3-4 页面与接口映射',
          aligns=['center', 'left', 'left'])

    # ================= 3.6 动态 UI =================
    h2(doc, '3.6 动态 UI 与交互细节')
    para(doc,
         '为满足评分表中「动态 UI 元素（如徽标、动画）」的要求，项目在以下位置做了动态处理：'
         '（1）tabBar 未读红点：私信与通知未读数合计超过 0 时显示数字徽标，进入消息页后随已读自动减少；'
         '（2）页头消息铃铛：首页右上角铃铛显示未读通知数，点击进入通知页；'
         '（3）骨架屏：首页、活动、消息、我的首次加载时用 shimmer 骨架占位；'
         '（4）点赞动画与局部刷新：点赞后爱心变红、数字 +1，不重新加载列表；'
         '（5）弹层与固定栏：私信活动分享弹层从底部上滑、评论输入栏固定在页面底部、审核原因使用系统可编辑弹窗；'
         '（6）下拉刷新与上拉加载：首页、活动、消息支持下拉刷新，首页与活动支持上拉加载更多；'
         '（7）图片预览：九宫格图片点击后全屏预览，支持左右滑动。')
    para(doc,
         '这些动态元素都由数据驱动（状态变化 → 视图过渡），没有使用与业务无关的轮播动画，'
         '既保证了界面的「活」，也避免了在低端机型上出现掉帧。')
