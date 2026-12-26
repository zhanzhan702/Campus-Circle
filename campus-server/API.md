# 校园圈（校园信息与活动交互平台）后端接口契约

> 本文件是前端（uni-app 工程 `campus-community-uni`）与后端（Spring Boot 工程 `campus-server`）之间的接口契约，
> 后端实现必须严格按本文件返回；前端也已按本文件开发，**字段名不可更改**。

## 0. 通用约定

- 基础地址：`http://localhost:3100`，所有接口以 `/api` 开头
- 鉴权：请求头 `Authorization: Bearer <jwt>`（登录/注册接口除外）
- 成功响应：`HTTP 200`，body 直接返回数据（对象或数组），不额外包一层
- 失败响应：HTTP 4xx/5xx，body 为 `{ "code": 401, "message": "错误提示" }`
- 时间格式：`yyyy-MM-dd HH:mm:ss` 字符串
- 图片地址：以 `/uploads/` 开头的相对路径，前端拼上 `http://localhost:3100`
- 分页响应：`{ "list": [...], "total": 36, "page": 1, "pageSize": 10 }`

## 1. 用户与鉴权 `/api/auth`

| 方法 | 路径 | 说明 | 请求体/参数 | 响应 |
| --- | --- | --- | --- | --- |
| POST | `/api/auth/login` | 登录 | `{account, password}` | `{token, user}` |
| POST | `/api/auth/register` | 注册（学生/教师） | `{account, name, password, role, college, className}` | `{token, user}` |
| GET | `/api/auth/me` | 当前用户 | - | `user` |
| PUT | `/api/auth/profile` | 修改资料 | `{name, bio, college, className, avatarColor}` | `user` |

`user` 字段：`{id, account, name, role, college, className, bio, avatarColor, points, status}`，
`role` 取 `student/teacher/admin`。

## 2. 动态 `/api/posts`

| 方法 | 路径 | 说明 | 参数 |
| --- | --- | --- | --- |
| GET | `/api/posts` | 动态列表（`topic` 按 `post_topics` 匹配任一关联话题） | `page,pageSize,topic,keyword,type,sort(latest/hot),userId,status` |
| GET | `/api/posts/{id}` | 动态详情（浏览 +1） | - |
| POST | `/api/posts` | 发布动态（学生默认待审核） | `{content, images:[], topicIds:[1,2], type}`；`topicIds` 可多选；旧客户端可继续传 `topic` 单话题名称（自动查找/创建话题） |
| POST | `/api/posts/{id}/like` | 点赞/取消 | - → `{liked, likeCount}` |
| POST | `/api/posts/{id}/favorite` | 收藏/取消 | - → `{favorited, favoriteCount}` |
| GET | `/api/posts/{id}/comments` | 评论列表 | - |
| POST | `/api/posts/{id}/comments` | 发表评论/回复 | `{content, parentId}` |
| POST | `/api/comments/{id}/like` | 评论点赞/取消 | - → `{liked, likeCount}` |
| GET | `/api/topics` | 话题列表（按 `post_topics` 聚合 approved 动态数） | - → `[{id, name, postCount}]` |

`post` 字段：
```json
{
  "id": 1, "content": "今天在图书馆……", "images": ["/uploads/post-02.jpg"],
  "topic": "学习打卡", "topics": [{"id": 2, "name": "学习打卡"}], "type": "normal", "status": "approved",
  "likeCount": 18, "commentCount": 3, "favoriteCount": 2, "viewCount": 320,
  "createTime": "2026-12-04 09:12:00", "liked": false, "favorited": false,
  "isMine": false,
  "user": {"id": 2, "name": "张浩然", "avatarColor": "#2f6fed", "college": "计算机与大数据学院", "className": "计算机科学与技术2401"}
}
```
`type` 取 `normal/help/lost`；`status` 取 `pending/approved/rejected/hidden`。
`topics` 是多对多话题数组（`post_topics`）；旧字段 `topic` 保留为兼容镜像（首话题）。`GET /api/posts?topic=xxx` 通过关联表匹配任一关联话题。
列表默认只返回 `status=approved` 的动态（`/api/posts?status=pending` 只有管理员可用）。

