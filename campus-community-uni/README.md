# 校园圈 · 前端工程（uni-app + Vue 3）

> 校园信息与活动交互平台的移动端，配套后端为同目录的 `campus-server`（Spring Boot 4.1.2 + MySQL 8，端口 3100）。
> 项目总览、报告、演示视频与答辩材料见上级目录 [README.md](../README.md)。

## 一、技术栈

| 项 | 版本 / 说明 |
| --- | --- |
| 跨端框架 | uni-app 3.0（Vue 3 编译器），一套代码编译 H5 与微信小程序 |
| 视图框架 | Vue 3.4.21（组合式 API / `<script setup>`） |
| 构建工具 | Vite 5.2.8 + @dcloudio/vite-plugin-uni；H5 开发端口 **5181** |
| 状态管理 | Pinia 2.1.7（auth / feed / activity / message / ui） |
| 样式 | SCSS + rpx，主题变量集中在 `App.vue` 与 `uni.scss` |
| 图标 | 自研 `so-icon`（base64 内联字体，H5 / 小程序通用） |

## 二、目录结构

```
campus-community-uni/
├── index.html
├── vite.config.js                # 端口 5181、轮询监听（避免 Windows EBUSY）
├── package.json                  # dev:h5 / build:h5 / dev:mp-weixin / build:mp-weixin / dev:app / build:app
└── src/
    ├── main.js                   # createSSRApp + Pinia 挂载
    ├── App.vue                   # 全局主题变量、启动恢复登录态、未读数同步
    ├── pages.json                # 28 个页面 + 5 个 tabBar + 窗口样式
    ├── manifest.json             # 应用信息、H5 hash 路由、小程序配置
    ├── uni.scss                  # 全局 SCSS 变量
    ├── common/
    │   ├── config.js             # BASE_URL、角色/类型/分类字典、演示账号、主题色
    │   ├── format.js             # 相对时间、活动时间、图片地址、千分位
    │   └── iconfont.css          # 字体图标（base64）
    ├── utils/
    │   ├── request.js            # uni.request 封装：JWT 注入、401/403/超时处理、上传
    │   └── authGuard.js          # 页面登录守卫（onShow 校验令牌）
    ├── stores/                   # 5 个 Pinia Store
    │   ├── auth.js               # 登录态、用户资料、持久化
    │   ├── feed.js               # 动态列表、分页、话题、点赞/收藏
    │   ├── activity.js           # 活动列表/详情、报名、签到、评价
    │   ├── message.js            # 私信会话、系统通知、未读数
    │   └── ui.js                 # tabBar 徽标、全局提示
    ├── components/              # 13 个自研组件（easycom 自动注册）
    │   ├── page-header/          # 自定义渐变导航栏
    │   ├── post-card/            # 动态卡片（点赞/评论/收藏/预览）
    │   ├── activity-card/        # 活动卡片
    │   ├── image-grid/           # 图片九宫格（1/2~4/5+ 三种布局）
    │   ├── comment-sheet/        # 评论弹层组件（详情页已改为底部固定输入栏，组件保留备用）
    │   ├── rating-stars/         # 星级评分（支持只读）
    │   ├── avatar-view/          # 文字头像（姓名首字 + 颜色）
    │   ├── stat-item/            # 统计数字
    │   ├── so-icon/              # 字体图标
    │   ├── so-popup/             # 弹层容器
    │   ├── so-load-more/         # 加载更多状态
    │   ├── skeleton-list/        # 骨架屏
    │   └── empty-state/          # 空状态
    ├── static/tabbar/            # tabBar 图标（5 组普通/选中）
    └── pages/                    # 28 个页面（见下）
```

## 三、页面清单（28 个）

