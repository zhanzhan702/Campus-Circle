# 交接文件：用 uni-app 实现《前端全栈开发技术》期末项目

> 交接对象：另一个会话（不共享本会话上下文，请只依赖本文件与磁盘上的文件）
> 交接时间：2026-11-20
> 交接人：上一个会话（已完成「排序算法可视化系统」的 Java 课项目，本文件把可复用的资产与要求整理给你）

---

## 0. 一句话任务

用 **uni-app（Vue 3）** 做一个可运行的移动端/小程序（Web）项目，满足
`D:\Code\vite\期末项目考核\《前端全栈开发技术》期末考试项目及要求.doc` 的 100 分评分点，
并产出项目报告 + 源码 + 演示视频，按目录模板打包。

**不要从零搭工程**：`D:\Code\vite\Experiment6` 与 `Experiment7` 就是本课程前几次实验的
可运行 uni-app 工程（同一位老师的课），直接复制改造最快。

---

## 1. 课程硬要求（原文要点）

- **技术栈**：uni-app（Vue.js）框架，自选题目，完成移动 APP 或小程序（Web）主要功能；
  **后端部分可使用模拟数据**（注意：是"可以使用"，不是"必须用模拟"）。
- **提交**：第 15 周前，项目报告 + 项目代码压缩包；连同项目演示视频按目录模板存放，打包上传学习通。
- **还需**：`闽江学院…教师批阅记录（诚信承诺书）.docx` —— 打印纸质、手写签字后提交（电子版不收）。

### 评分表（100 分）

| 评分点 | 分值 | 要求 |
| --- | --- | --- |
| 文档（项目报告） | 30 | 按模板四章写，规范、有截图 |
| UI 元素使用、页面数量及工作量 | 15 | 页面多、组件丰富、界面完整 |
| 采用数据库技术实现后端交互 | 10 | 真实连数据库加分，模拟数据只是保底 |
| 使用状态管理技术 | 10 | Pinia / Vuex，集中管理登录态与业务数据 |
| 动态 UI 元素（如徽标、动画） | 10 | 徽标 badge、动画过渡、加载骨架等 |
| 扩展功能（自选） | 10 | 微信分享 / 地图地址定位 等 |
| 扩展功能（必选） | 10 | 登录验证 或 第三方登录 |
| 创新和创意 | 5 | 有想法即可 |

**扣分项**：程序运行报错严重性 5–20 分；直接用原生微信小程序开发扣 10 分（必须 uni-app）；抄袭 0 分。

### 提交目录模板（解压 `课程大作业上交（目录模板）.zip` 得到）

```
课程大作业上交（目录模板）/
├── 1项目总结报告/
├── 2项目源码/
└── 3项目演示视频/
```

### 项目报告模板（`课程大作业总结报告（模板）.docx`）章节

```
封面：题目 / 姓名 / 学号 / 班级 / 指导教师 / 完成时间
目录
一 需求分析                     [描述项目需要实现的功能]
二 WEB前端总体设计              [开发环境及使用技术描述]
                                [后端服务器模拟数据说明]
                                [页面结构图及说明]
                                [全局布局样式及风格说明]
三 WEB前端详细设计和实现
  3.1 主要配置文件及说明
  3.2 各个页面组件              [功能说明，关键代码和样式，组件内外部通信说明]
  3.3 子组件                    [功能说明，关键代码和样式]
四 运行测试
  4.1 各个功能模块              [功能说明，运行截图]
```

---

## 2. 可用资产（都在本机，别重复造）

### 2.1 课程现成工程（最重要）

| 路径 | 内容 | 关键信息 |
| --- | --- | --- |
| `D:\Code\vite\Experiment6` | uni-app 3.0 + Vue 3.4 + Vite 5 + uni-ui 的**纯前端**工程（多模块资讯 App，3 个页面） | CLI 方式创建，结构与 HBuilderX 模板一致；H5 端口 **5177**；`src/common/mock` 有模拟数据层；README 记录了运行方式与踩坑 |
| `D:\Code\vite\Experiment7\my-uni-goods` | uni-app 前端（商品查询，1 个页面） | H5 端口 **5178** |
| `D:\Code\vite\Experiment7\my-express` | **Express + mysql2 + cors** 后端（端口 **3000**） | `app.js` 有完整中间件顺序；`routes/goods.js`、`sql/{init.sql,db.js,db.config.js}` |
| `D:\Code\vite\Experiment7\README.md` | 前后端联调说明 | 数据库 `my_express` 库 / `goods` 表；`npm start` + `npm run dev:h5` |

两套工程依赖版本（必须保持一致，改版本会白屏）：