`comment` 字段：`{id, content, likeCount, liked, isMine, parentId, replyTo:{id,name}|null, createTime, user:{id,name,avatarColor}}`。

## 3. 活动 `/api/activities`

| 方法 | 路径 | 说明 | 参数 |
| --- | --- | --- | --- |
| GET | `/api/activities` | 活动列表 | `page,pageSize,category,status,keyword,mine` |
| GET | `/api/activities/{id}` | 活动详情 | - |
| POST | `/api/activities` | 发布活动（教师/管理员） | `{title, cover, content, categoryIds:[1,2], location, startTime, endTime, signupDeadline, maxParticipants, points, needSignin, signinCode, signinType}`；`categoryIds` 可多选；旧客户端可继续传 `category` 单分类；`signinType` 取 `code`（签到码）/`qr`（二维码），默认 `code` |
| GET | `/api/activity-categories` | 活动分类字典（发布/筛选） | - → `[{id, name}]` |
| POST | `/api/activities/{id}/enroll` | 报名 | `{remark}` |
| DELETE | `/api/activities/{id}` | 删除活动（创建教师/管理员；报名未截止且未结束） | - → `{success, id, notified}` |
| DELETE | `/api/activities/{id}/enroll` | 取消报名（仅报名截止前） | - |
| POST | `/api/activities/{id}/checkin` | 签到（仅活动开始~结束窗口内） | `{code}` |
| POST | `/api/activities/{id}/makeup` | 申请补签（活动结束后、已报名未签到，提交理由+到场图片） | `{reason, image}` |
| GET | `/api/activities/{id}/makeup-requests` | 负责人查看补签申请（待审核排前） | - |
| POST | `/api/activities/{id}/makeup-requests/{enrollmentId}/review` | 负责人审核补签（通过/拒绝） | `{action:"approve"|"reject"}` |
| GET | `/api/activities/{id}/participants` | 报名名单（教师/管理员） | - |
| GET | `/api/activities/{id}/statistics` | 签到统计（教师/管理员） | - |
| POST | `/api/activities/{id}/evaluate` | 评价（仅已签到学生，且活动结束后） | `{score, content}` |
| GET | `/api/activities/{id}/evaluations` | 评价列表 | - |
| POST | `/api/activities/{id}/like` | 点赞 / 取消点赞（登录用户） | - → `{liked, likeCount}` |

`activity` 字段：
```json
{
  "id": 1, "title": "迎新志愿者招募", "cover": "/uploads/cover-01.jpg",
  "intro": "一句话简介", "content": "详情正文", "category": "志愿服务", "categories": [{"id": 2, "name": "志愿服务"}],
  "location": "校本部南门", "publisher": "共青团闽江学院委员会", "organizer": "青年志愿者协会",
  "guideName": "陈思远", "level": "school",
  "startTime": "2026-12-06 08:00:00", "endTime": "2026-12-06 17:00:00",
  "signupDeadline": "2026-12-05 20:00:00", "maxParticipants": 60,
  "points": 15, "needSignin": true, "signinCode": "202601", "signinType": "code", "status": "published",
  "viewCount": 120, "signupCount": 20, "likeCount": 3, "images": ["/uploads/cover-01.jpg"],
  "displayStatus": "signup", "liked": false, "enrolled": false, "favorited": false, "evaluated": false,
  "enrollment": null, "creator": {"id": 21, "name": "陈思远"}
}
```
`displayStatus` 取 `signup`（报名中）/ `ongoing`（进行中）/ `finished`（已结束）/ `closed`（报名截止）。
`categories` 是多对多活动分类数组（`activity_category_rel`）；旧字段 `category` 保留为兼容镜像（首分类）。`GET /api/activities?category=xxx` 通过关联表匹配任一关联分类。
列表项可省略 `content/images/enrollment`。

