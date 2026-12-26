# 校园圈 · 后端服务（Spring Boot 4.1.2）

> 为 uni-app 前端 `campus-community-uni` 提供 REST API 与静态图片访问。
> 项目总览、报告、演示视频与答辩材料见上级目录 [README.md](../README.md)。

## 一、技术栈

| 项 | 版本 / 说明 |
| --- | --- |
| Spring Boot | **4.1.2**（Spring Framework 7.0.10、Spring Security 7.1.2、Hibernate 7.4） |
| Java | **17** |
| 构建 | Maven 3.9（本机 `D:\maven-3.9.15\apache-maven-3.9.15\bin\mvn.cmd`） |
| 持久层 | Spring Data JPA（`ddl-auto=update` 自动建表）+ MySQL 8 |
| 鉴权 | Spring Security + JWT（HS256，有效期 7 天），BCrypt 密码 |
| 其他 | Lombok、Bean Validation、H2（仅测试） |
| 端口 | **3100** |

## 二、目录结构

```
campus-server/
├── pom.xml
├── API.md                        # 接口契约（含实现补充约定）
├── README.md                     # 本文件
├── uploads/                      # 静态图片（32 张种子图片 + 运行时上传）
├── sql/                          # 可直接导入的 SQL：init.sql / schema.sql / seed_data.sql / demo_data.sql（见 sql/README.md）
├── scripts/
│   ├── verify.ps1                # 端到端验收脚本（60 项断言）
│   ├── verify-report.txt         # 最近一次验收报告（60/60 通过）
│   ├── final-state.txt           # 运行状态与种子数据快照
│   ├── make-covers.py            # 活动封面/轮播图生成脚本
│   └── verify-output/*.json      # 验收时的真实响应报文
└── src/
    ├── main/java/com/campus/
    │   ├── CampusApplication.java
    │   ├── common/               # ApiException、全局异常、分页/时间工具
    │   ├── config/               # /uploads/** 静态资源映射、CORS
    │   ├── security/             # JwtUtil、JwtAuthFilter、SecurityConfig、LoginUser
    │   ├── entity/               # 12 个 JPA 实体
    │   ├── repository/           # 12 个 Spring Data 仓库
    │   ├── dto/                  # 统一 JSON 映射 + 请求 DTO（校验注解）
    │   ├── service/              # 业务逻辑（12 个 Service）+ seed/（种子数据初始化）
    │   └── controller/           # 11 个 REST 控制器
    ├── main/resources/application.yml
    └── test/                     # JwtUtil 单测 6 个 + MockMvc/H2 集成测试 5 个
```

## 三、数据库

- 地址：`127.0.0.1:3306`，用户 `root`，密码 `fuzhanpeng602`（可用环境变量 **`DB_PASSWORD`** 覆盖）
- 库名：`campus_community`（JDBC URL 带 `createDatabaseIfNotExist=true`，首次启动自动创建）
- 17 张表：`users`、`posts`、`comments`、`likes`、`favorites`、`activities`、`enrollments`、
  `evaluations`、`conversations`、`messages`、`notifications`、`announcements`、`topics`、`post_topics`、`activity_categories`、`activity_category_rel`、`user_blocks`
- 表字段、表关系与种子数据规模见上级目录 [_deliver/数据库说明.md](../_deliver/数据库说明.md)
- **SQL 脚本**：`sql/` 目录提供从全新种子库导出的 SQL（详见 [sql/README.md](sql/README.md)）：
  - `init.sql`：17 张表建表 + 全部种子数据（含 v1.9.0 的多对多字典/关联表与迁移，一条命令恢复演示库）；
  - `schema.sql`（仅建表 DDL）、`seed_data.sql`（仅种子数据 INSERT）、`demo_data.sql`（答辩演示数据，可重复导入）。
  - 平时启动后端仍由 JPA 自动建表 + `DataInitializer` 自动播种，**不需要手工导入**；SQL 仅用于不启动后端直接恢复/查看数据库。

种子数据（首次启动自动写入，已存在用户则跳过）：