```json
"@dcloudio/uni-app": "3.0.0-alpha-5030620261112001",
"@dcloudio/uni-h5": "3.0.0-alpha-5030620261112001",
"@dcloudio/uni-mp-weixin": "3.0.0-alpha-5030620261112001",
"vue": "3.4.21",
"vite": "5.2.8",
"@dcloudio/uni-ui": "^1.5.12"
```

### 2.2 已完成的「排序算法可视化系统」（可复用后端与数据库）

| 项 | 值 |
| --- | --- |
| 仓库 | `D:\Code\SortingAlgorithmVisualizationSystem\SortingAlgorithmVisualizationSystem` |
| 后端 | Spring Boot 4.0.6 + MyBatis-Plus + MySQL 8，端口 **8080**，可执行 jar `target\visualization-backend-1.0.0.jar` |
| 数据库 | `sorting_visualization`，7 张表 + 2 视图 + 2 触发器 + 2 存储过程，`root` / `fuzhanpeng602` |
| 鉴权 | JWT（HS256，24h），`/api/**` 默认需要 `Authorization: Bearer <token>` |
| 前端（现状） | Vue 3 + Vite 5 + Pinia + Vue Router（**Web 版，不是 uni-app**） |
| 账号 | admin/admin123、teacher/teacher123、student/student123、stu/stu123（stu 有 13 条历史实验） |

可用接口（已实测）：

```
POST /api/auth/login          {username,password} -> {success,token,userId,role,expiresIn}
GET  /api/auth/me             从令牌解析身份
GET  /api/algorithms          六种算法元数据与伪代码（公开）
GET  /api/page/experiments    ?userId=&page=&size=  分页（学生恒查本人）
GET  /api/page/performance    ?userId=&page=&size=
GET  /api/history/experiments/{id}/steps   步骤快照（回放用）
GET  /api/admin/stats|ranking|activity     教师/管理员
GET  /api/admin/report        ?userId=     存储过程三结果集
WS   ws://localhost:8080/websocket?token=<JWT>   实时步骤推送
```

### 2.3 其他材料