报名记录 `enrollment`：`{id, activityId, status, remark, signinTime, createTime, makeupStatus, makeupReason, makeupImage, makeupTime, makeupReviewTime}`，状态 `enrolled/cancelled/checked_in`；`makeupStatus` 为 `null/pending/approved/rejected`。
报名表单一律走 `POST /enroll`，成功后生成通知；签到成功后按活动 `points` 给用户加积分并写通知。
**补签规则**：活动结束（`now > endTime`）后，已报名但未签到的学生可提交补签申请 `{reason, image}`（理由≤200字、到场图片必填，图片为上传后 `/uploads/...` 地址）。同一报名仅允许一份补签申请：提交后 `makeupStatus=pending`（显示「补签审核中」）；负责人 `approve` → `approved`，同时 `enrollment.status=checked_in`（按已签到处理：可评价、计入签到统计、发放活动积分并通知）；`reject` → `rejected`（`status` 仍为 enrolled，显示「未参与」，不能再次申请）。从未申请过且活动已结束未签到的报名 `makeupStatus=null`，前端按钮显示橙色「待补签」。
**签到 / 评价时间规则**：签到窗口 = `startTime ~ endTime`（未开始或已结束返回 400）；取消报名只能在 `signupDeadline` 之前（截止后返回 400「报名已截止，无法取消报名」）；评价在活动结束后（`now >= endTime`）才开放，且要求已签到。
**签到方式**：`signinType=code` 使用 4 位签到码；`signinType=qr` 的二维码内容为 `http(s)://<host>/#/pages/activity/signin?id=<activityId>&code=<signinCode>`（学生签到页不显示签到码输入框：H5 浏览器用「拍照识别二维码」调起相机拍照 / 相册选图，`jsQR` 本地解码，无需 HTTPS/App/微信；微信小程序 / App 点击「扫一扫签到」调用 `uni.scanCode`；也支持手机系统相机 / 微信扫一扫直接打开链接，页面显示「已识别签到二维码」与确认签到按钮，后台自动带入签到码）。两种方式都调用同一个 `POST /checkin {code}` 校验。
点赞复用 likes 表（`target_type=activity`、`target_id=活动 id`，唯一约束 target_type+target_id+user_id 防止重复点赞）：`POST /like` 切换并返回 `{liked, likeCount}`；列表项与详情都返回 `likeCount`，详情返回 `liked`；删除活动时按 target_type/target_id 清理点赞。

**删除活动规则**：`DELETE /api/activities/{id}` 仅活动创建教师或管理员可调用；`status=closed`、已过 `signupDeadline` 或已过 `endTime` 时返回 400（报名已截止 / 活动已结束，无法删除）；否则级联删除该活动的报名、评价、收藏、点赞记录以及 `ref_type=activity, ref_id=id` 的旧通知，并为未取消报名的学生各写一条「活动已取消」通知（`type=activity, refType=activity, refId=null`），返回 `{success:true, id, notified}`。

## 4. 私信 `/api/messages`

| 方法 | 路径 | 说明 | 参数 |
| --- | --- | --- | --- |
| GET | `/api/messages/conversations` | 会话列表 | - → `[{id, otherUser, lastMessage, lastTime, unread}]` |
| GET | `/api/messages/conversations/{id}/messages` | 消息列表（进入即已读） | `page,pageSize` |
| POST | `/api/messages/conversations/{id}/messages` | 发送消息 | `{content, type, extra}` |
| POST | `/api/messages/conversations/with/{userId}` | 打开/创建与某人的会话 | - → `{id}` |
| GET | `/api/messages/unread-count` | 私信未读总数 | - → `{count}` |

消息 `message`：`{id, conversationId, fromUserId, toUserId, content, type, extra, isRead, createTime, isMine}`；
`type` 取 `text/image/activity`，`extra` 为图片地址或活动 id。

## 5. 通知 `/api/notifications`

| 方法 | 路径 | 说明 | 参数 |
| --- | --- | --- | --- |
| GET | `/api/notifications` | 通知列表 | `page,pageSize,type` |
| GET | `/api/notifications/unread-count` | 未读数 | - → `{count}` |
| POST | `/api/notifications/{id}/read` | 标记已读 | - |
| POST | `/api/notifications/read-all` | 全部已读 | - |

通知 `notification`：`{id, type, title, content, refType, refId, isRead, createTime}`；
`type` 取 `system/activity/social/admin`，`refType` 取 `post/activity/announcement`。

## 6. 公告 `/api/announcements`

| 方法 | 路径 | 说明 | 参数 |
| --- | --- | --- | --- |
| GET | `/api/announcements` | 公告列表（`banner=1` 取轮播） | `page,pageSize,status,banner` |
| POST | `/api/announcements` | 发布公告（教师/管理员） | `{title, content, image, type}` |
| PUT | `/api/announcements/{id}` | 修改 | 同上 |
| DELETE | `/api/announcements/{id}` | 删除 | - |