| 分组 | 页面 | 路径 |
| --- | --- | --- |
| tabBar（5） | 首页 | `pages/index/index` |
| | 活动列表 | `pages/activity/list` |
| | 发布动态 | `pages/publish/publish` |
| | 消息中心 | `pages/message/list` |
| | 我的 | `pages/mine/mine` |
| 登录/注册（2） | 登录（演示账号填充） | `pages/login/login` |
| | 注册 | `pages/register/register` |
| 社区互动（9） | 动态详情 + 评论 | `pages/post/detail` |
| | 话题与搜索（动态、话题、用户搜索） | `pages/topic/topic` |
| | 个人主页 | `pages/user/home` |
| | 编辑资料 | `pages/user/edit` |
| | 我的动态 | `pages/mine/posts` |
| | 我的收藏（动态/活动） | `pages/mine/favorites` |
| | 系统通知 | `pages/notice/list` |
| | 私信聊天（支持活动卡片） | `pages/message/chat` |
| | 黑名单管理（加入/移出黑名单） | `pages/user/blocks` |
| 活动闭环（7） | 活动详情 | `pages/activity/detail` |
| | 报名表单 | `pages/activity/signup` |
| | 签到（签到码输入；二维码活动无输入框，H5 用拍照/相册选图 + jsQR 识别，小程序/App 用 `uni.scanCode` 扫一扫） | `pages/activity/signin` |
| | 活动评价 | `pages/activity/evaluate` |
| | 补签申请（补签理由 + 到场图片） | `pages/activity/makeup` |
| | 我的活动 / 我的评价 | `pages/mine/enrollments`、`pages/mine/evaluations` |
| 角色功能（5） | 发布活动（教师） | `pages/teacher/activity-edit` |
| | 内容审核（管理员） | `pages/admin/review` |
| | 通知管理（管理员） | `pages/admin/notices` |
| | 用户管理（管理员） | `pages/admin/users` |
| | 关于 | `pages/about/about` |

## 四、运行与构建

前置条件：Node.js ≥ 18（开发用 24.19.0），且后端已在 `http://localhost:3100` 启动。

```bash
# 安装依赖（若 node_modules 未提供）
npm install

# H5 开发（http://localhost:5181）——npm run dev 与 npm run dev:h5 等价
npm run dev
# 或 npm run dev:h5

# H5 生产构建 → dist/build/h5
npm run build:h5

# 微信小程序构建 → dist/build/mp-weixin（用微信开发者工具导入）
npm run build:mp-weixin

# App 构建 → dist/build/app（用 HBuilderX 导入 / 运行 / 云打包）
npm run build:app
```

后端地址由 `src/common/config.js` 的 `resolveBaseUrl()` 决定：H5 页面按当前访问主机名自动拼出 `http://<主机名>:3100`（手机用 `http://<电脑IP>:5181` 打开页面时，接口和图片自动走 `http://<电脑IP>:3100`，无需改代码）；可用环境变量 `VITE_API_BASE` 显式覆盖；小程序等非 H5 环境回退 `http://localhost:3100`。

### 部署到微信小程序 / App 端

> **关键：`VITE_API_BASE` 是构建时写入的。** 小程序与 App 等非 H5 环境没有 `window.location`，未设置环境变量时 `resolveBaseUrl()` 会回退 `http://localhost:3100`（手机上的 localhost 是手机自己，必然连不上）。先准备一个手机能访问的后端地址（正式发布建议 HTTPS 域名），再执行对应构建命令；之后修改地址必须重新构建。

**共同后端（HTTPS 反向代理）**：把 `campus-server/target/campus-server.jar` 部署到服务器，保持 MySQL、`uploads/` 持久化；用 Nginx 将 `https://api.your-domain.com` 的 `/api/`、`/uploads/` 转到后端 3100，`/ws` 额外加 WebSocket 升级头（`proxy_http_version 1.1; proxy_set_header Upgrade $http_upgrade; proxy_set_header Connection "upgrade"`），`client_max_body_size` 至少 10m。生产环境请用环境变量覆盖数据库密码与 `APP_JWT_SECRET`，不要沿用演示默认值。然后在下面命令里把 `VITE_API_BASE` 改成该 HTTPS 域名（末尾不要带 `/`）。

**微信小程序**
1. 编辑 `src/manifest.json` 的 `mp-weixin.appid` 为你的小程序 AppID（当前为空，构建出的 `project.config.json` 是 `touristappid`，游客号不能上传）。
2. PowerShell 执行：
   ```powershell
   $env:VITE_API_BASE = 'https://api.your-domain.com'
   npm run build:mp-weixin
   ```