- `D:\Code\vite\期末项目考核\系统功能备选.md`：老师给的 7 个备选题目（二手书、选课、社团、失物招领、互助、订餐、学术资源），若不想复用排序系统可从里面挑。
- 已完成的四份报告**已转成 markdown**，直接读：`D:\Code\vite\期末项目考核\参考文档（md）\`
  （`02_需求分析说明书.md`、`03_详细设计说明书.md`、`04_测试报告.md`、`05_用户手册.md` + `images/`），
  该目录的 `README.md` 里有一张「前端课报告章节 ← 参考文档」的映射表，照着写不会跑偏。
  原始 docx 在 `D:\Code\SortingAlgorithmVisualizationSystem\SortingAlgorithmVisualizationSystem\docs\`。

---

## 3. 两条路线，先选一条再动手

### 路线 A（推荐）：uni-app 客户端 + 复用现有 Spring Boot 后端

- 题材：**「排序算法可视化」移动端**（与 Java 课同一个系统，但本课程只看前端工程）。
- 页面：登录、首页（可视化演示）、性能对比、实验历史、统计、我的、关于（7 个）。
- 数据库交互：直接调 `/api/page/*`、`/api/history/*`，真实 MySQL，**10 分稳拿**。
- 登录验证：调 `/api/auth/login` 拿 JWT，存 Pinia + 本地存储，**10 分稳拿**。
- 工作量：只需写 uni-app 页面 + store + 组件，后端零改动。

优点：后端、DB、鉴权都现成，最容易拿满 DB 与登录两项；缺点：与 Java 课项目同题材，
若担心"一稿多投"，可换素材域（见路线 B）但保留同样的技术做法。

### 路线 B：uni-app + Express + MySQL（照 Experiment7 改）

- 从 `my-express` 复制一套 Express 服务，把 `goods` 表换成你自选题目的表（如二手书、失物招领）。
- 优点：题材全新、独立性强；缺点：要自己写接口、建表、造数据，工作量比 A 大 1–2 天。

> 无论哪条路线，**报告 30 分 + UI 15 分 + 状态管理 10 分 + 动态 UI 10 分 + 两个扩展 20 分
> + 创新 5 分**是同一套做法，见下节。

---

## 4. 评分点落地清单（照这个逐条打勾）

| # | 评分点 | 分值 | 具体做法 | 证据（报告里放什么） |
| --- | --- | --- | --- | --- |
| 1 | 文档 | 30 | 严格按模板四章，配 8–12 张运行截图 | 报告正文 |
| 2 | UI/页面数/工作量 | 15 | ≥7 个页面 + ≥6 个子组件；用 uni-ui（uni-card/uni-list/uni-badge/uni-popup） | 页面结构图 + 各页面截图 |
| 3 | 数据库后端交互 | 10 | uni.request 调真实后端；列表分页、条件查询、数据写入 | 接口清单 + 请求/响应截图 + 表结构 |
| 4 | 状态管理 | 10 | **Pinia**：`stores/auth.js`、`stores/algorithm.js`、`stores/history.js`、`stores/ui.js` | store 代码截图 + "登录态跨页面共享"说明 |
| 5 | 动态 UI | 10 | 顶部**徽标**（未读/在线数）、列表**骨架屏**、柱状图**过渡动画**、按钮涟漪、tab 切换动效 | 动图/多帧截图 |
| 6 | 扩展（自选） | 10 | 二选一：**微信分享**（`onShareAppMessage` + `uni.share`）或 **地图定位**（`uni.getLocation` + `<map>` 显示实验地点） | 分享菜单/地图截图 |
| 7 | 扩展（必选） | 10 | **登录验证**：JWT 登录 + 路由守卫（未登录跳登录页）+ 401 自动登出 | 登录页 + 拦截器代码 |
| 8 | 创新 | 5 | 例如：算法步骤**回放**（拖动进度条重放排序过程）、深色模式、算法对比雷达图 | 特色功能截图 |

---

## 5. 从 Experiment6 复制骨架（命令级）

```powershell
# 1) 复制骨架（不要带 node_modules，省时间；也可以直接复制整个目录再删 node_modules）
Copy-Item 'D:\Code\vite\Experiment6' 'D:\Code\vite\期末项目考核\sorting-uni' -Recurse
Remove-Item 'D:\Code\vite\期末项目考核\sorting-uni\node_modules' -Recurse -Force
Remove-Item 'D:\Code\vite\期末项目考核\sorting-uni\dist' -Recurse -Force

# 2) 装依赖
cd 'D:\Code\vite\期末项目考核\sorting-uni'
npm install
npm install pinia            # 状态管理评分点

# 3) 起 H5（端口在 vite.config.js 里，Experiment6 是 5177，改成本项目自己的）
npm run dev:h5
```

需要改的文件：

| 文件 | 改什么 |
| --- | --- |
| `src/pages.json` | 注册全部页面（登录/首页/性能/历史/统计/我的），配置 tabBar（首页、历史、我的）与下拉刷新 |
| `src/manifest.json` | 应用名称、`appid`（H5 可留空；小程序用测试号）、允许的接口域名 |
| `src/main.js` | `app.use(createPinia())` |
| `vite.config.js` | H5 端口（如 5179，避开 5177/5178） |
| 新建 `src/utils/request.js` | 封装 `uni.request`：拼 baseURL、注入 `Authorization`、401 清 token 跳登录 |
| 新建 `src/stores/*.js` | auth / algorithm / history / ui 四个 store |

`request.js` 参考写法（关键点：uni.request 的 success 不会因 4xx 抛错，要手动判 statusCode）：

```js
const BASE = 'http://localhost:8080'
export function request({ url, method = 'GET', data, auth = true }) {
  return new Promise((resolve, reject) => {
    uni.request({
      url: BASE + url,
      method, data,
      header: auth && uni.getStorageSync('token')
        ? { Authorization: 'Bearer ' + uni.getStorageSync('token') }
        : {},
      success: (res) => {
        if (res.statusCode === 401) {
          uni.removeStorageSync('token'); uni.reLaunch({ url: '/pages/login/login' })
          reject(new Error('登录已过期')); return
        }
        if (res.statusCode >= 200 && res.statusCode < 300) resolve(res.data)
        else reject(new Error(res.data?.message || '请求失败'))
      },
      fail: reject
    })
  })
}
```

---

## 6. 报告四章怎么写（30 分）

| 章节 | 写什么 | 素材从哪来 |
| --- | --- | --- |
| 一 需求分析 | 项目背景、角色（学生/教师）、功能清单（用表格列 6–8 条）、非功能要求 | 照 `交付包\docs\02_需求分析说明书.docx` 的结构压缩成 1–2 页 |
| 二 WEB前端总体设计 | ①开发环境：uni-app 3.0 / Vue 3.4 / Vite 5 / HBuilderX 或 CLI / Node 24 ②后端说明：**写真实后端**（Spring Boot + MySQL 7 表）或 Express + MySQL ③**页面结构图**（画树状图，pages 目录结构）④全局布局与配色（主色、卡片圆角、tabor 样式） | 页面结构图可用 text/mermaid 或直接截图；配色写进 `uni.scss` |
| 三 详细设计和实现 | 3.1 `pages.json`/`manifest.json`/`vite.config.js`/`request.js` 逐条说明；3.2 每个页面：功能、关键代码（贴 10–20 行）、关键样式、组件通信（props/emit/pinia）；3.3 子组件（如算法柱状图、步骤卡片、徽标） | 直接贴工程里的代码片段 |
| 四 运行测试 | 每个功能模块：操作步骤 + 运行截图 + 结果 | H5 跑起来逐页截图；`npm run build:mp-weixin` 再截一张微信开发者工具图（体现多端） |

> 报告里务必写一句"后端数据来自 MySQL 真实库（7 张表）"，这直接对应 10 分的数据库交互项。

---

## 7. 运行与联调

```powershell
# 后端（路线 A）
cd 'D:\Code\SortingAlgorithmVisualizationSystem\SortingAlgorithmVisualizationSystem'
java -jar target\visualization-backend-1.0.0.jar      # 8080，需 MySQL 已启动

# 前端（路线 A）
cd 'D:\Code\vite\期末项目考核\sorting-uni'
npm run dev:h5                                        # 浏览器访问提示的地址

# 小程序（体现多端，可选但加分）
npm run build:mp-weixin
# 微信开发者工具导入 dist\build\mp-weixin，详情→本地设置→勾选"不校验合法域名"
```

---

## 8. 坑（都是踩过的）

1. **8080 常被别的程序占用**：`Get-NetTCPConnection -LocalPort 8080` 查一下，必要时换端口（同时改 `request.js` 的 BASE）。
2. **uni-app 依赖版本必须锁死**：`@dcloudio/*` 与 `vue`/`vite` 版本不匹配会白屏，照抄 Experiment6 的 `package.json`。
3. **H5 跨域**：Spring 后端已有 `CorsFilter`（允许 `*`），Express 用 `cors` 中间件；若换后端记得加。
4. **小程序不能访问 localhost**：真机预览要用局域网 IP，并在开发者工具里关掉域名校验。
5. **Pinia 在 uni-app 里**：`main.js` 里 `app.use(createPinia())`，页面里 `import { useAuthStore } from '@/stores/auth'`，不要用 Vuex 的 `$store` 写法。
6. **不要直接用微信小程序原生开发**（扣 10 分），必须 uni-app 工程（`pages.json`/`manifest.json` 是标志）。
7. **报告截图要清晰**：H5 端用浏览器 F12 的设备模拟（iPhone 尺寸）截图，比拉伸的桌面截图好看。

---

## 9. 建议排期（今天 11-20，第 15 周前）

| 顺序 | 事项 | 预估 |
| --- | --- | --- |
| 1 | 复制 Experiment6 骨架、装 pinia、改 pages.json/manifest、起 H5 | 1 小时 |
| 2 | 登录页 + auth store + request 封装 + 路由守卫（拿必选 10 分） | 2 小时 |
| 3 | 首页可视化（接 WebSocket 或轮询 steps）+ 柱状图组件 + 动画（动态 UI 10 分） | 3 小时 |
| 4 | 历史页（分页列表）+ 详情/回放（数据库交互 10 分） | 2 小时 |
| 5 | 统计页（图表）+ 我的页（登录态、退出）+ 徽标 | 2 小时 |
| 6 | 扩展自选：微信分享或地图定位（10 分） | 1–2 小时 |
| 7 | 截图 + 写报告四章 | 3 小时 |
| 8 | 录演示视频（2–3 分钟）+ 按目录模板打包 | 1 小时 |

---

## 10. 验收自检（交之前逐条打勾）

- [ ] `npm run dev:h5` 能起，无控制台报错（扣分项：运行报错 5–20 分）
- [ ] ≥7 个页面，tabBar 正常切换
- [ ] 登录 → 拿到 token → 刷新页面仍保持登录（Pinia + storage）
- [ ] 未登录访问受保护页自动跳登录
- [ ] 历史列表来自真实接口，能翻页
- [ ] 至少 2 处动态元素：徽标 + 动画/骨架屏
- [ ] 扩展自选已实现（分享或定位）
- [ ] `npm run build:mp-weixin` 通过（体现 uni-app 多端）
- [ ] 报告四章齐全、有截图、有页面结构图
- [ ] 按 `课程大作业上交（目录模板）` 打包：`1项目总结报告/`、`2项目源码/`、`3项目演示视频/`
- [ ] 诚信承诺书打印、手写签字

---

## 11. 与你（接手会话）的协作方式

- 本文件所在目录还有：要求 doc、目录模板 zip、报告模板 docx、`系统功能备选.md`，都可直接读。
- 需要看"已完成项目"的文档写法时，去
  `D:\Code\SortingAlgorithmVisualizationSystem\SortingAlgorithmVisualizationSystem\docs\`（四份 docx）。
- 若决定走路线 A，**不要改后端**（它已交付并推送），只在 `D:\Code\vite\期末项目考核\sorting-uni` 里写前端。
- 做完了在 `D:\Code\vite\期末项目考核\` 下产出：`sorting-uni\`（工程）、`项目报告.docx`、`演示视频.mp4`、打包 zip。