公告 `announcement`：`{id, title, content, image, type, status, createTime}`；`type` 取 `notice/banner`。

## 7. 管理员 `/api/admin`

| 方法 | 路径 | 说明 | 参数 |
| --- | --- | --- | --- |
| GET | `/api/admin/posts` | 待审核/违规动态 | `page,pageSize,status` |
| POST | `/api/admin/posts/{id}/review` | 审核 | `{action, reason}`，action `approve/reject/hide` |
| GET | `/api/admin/users` | 用户列表 | `page,pageSize,keyword` |
| POST | `/api/admin/users/{id}/status` | 启用/禁用 | `{status}` 1/0 |
| POST | `/api/admin/notifications` | 发系统通知 | `{title, content, target, role, userId}`，target `all/role/user` |
| GET | `/api/admin/statistics` | 数据概览 | - → `{users, posts, activities, pendingPosts}` |

## 8. 我的 `/api/my` 与首页 `/api/home`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/my/posts` | 我的动态（含审核状态） |
| GET | `/api/my/enrollments` | 我的报名（含活动摘要，旧接口保留） |
| GET | `/api/my/activities` | 我的活动（我报名的 + 我发布的，合并去重，含角色/阶段/状态） |
| GET | `/api/my/favorites` | 我的收藏（动态 + 活动） |
| GET | `/api/my/evaluations` | 我的评价 |
| GET | `/api/my/overview` | 我的概览 `{posts, activities, enrollments, favorites, notifications, unreadMessages, unreadNotifications, points}` |
| GET | `/api/home` | 首页聚合 `{banners, notices, activities, hotPosts, stats:{notifications, messages}}` |

## 9. 文件上传 `/api/upload`

`POST /api/upload`，`multipart/form-data` 字段名 `file`，返回 `{url: "/uploads/xxx.jpg"}`；
限制图片类型（jpg/png/webp/gif），单文件 ≤ 5MB。

## 10. 数据库（12 张核心表）

`users`、`posts`、`comments`、`likes`、`favorites`、`activities`、`enrollments`、`evaluations`、
`conversations`、`messages`、`notifications`、`announcements`。

## 11. 种子账号（三端演示）

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 学生 | `20240101` | `123456` | 林晓雨，有动态/报名/收藏/私信/通知 |
| 教师 | `teacher` | `123456` | 陈思远，可发布活动、看报名名单与签到统计 |
| 管理员 | `admin` | `123456` | 可审核内容、管理通知与用户 |

---

## 12. 实现补充约定（前端联调时新增/细化，向后兼容）

> 以下内容为后端实现时补全的细节，均已在 `campus-server` 中实现并通过验收脚本
> `scripts/verify.ps1` 实测；未在此列出的接口/字段仍以本文档前 11 节为准。

### 12.1 新增接口

| 方法 | 路径 | 说明 | 响应 |
| --- | --- | --- | --- |
| GET | `/api/users/{id}` | 用户公开资料（登录查看他人时含 `blocked`=我已拉黑TA、`blockedBy`=TA已拉黑我） | `{id, account, name, role, college, className, bio, avatarColor, points, postCount, blocked, blockedBy}` |
| GET | `/api/activity-categories` | 活动分类字典（发布活动 / 活动列表筛选） | `[{id, name}]`（8 个种子分类，按 id 升序） |
| GET | `/api/blocks` | 我的黑名单列表（登录用户） | `[{id, name, avatarColor, college, className, account, role, blockedAt}]`（按拉黑时间倒序） |
| POST | `/api/blocks/{userId}` | 将用户加入黑名单（幂等；不能拉黑自己） | `{success, blocked:true, userId}`；成功后对方不能向自己发起/发送私信，自己看不到对方动态 |
| DELETE | `/api/blocks/{userId}` | 将用户移出黑名单（幂等） | `{success, blocked:false, userId}`；移除后私信与动态恢复 |
| GET | `/api/users/search` | 首页搜索栏的用户搜索（登录用户） | 参数 `keyword,page,pageSize`（pageSize≤50）；分页对象 `{list:[{id,name,avatarColor,account,role,college,className,bio}],total,page,pageSize}`；仅启用账号，关键词匹配**姓名 / 学号工号 / 学院 / 班级**，姓名完全匹配优先、其次前缀匹配；空关键词返回空列表 |
| POST | `/api/activities/{id}/favorite` | 活动收藏/取消 | `{favorited, favoriteCount}` |