3. 微信开发者工具 → 导入项目 → 目录选择 `campus-community-uni/dist/build/mp-weixin` → 填入 AppID → 编译/预览。
4. **本地联调（可选）**：`$env:VITE_API_BASE = 'http://<电脑局域网IP>:3100'` 重新构建；开发者工具「详情 → 本地设置」勾选「不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书」。`manifest.json` 已设 `urlCheck:false`。`uni.scanCode` 二维码签到请用「预览」或「真机调试」在手机上测（模拟器没有摄像头）。
5. **正式发布**：微信公众平台 → 开发管理 → 开发设置 → 服务器域名：`request`、`uploadFile`、`downloadFile` 合法域名填 `https://api.your-domain.com`，`socket` 合法域名填 `wss://api.your-domain.com`。开发者工具「上传」→ 微信公众号平台「版本管理」提交审核 → 发布。

**App 端（Android / iOS）**
1. 已加入 `@dcloudio/uni-app-plus` 依赖与 `dev:app` / `build:app` 脚本。PowerShell 执行：
   ```powershell
   $env:VITE_API_BASE = 'https://api.your-domain.com'
   npm run build:app
   ```
   产物在 `dist/build/app`。
2. 安装 HBuilderX 并登录 DCloud 账号 → 文件 → 导入 → 选择 `dist/build/app`（命令行构建产物）→ 可「运行到手机或模拟器」调试。
3. 正式 App 需在 `src/manifest.json` 的顶层 `appid` 填入 DCloud AppID（当前为空，和微信小程序 AppID 不是同一个）；用 HBuilderX 的 manifest 可视化配置补应用图标、版本号、Android 包名/签名，并在 App 模块配置中确认 Camera / Barcode（相机、扫码）模块；iOS 还要填写相机用途描述。
4. HBuilderX →「发行 → 原生 App-云打包」：Android 可用公共测试证书出测试 APK（正式发布用自有 keystore）；iOS 需要 Apple 开发者证书（.p12）与描述文件 / App Store Connect。安装到手机后首次扫码会弹出相机权限，请允许。
5. 小程序与 App 的上传、审核、签名依赖你的微信 AppID / DCloud / Apple 账号，无法在无账号情况下自动完成；`VITE_API_BASE` 变化后记得重新构建。


### 手机 / 局域网访问

`npm run dev` 启动后终端会自动打印「校园圈 · 手机 / 局域网访问」提示框，列出本机真实网卡的手机访问地址（如 `http://172.27.221.39:5181`）：由 `vite.config.js` 的 `lanInfoPlugin` 在 Vite 监听就绪时读取 `os.networkInterfaces()` 生成（跳过 WSL / Hyper-V / VMware 等虚拟网卡与 169.254 链接本地地址），端口取实际监听端口，并提示接口自动指向同 IP 的 3100。

`vite.config.js` 已设置 `server.host: true`（监听所有网卡：5181）。手机与电脑连同一 Wi-Fi 后，浏览器打开 `http://<电脑IP>:5181` 即可；手机地址以 `npm run dev` 终端提示框为准。若手机打不开，需允许 Windows 防火墙放行 node 的 5181 入站与 java 的 3100 入站（管理员 PowerShell：`New-NetFirewallRule -DisplayName "校园圈 5181/3100" -Direction Inbound -Protocol TCP -LocalPort 5181,3100 -Action Allow -Profile Private`）。

## 五、演示账号（密码均 `123456`）

| 角色 | 账号 | 姓名 |
| --- | --- | --- |
| 学生 | `20240101` | 林晓雨（另有 20240102–20240121 共 20 名学生） |
| 教师 | `teacher` | 陈思远 |
| 管理员 | `admin` | 管理员 |

## 六、关键实现说明

### 1. 请求封装与登录态

`utils/request.js` 统一拼接 baseURL、注入 `Authorization: Bearer <token>`、区分 401/403/超时：
401 清空缓存、广播 `campus:logout` 事件并 `reLaunch` 登录页；登录/注册请求传 `redirectOn401: false`，
避免「密码错误」被当成登录过期。登录态存于本地缓存 `campus_auth`（token + user），刷新页面不丢。

### 2. 状态管理（Pinia）