| 数据 | 数量 |
| --- | --- |
| 用户 | 23（20 学生 + 1 教师 + 1 管理员 + 1 演示用户） |
| 动态 / 评论 / 点赞 | 36 / 127 / 922 |
| 活动 / 报名 / 评价 | 16 / 279 / 5 |
| 会话 / 消息 / 通知 / 公告 | 4 / 13 / 32 / 4 |
| 图片 | 32 张（`uploads/`） |

## 四、启动

```powershell
cd "D:\Code\vite\期末项目考核\campus-server"

# 1) 测试（23 个用例：JwtUtil 6 个 + MockMvc/H2 集成 15 个 + WebSocket 集成 2 个）
& "D:\maven-3.9.15\apache-maven-3.9.15\bin\mvn.cmd" -q -DskipTests=false test

# 2) 打包
& "D:\maven-3.9.15\apache-maven-3.9.15\bin\mvn.cmd" -q -DskipTests package

# 3) 启动（必须在工程根目录，uploads 按 ${user.dir}/uploads 绝对路径解析）
java -Dfile.encoding=UTF-8 -jar target\campus-server.jar

# 或开发模式
& "D:\maven-3.9.15\apache-maven-3.9.15\bin\mvn.cmd" spring-boot:run
```

启动后监听 **http://localhost:3100**；首次启动自动建库建表并写入演示数据（约 5–10 秒）。

## 五、种子账号（密码均为 `123456`）

| 角色 | 账号 | 姓名 |
| --- | --- | --- |
| 学生 | `20240101` | 林晓雨（另有 `20240102`–`20240121` 20 名学生） |
| 教师 | `teacher` | 陈思远 |
| 管理员 | `admin` | 管理员 |

## 六、接口

完整接口契约见 [API.md](API.md)，共 13 个控制器、62 个路由，主要分组：

`/api/auth`、`/api/users`、`/api/posts`、`/api/topics`、`/api/activities`、`/api/messages`、
`/api/notifications`、`/api/announcements`、`/api/admin`、`/api/my`、`/api/home`、`/api/upload`。

约定：

- 成功响应直接返回数据对象；分页返回 `{ list, total, page, pageSize }`；
- 失败统一返回 `{ code, message }`（401 未登录/令牌失效、403 无权限、400 参数或业务校验失败、404 资源不存在）；
- 除登录/注册与 `/uploads/**` 外，所有 `/api/**` 需要 `Authorization: Bearer <jwt>`；
- 学生访问 `/api/admin/**` 返回 403；被禁用账号登录返回 403；
- `DELETE /api/activities/{id}`：仅活动创建教师或管理员可调用，且要求报名未截止、活动未结束；删除时级联清理报名、评价、收藏、点赞与指向该活动的旧通知，并给已报名学生写「活动已取消」通知；不满足条件返回 400/403/404；
- `POST /api/activities/{id}/like`：切换当前用户对活动的点赞，返回 `{liked, likeCount}`；活动列表/详情均返回 `likeCount`，详情额外返回 `liked`（同 likes 表 `target_type=activity`）；
- `/ws?token=<JWT>`：原生 WebSocket 实时推送（握手 JWT 鉴权；事件 `connected` / `message` / `notification` / `unread` / `pong`，事务提交后推送，离线由 REST 兜底；协议见 API.md 第 13 节）；
- `GET /api/my/activities`：我的活动（我报名的未取消 + 我发布的，去重合并；含 `role=owner|participant`、`phase=pending|ongoing|finished`、`signinType`、`evaluated`，`signinCode` 仅负责人返回）；
- 活动签到新增 `signinType` 字段（`code`=签到码 / `qr`=二维码，默认 code）；签到窗口 = `startTime~endTime`，评价在 `endTime` 之后，取消报名仅在 `signupDeadline` 之前（否则 400）；
- 补签：`POST /api/activities/{id}/makeup`（活动结束、已报名未签到，提交 `{reason,image}`）、`GET /api/activities/{id}/makeup-requests`（负责人）、`POST /api/activities/{id}/makeup-requests/{enrollmentId}/review`（`{action:approve|reject}`）；`enrollments` 新增 `makeup_status/reason/image/time/review_time/reviewer_id`。通过补签按 checked_in 处理（可评价/计统计/发积分），拒绝为 `rejected` 且不能再申请。