### 12.2 `/api/my/*` 返回结构

| 接口 | 返回 |
| --- | --- |
| GET `/api/my/posts` | 分页对象 `{list, total, page, pageSize}`（含审核状态，字段同 post） |
| GET `/api/my/enrollments` | 数组：`[{id, activityId, activityTitle, cover, startTime, endTime, location, points, enrollStatus:"enrolled"|"checked_in", displayStatus, needSignin, evaluated, createTime}]` |
| GET `/api/my/favorites` | 数组：`[{id, targetType:"post"|"activity", post:完整post|null, activity:活动列表项|null, createTime}]` |
| GET `/api/my/evaluations` | 数组：`[{id, activityId, activityTitle, score, content, createTime}]` |
| GET `/api/my/overview` | `{posts, activities, enrollments, favorites, notifications, unreadMessages, unreadNotifications, points, pendingPosts}`；`unreadMessages`=私信未读数，`unreadNotifications`=系统通知未读数（v1.11.2 新增）；`notifications` 保留为通知总数（兼容字段，不是未读数）；`pendingPosts` 仅管理员有意义，其他角色返回 0 |
| GET `/api/my/activities` | 数组：`[{activityId, title, cover, category, creatorId, creatorName, startTime, endTime, signupDeadline, location, points, displayStatus, phase:"pending"|"ongoing"|"finished", needSignin, signinType:"code"|"qr", role:"owner"|"participant", signupCount, signinCode(仅 role=owner 返回), enrollStatus, signinTime, evaluated, makeupStatus(null/pending/approved/rejected)}]`；我报名的（未取消）+ 我发布的去重合并，未结束在前、已结束在后 |

### 12.3 活动接口细化

- 活动列表项必须字段：`id, title, cover, intro, category, categories, location, startTime, endTime, signupDeadline, maxParticipants, points, needSignin, signinType, displayStatus, signupCount, likeCount, status, creatorId`。
- **黑名单（v1.10.0）**：`user_blocks`（user_id, blocked_user_id, create_time，`(user_id, blocked_user_id)` 唯一，外键 `ON DELETE CASCADE`）。当前用户拉黑的作者不会出现在 `GET /api/posts`（包括搜索/话题/用户主页动态列表）、首页热帖与我的收藏；`GET /api/posts/{id}` 返回 404；`POST /api/messages/conversations/with/{userId}` 与 `POST /api/messages/conversations/{id}/messages` 会双向检查黑名单并返回 403（「对方已将你加入黑名单，无法发起私信/无法发送消息」或「你已将对方加入黑名单，请先移出黑名单再私信/发送消息」）。
- **多对多（v1.9.0）**：`topics`/`post_topics`（动态↔话题）与 `activity_categories`/`activity_category_rel`（活动↔活动分类）为字典表 + 关联表；`POST /api/posts` 用 `topicIds`、`POST /api/activities` 用 `categoryIds`；`GET /api/topics` 返回 `{id,name,postCount}`，`GET /api/activity-categories` 返回 `{id,name}`；旧 `posts.topic` / `activities.category` 字段保留兼容并写回第一条关联。关联表外键 `ON DELETE CASCADE`，删除动态/活动会级联清理关联行。旧库迁移脚本 `sql/migration_v1.9.0_m2m.sql`。
- 活动详情在上表基础上额外包含：`content, images, publisher, organizer, guideName, level, signinCode, signinType, viewCount, liked, enrolled, favorited, evaluated, enrollment, creator:{id,name}, averageScore`。
  - 其中 `signinCode` 仅当请求者为**活动创建教师或管理员**时返回，其他角色（学生）返回 `null`（避免学生自行签到，现场由教师公布）。