- `auth`：token、user（role / points / avatarColor），`restore / login / register / fetchMe / updateProfile / logout`；
- `feed`：动态列表 + 分页 + 话题 + 排序，点赞走**局部更新**（只改对应卡片的 liked / likeCount，不重拉列表）；
- `activity`：活动列表与筛选、详情、报名/取消、**删除未截止活动（removeActivity，同步清理本地列表/我的报名缓存）**、**点赞/收藏（toggleLike/toggleFavorite，同步详情与列表缓存）**、签到、补签（applyMakeup / fetchMakeupRequests / reviewMakeup）、评价；`fetchMyActivities()` 走 `/api/my/activities`（我报名的 + 我发布的统一列表，含角色/阶段/签到评价/补签状态）；
- `message`：私信会话、系统通知、两类未读数；WebSocket 实时事件接入（`utils/socket.js`：心跳、断线重连、事件订阅/分发）；收到 `message` / 重连 `connected` 事件时总是刷新会话列表（空列表也刷新，避免「还没有私信」时收到第一条私信只增加未读角标却看不到会话）；`fetchConversations` 用 `conversationsSeq` 丢弃过期响应，防止并发拉取把新会话覆盖回旧列表；「我的」页「未读消息」直接读取本 store 的 `unreadMessages + unreadNotifications`，随 WebSocket 实时增减；点击进入消息页（私信+系统通知两个 tab）。
- `ui`：tabBar 红点（消息 Tab index=3）、全局 toast / confirm。

### 3. 组件与跨端适配

- 组件全部放在 `components/组件名/组件名.vue`，由 easycom 自动注册，页面无需 import；
- 图标、弹层、加载更多使用自研 `so-icon / so-popup / so-load-more`：
  开发用的 uni-app alpha 版编译器未预处理 node_modules 中的条件编译，`uni-icons`、`uni-popup`
  在小程序端会报 `weex is not defined`、`windowWidth 重复声明`，因此改为不依赖条件编译的自研实现，
  源码中也不使用 `#ifdef`，平台差异用 `uni.getSystemInfoSync().uniPlatform` 运行时判断。

### 4. 动态 UI

骨架屏、空状态、下拉刷新、上拉加载、点赞/收藏即时反馈、底部评论输入栏与回复提示条、图片全屏预览、
tabBar 未读红点与已读联动、通知类型与角色菜单的动态渲染。

## 七、与后端联调约定

- 接口以 `campus-server/API.md` 为准；统一前缀 `/api`，成功直接返回数据（分页为 `{ list, total, page, pageSize }`），
  失败返回 `{ code, message }`；
- 图片返回相对路径 `/uploads/xxx.jpg`，`format.js` 的 `imageUrl()` 负责拼接（便于换域名部署）；
- 未登录访问受保护接口返回 401；学生访问 `/api/admin/**` 返回 403；
- 动态发布后为 `pending`，需管理员审核通过才出现在广场；被禁用账号登录返回 403；
- 实时推送：登录后连接 `ws://<当前主机>:3100/ws?token=<JWT>`（H5 按 `BASE_URL` 自动推导，局域网/手机访问同样适用），监听 `connected / message / notification / unread` 事件；25 秒心跳、断线指数退避重连；聊天页已移除 6 秒轮询，进入页面/重连时用现有 REST 拉取补漏。

## 八、响应式布局（手机端 / 电脑端）

- 设计基准仍是 750rpx 移动端（< 960px 保持原单栏布局不变）；`App.vue` 的全局 `@media screen and (min-width: 960px)` 是桌面端规则；
- 桌面端版心居中：默认 1120px、首页 1200px、活动列表 1120px、活动/动态详情与消息 900px、登录 780px、表单 640～780px、管理页 1000px；
- 首页 `.home-layout` 在桌面端为「左：信息流 / 右：近期活动 360px」两栏（DOM 中侧栏在前，手机端 `display:block` 仍是原顺序）；活动列表 `.activity-grid` 在桌面端为两列卡片，封面按原图 750×420 比例显示（`aspect-ratio: 750 / 420`）；
- 桌面端图片框保持原图比例：活动卡片/活动详情封面 `750 / 420`；首页 Banner `750 / 330` 且限宽 820px 居中；动态 `image-grid` 方图 `1 / 1`（单图 340px、两图 240px 宽）；发布页缩略图 1:1；「我的活动」封面缩略图同步 750:420；
- 桌面端 tabBar 收拢为居中 760px 导航坞；活动详情/动态详情的固定底栏、底部 `so-popup` 弹层、详情页版心同宽对齐；
- 验证脚本 `_probe2/p24_responsive.mjs`：1440×960、1024×768、390×844 三档视口共 16 项断言；截图见 `_shots/final/resp-*.png`。

