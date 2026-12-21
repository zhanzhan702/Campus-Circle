# 数据库 SQL 脚本（campus-server/sql）

本目录是从**全新种子数据库**用 `mysqldump` 导出的 SQL（MySQL 8.0.44，utf8mb4），可直接导入，不依赖后端启动。

| 文件 | 内容 | 用途 |
| --- | --- | --- |
| `init.sql` | 建表（17 张，含索引/唯一键、多对多表与黑名单表）+ 全部种子数据 | **一条命令恢复演示库（推荐）** |
| `schema.sql` | 仅 17 张表的 DDL（`DROP TABLE` + `CREATE TABLE`） | 查看 / 审阅表结构 |
| `seed_data.sql` | 仅种子数据 `INSERT`（23 用户、36 动态、127 评论、922 点赞、16 活动、279 报名 等） | 已有表结构时单独导入数据 |
| `migration_v1.9.0_m2m.sql` | 旧库升级：新增 topics/post_topics/activity_categories/activity_category_rel，补齐字典并把旧 topic/category 数据迁入关联表 | 仅 v1.8.0 及更早的旧库需要执行一次；全新 init.sql / schema.sql 已包含，不用跑 |
| `migration_v1.10.0_blacklist.sql` | 旧库升级：创建 `user_blocks` 用户黑名单表（唯一用户对 + 外键 cascade） | 仅 v1.9.0 及更早的旧库需要执行一次；全新 init.sql / schema.sql 已包含 |
| `demo_data.sql` | 答辩演示数据：进行中活动「答辩演示·社团开放日」（签到码 1234）、报名中活动「答辩演示·志愿服务报名」、报名记录、报名成功通知、待审核动态 1 条 | 在种子库上追加演示数据；可重复执行（先清旧演示数据） |

## 导入方法

前提：MySQL 8 正在运行（默认 127.0.0.1:3306，root / fuzhanpeng602）。

```powershell
cd "D:\Code\vite\期末项目考核\campus-server"

# 1) 建库（已存在则跳过）
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS campus_community DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"

# 2) 导入表结构 + 种子数据（⚠ 会 DROP 并重建 17 张表，已有数据请先备份）
cmd /c "mysql -uroot -p --default-character-set=utf8mb4 campus_community < sql\init.sql"

# 3)（可选）追加答辩演示数据
cmd /c "mysql -uroot -p --default-character-set=utf8mb4 campus_community < sql\demo_data.sql"
```

> PowerShell 不支持 `<` 重定向，所以套一层 `cmd /c "..."`；在 **命令提示符（cmd）** 里可直接写
> `mysql -uroot -p --default-character-set=utf8mb4 campus_community < sql\init.sql`。
> 若用 `schema.sql` + `seed_data.sql` 分开导入，顺序是先 schema 后 seed。

## 说明

- **平时启动后端不需要手工执行 SQL**：JPA `ddl-auto=update` 会自动建表，`DataInitializer`（CommandLineRunner）在空库时自动写入种子数据（已有用户则跳过）。本目录 SQL 用于：没有后端/想直接看库、重置数据库、课程交付审阅、老师检查。
- `init.sql` 由「临时库 + 后端全新启动自动建表/播种」后 `mysqldump --single-transaction --skip-comments` 导出，与 JPA 自动建表的结构完全一致（17 张表、AUTO_INCREMENT、索引、唯一键）。
- 种子账号：学生 `20240101`（林晓雨）、教师 `teacher`（陈思远）、管理员 `admin`，密码均为 `123456`（BCrypt 存储）；另有 20 个学生账号 `20240102`–`20240121`。
- `demo_data.sql` 内的活动/通知时间用 `NOW()` 相对计算（进行中 7 天、报名中 2 天后开始），因此**何时导入，何时可演示**；每次执行会先删除旧的「答辩演示·」数据再插入，不会重复。
- 导入 `init.sql` / `demo_data.sql` 后重启后端即可直接登录使用（`DataInitializer` 检测到已有用户会跳过播种）。
- 图片不写入数据库：种子图片在 `campus-server/uploads/`，库里保存相对路径 `/uploads/xxx.jpg`。
- 与答辩目录 `答辩材料/演示数据.sql` 内容相同；此处 `demo_data.sql` 随源码入库，便于交付。