- 删除活动规则见第 3 节：仅创建教师或管理员、报名未截止且活动未结束可删；级联清理报名/评价/收藏/旧通知，并通知已报名学生。
- 列表 `status` 查询参数含义是**展示状态**：`signup`（报名中）/ `ongoing`（进行中）/ `finished`（已结束）/ `closed`（报名截止），按开始/结束/报名截止时间实时计算；`mine=1` 返回当前教师/管理员发布的活动。
- `GET /api/activities/{id}/participants`（教师/管理员）返回数组：
  `[{id, user:{id,name,avatarColor,college,className}, remark, status, signinTime, createTime}]`。
- `GET /api/activities/{id}/statistics`（教师/管理员）返回：
  `{signupCount, checkedInCount, notCheckedCount, rate, pointsTotal}`（`rate` 为签到率百分比整数）。
- 补签：`POST /api/activities/{id}/makeup`（已报名未签到、活动结束）→ `GET /api/activities/{id}/makeup-requests`（仅负责人/管理员；数组 `[{enrollmentId,userId,user,remark,reason,image,makeupStatus,makeupTime,reviewTime,enrollStatus}]`）→ `POST /api/activities/{id}/makeup-requests/{enrollmentId}/review`。`approve`：`makeupStatus=approved` 且 `enrollment.status=checked_in`，发积分并计入 `checkedInCount`；`reject`：`makeupStatus=rejected`，仍为 enrolled。重复审核 400「该补签申请已处理，请勿重复操作」，非负责人 403；`participants` 同时返回 `makeupStatus`。
- 评价规则：仅 `enrollment.status=checked_in` 的学生可评价，且须在活动结束（`endTime`）后；每人每活动仅一次；`score` 取 1–5；活动详情 `averageScore` 为评价平均分（无评价为 `null`）；`evaluated` 表示当前用户是否已评价。
- 取消报名：仅 `now < signupDeadline` 可取消（已签到/已取消不可取消）；签到仅在 `startTime <= now <= endTime` 内允许（`startTime` 前返回 400「签到尚未开始，请在活动开始后签到」，`endTime` 后返回 400「活动已结束，无法签到」）。

### 12.4 私信 / 通知细化

- 会话 `otherUser`：`{id, name, avatarColor}`；`GET /api/messages/conversations/{id}/messages` 返回分页对象
  `{list, total, page, pageSize}`，消息字段：`{id, conversationId, fromUserId, toUserId, content, type, extra, isRead, createTime, isMine}`。
- 进入消息列表接口即把当前用户在该会话的未读消息置为已读，并清零会话 `unread`。
- 黑名单限制：被对方拉黑者无法向对方发起私信（`/conversations/with/{userId}` → 403），在既有会话中发送消息同样被 403 拦截；拉黑方自己也不能向被拉黑者发起/发送（需先移出黑名单）。WebSocket 不推送被拦截的发送（不会写 message/conversation）。
- 通知字段：`{id, type, title, content, refType, refId, isRead, createTime}`；`type` 取 `system/activity/social/admin`。

### 12.5 首页 `/api/home` 细化

```json
{
  "banners": [{"id": 1, "title": "校园活动汇", "image": "/uploads/banner-1.jpg", "activityId": 1, "activity_id": 1}],
  "notices": [{"id": 4, "title": "关于……的通知", "content": "……", "createTime": "2026-12-03 10:00:00"}],
  "activities": [ 活动列表项，最多 4 个 ],
  "hotPosts": [ 动态，3 条 ],
  "stats": {"notifications": 2, "messages": 2}
}
```

### 12.6 管理员接口细化

- `POST /api/admin/posts/{id}/review`：body `{action:"approve"|"reject"|"hide", reason}`；
  `approve` 后 `status=approved`，`reject→rejected`、`hide→hidden`，并给作者写 `type=admin` 通知（`refType=post, refId=动态id`）。
- `POST /api/admin/notifications`：body `{title, content, target:"all"|"role"|"user", role, userId}`，
  给目标用户批量写入 `type=system` 通知，返回 `{count, success}`。标题以「活动推荐」开头时只向学生发送：`target=role` 指定 teacher/admin 返回 `count=0`；`all` 或指定用户时自动跳过教师与管理员（不写通知、不做 WebSocket 推送），学生照常收到。
- `GET /api/admin/statistics`：`{users, posts, activities, pendingPosts}`（真实统计）。