## 七、验收脚本

```powershell
# 后端已启动后执行
pwsh -NoProfile -ExecutionPolicy Bypass -File .\scripts\verify.ps1
```

覆盖 60 项断言：三账号登录 / 401、首页聚合、动态分页与发帖审核闭环、活动列表与筛选、
报名→签到（signinCode）→评价→积分、私信未读 +1、通知已读、图片上传与 `/uploads/**` 静态访问、
管理员统计、CORS 等。最近一次结果：**PASS 60 / FAIL 0**（见 `scripts/verify-report.txt`）。

另执行 `mvn test`：**23 / 23 通过**（JUnit 5 + MockMvc + H2 + JDK WebSocket 客户端；集成测试含活动删除、级联清理、活动点赞、WebSocket 握手鉴权与实时推送、签到时间窗/评价时间/取消截止/签到方式/我的活动、补签申请与审核全流程、活动推荐通知的角色过滤、公开用户搜索、动态/活动的多对多关联与筛选、用户黑名单与私信/动态过滤、概览中的真实未读数 `unreadNotifications`）。
- **v1.10.0 用户黑名单**：`user_blocks`（user_id, blocked_user_id, create_time）；`GET /api/blocks`、`POST/DELETE /api/blocks/{userId}`；被拉黑方 `openWith/send` 返回 403；当前用户拉黑的作者不会出现在 `/api/posts` 列表、详情（404）、首页热门与我的收藏；`GET /api/users/{id}` 返回 `blocked/blockedBy`。旧库迁移脚本：`sql/migration_v1.10.0_blacklist.sql`。
- **v1.9.0 多对多**：动态通过 `post_topics` 关联多个 `topics`；活动通过 `activity_category_rel` 关联多个 `activity_categories`；`POST /api/posts` 支持 `topicIds[]`、`POST /api/activities` 支持 `categoryIds[]`（旧 `topic`/`category` 字符串仍兼容并写回第一条镜像）；`GET /api/topics` 返回 `{id,name,postCount}`；`GET /api/activity-categories` 返回活动分类字典；`GET /api/posts?topic=` 和 `GET /api/activities?category=` 按任一关联项筛选。旧库迁移脚本：`sql/migration_v1.9.0_m2m.sql`。
- `GET /api/users/search?keyword=&page=&pageSize=`：首页搜索栏的公开用户搜索（仅启用账号；匹配姓名、学号/工号、学院、班级；姓名完全匹配优先；空关键词返回空列表）。
- **活动推荐只发给学生**：DataInitializer 不再给教师/管理员生成活动推荐；`NotificationService.create/broadcast` 对标题以「活动推荐」开头的通知跳过 teacher/admin（不落库、不推送）；init.sql / seed_data.sql 已移除教师和管理员的这两条活动推荐通知。

## 八、常见问题

1. **启动报数据库连接失败**：确认 MySQL 8 已启动；密码不同则设置 `$env:DB_PASSWORD="你的密码"`。
2. **图片 404**：`uploads/` 需与 jar 启动目录同级（在 `campus-server/` 下执行 `java -jar target\campus-server.jar`）。
3. **想重置数据**：停后端 → `DROP DATABASE campus_community;` → 重启后端，自动重建并重新播种。
4. **端口 3100 被占用**：改 `src/main/resources/application.yml` 的 `server.port`，同时修改前端 `config.js` 的 `BASE_URL`。
5. **Boot 4 配置差异**：使用 `spring-boot-starter-webmvc`、Security 7 的 `SecurityFilterChain`、Boot 4 测试注解包。

- **我的页未读消息（v1.11.2）**：`/api/my/overview` 新增 `unreadNotifications`（`countByUserIdAndReadFlagFalse`）；`unreadMessages` 仍为私信未读；`notifications` 保留为通知总数。前端「我的」页直接显示 message store 的 `unreadMessages + unreadNotifications`，随 WebSocket 实时变化，点击进入消息页。