## 九、构建验证

| 项目 | 结果 |
| --- | --- |
| `npm run build:h5` | 成功 |
| `npm run build:mp-weixin` | 成功（28 个页面均生成 wxml，可导入微信开发者工具） |
| `npm run build:app` | 成功（dist/build/app，可导入 HBuilderX 运行 / 云打包） |
| Chrome 无头端到端（390×844） | 18/18 交互断言通过，控制台 0 未处理异常 |
| 活动删除专项（390×844） | 14/14 通过（管理页删除、详情页删除、不可删除提示、学生端 404、级联清理与通知） |
| 活动点赞专项（390×844） | 6/6 通过（详情点赞/取消、数量与接口一致、列表卡片点赞数、底栏布局） |
| WebSocket 实时推送专项（双浏览器） | 12/12 通过（私聊实时无刷新、通知实时与红点、静置无轮询、无重复、无控制台错误） |
| 响应式布局专项（1440 / 1024 / 390） | 16/16 通过（桌面版心、首页两栏、活动两列、底栏对齐、tabBar 导航坞、手机端单栏无回归） |
| 我的活动 / 二维码签到专项（1440 + 390） | 27/27 通过（四筛选、角色、按钮状态、取消/签到/评价、签到情况弹窗、扫码链接签到） |
| 二维码签到页拍照识别专项（H5） | 14/14 通过（二维码活动页无输入框；文件选择拍照/相册 + jsQR 解码；其他活动二维码/非二维码图片拦截；自动签到；签到成功后刷新仍显示成功；链接直开确认；签到码页回归） |
| 我的动态 / 登录失效回归（1440） | 5/5 通过（我的动态列表按分页对象读取并打开详情；失效 token 清空登录态稳定回登录页，可重新登录） |
| 我的页未读消息实时联动（1440，双账号） | 9/9 通过（初始 0；WS 私信未读 0→1；WS 通知未读 1→2；通知已读→1；私信已读→0；刷新仍为 0；点击进入消息页） |
| 首页搜索用户专项（1440 + 390） | 11/11 通过（搜索页提示、姓名/学号/学院搜索、相关用户结果、主页跳转、无结果/清空恢复、手机不溢出） |
| 多对多联动专项 | 15/15 通过（活动表单多选分类、详情多分类、按非首个分类筛选；动态表单多选话题、卡片多话题、话题页按第二话题筛选；关联表写入） |
| 黑名单专项（1440） | 23/23 通过（主页加入黑名单、动态列表/搜索/详情/首页隐藏、被拉黑方无法发起/发送私信、管理页移出后恢复） |
| 补签流程专项（1440 + 390，真实文件上传） | 30/30 通过（橙色待补签、理由/图片必填、审核通过/拒绝、已补签可评价、未参与不可重提、签到统计） |
| 消息列表实时刷新专项 | 8/8 通过（空消息页收到第一条私信自动出现对应用户会话、摘要与未读数更新、历史消息可见、已读后未读角标消失） |
| 活动推荐角色过滤专项 | 9/9 通过（教师/管理员消息页系统通知无「活动推荐」，学生仍有；管理员广播「活动推荐」给 teacher/admin 返回 count=0） |


## 二维码签到（H5 拍照识别）

- 二维码类型活动的签到页不显示签到码输入框；H5 通过原生 `<input type="file" accept="image/*" capture="environment">` 调起手机相机拍照或相册选图（通过 H5 运行时检测，不影响小程序/App）。
- 图片缩放到最长边 1200px 后用 `jsQR` 本地解码，不依赖网络/HTTPS，无需 App 或微信；解码结果继续走现有 `parseScanResult` / `handleScanResult`（校验活动 id 与签到码后自动调用 `POST /api/checkin`）。
- 微信小程序 / App 保留 `uni.scanCode` 扫一扫；链接直开（系统相机/微信扫码）仍然是没有输入框的确认签到流程。
- 识别失败会提示“未识别到二维码…”或“这不是本活动的签到二维码”，页面停留在原地可重新选择图片。