### 12.7 其他约定

- 学生发布动态 `status=pending`；教师/管理员发布直接 `approved`。列表默认仅 `approved`，
  `/api/posts?status=pending` 仅管理员生效，`/api/my/posts` 返回本人全部状态。
- 种子账号：学生 `20240101/123456`（林晓雨，另有 20 名学生 20240102–20240121）、教师 `teacher/123456`（陈思远）、管理员 `admin/123456`。
- 技术栈：Spring Boot 4.1.2 / Java 17 / Spring Data JPA（`ddl-auto=update`）/ Spring Security + JWT(HS256, 7 天) / MySQL 8 / Lombok / H2（测试）。
- 启动：`java -jar target/campus-server.jar`（或 `mvn spring-boot:run`），端口 **3100**；
  上传目录为工程根目录 `uploads/`，通过 `/uploads/**` 静态访问；`/api/upload` 仅接收 jpg/png/webp/gif 且 ≤5MB。

---

（数据库新增 `topics`、`post_topics`、`activity_categories`、`activity_category_rel` 四张多对多表，以及 `user_blocks` 用户黑名单表，共 17 张表。）

## 13. WebSocket 实时推送 `/ws`

私信与系统通知在业务事务提交后，通过原生 WebSocket 推送给在线用户。推送是「尽力而为」的增强通道：离线或断开时消息/通知已写入数据库，前端仍通过现有 REST 接口在进入页面、下拉刷新或重连后拉取（新增补签、用户搜索、活动分类字典、黑名单等接口后共 62 个 REST 接口，原有接口与返回结构保持兼容）。

**连接**

- 地址：`ws://<host>:3100/ws?token=<JWT>`（非浏览器客户端也可用 `Authorization: Bearer <jwt>` 请求头）
- 握手由 `JwtHandshakeInterceptor` 复用 `JwtUtil` 校验 token：无 token / 无效 / 用户被禁用 → 握手返回 HTTP 401；通过后 attributes 写入 `userId`
- 同账号多个标签页/设备可同时在线，每个连接都会收到事件

**客户端 → 服务端**

| 消息 | 说明 |
| --- | --- |
| `{"type":"ping"}` | 心跳（前端每 25 秒发送一次），服务端回 `{"type":"pong","time":"..."}` |

**服务端 → 客户端**

| type | 字段 | 触发时机 |
| --- | --- | --- |
| `connected` | `userId, unreadMessages, unreadNotifications, time` | 连接建立后立即下发一次，前端用于校准未读数 |
| `message` | `conversationId, message{id,conversationId,fromUserId,toUserId,content,type,extra,isRead,createTime,isMine}, unreadMessages, unreadNotifications, time` | 对方发送私信，事务提交后推给接收方（`isMine=false`） |
| `notification` | `notification{id,type,title,content,refType,refId,isRead,createTime}, unreadMessages, unreadNotifications, time` | 任意业务写入通知后推给接收者（报名成功、签到成功、评论、审核结果、活动取消、管理员群发等） |
| `unread` | `unreadMessages, unreadNotifications, time` | 打开会话标记已读、通知标记已读/全部已读后推给同一用户（其他标签页红点同步） |
| `pong` | `time` | 回应客户端 ping |

**示例**

```json
{"type":"notification","notification":{"id":58,"type":"activity","title":"报名成功","content":"你已成功报名「…」…","refType":"activity","refId":51,"isRead":false,"createTime":"2026-12-18 19:30:22"},"unreadMessages":0,"unreadNotifications":12,"time":"2026-12-18 19:30:22"}
```

**行为约定**

- 事件在 `TransactionSynchronization.afterCommit` 中推送（避免事务回滚但消息已发出）；推送失败只记日志，不影响 REST 响应；
- 服务端单实例内存维护 `userId → Set<WebSocketSession>`（`SocketSessionRegistry`），发送时对 session 加锁；断连/异常自动移除；
- 前端登录后 / App 启动时连接，退出登录或 401 时关闭；断线 1.5s→30s 指数退避重连，重连成功后收到新的 `connected` 校准未读；`onShow`/进入页面仍会走 REST 拉取补漏；
- 浏览器 F12 → Network → WS 可查看 `/ws` 帧。
