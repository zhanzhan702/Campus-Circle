# 启动说明（前端 + 后端 + 数据库）

本项目由两部分组成：`campus-community-uni`（uni-app 前端）与 `campus-server`（Spring Boot 后端）。
数据库为 MySQL 8，库名 `campus_community`，首次启动后端时会自动建库、建表并写入种子数据。

## 一、环境要求

| 软件 | 版本要求 | 本次开发使用 |
| --- | --- | --- |
| JDK | 17+ | Microsoft OpenJDK 17.0.17 |
| Maven | 3.8+ | 3.9.15（仅重新构建时需要） |
| MySQL | 8.0+ | MySQL 8.0（本机 3306） |
| Node.js | 18+ | 24.19.0 |
| 浏览器 | Chrome / Edge 最新版 | Chrome（移动模拟 390×844） |

## 二、启动后端

```bash
cd campus-server
# 方式一：直接运行已打包的 jar（需要 JDK 17，target/campus-server.jar 已提供）
java -Dfile.encoding=UTF-8 -jar target/campus-server.jar

# 方式二：源码运行
mvn spring-boot:run

# 方式三：重新打包后运行
mvn -DskipTests package
java -Dfile.encoding=UTF-8 -jar target/campus-server.jar
```

启动后监听 **http://localhost:3100**，控制台出现 `Started CampusApplication` 即成功。
健康检查：`POST http://localhost:3100/api/auth/login`，body `{"account":"20240101","password":"123456"}`。

数据库连接默认配置（可在 `src/main/resources/application.yml` 或环境变量覆盖）：

```
地址：127.0.0.1:3306
用户：root
密码：fuzhanpeng602   （可用环境变量 DB_PASSWORD 覆盖）
库名：campus_community（JDBC URL 带 createDatabaseIfNotExist=true，自动创建）
```

> 如果本机 MySQL 密码不同，启动前设置环境变量：`$env:DB_PASSWORD="你的密码"`（PowerShell）。

## 三、启动前端

```bash
cd campus-community-uni
npm install        # 若 node_modules 未随包提供
npm run dev:h5     # 启动 H5 开发服务器
```

浏览器打开 **http://localhost:5181**。H5 已配置 hash 路由，可直接访问
`http://localhost:5181/#/pages/login/login`。

后端地址修改位置：`src/common/config.js` 的 `BASE_URL`（默认 `http://localhost:3100`）。

### 构建微信小程序

```bash
npm run build:mp-weixin
# 用微信开发者工具导入 campus-community-uni/dist/build/mp-weixin
# 注意：小程序端需在 uniapp 后台或开发者工具中配置 request 合法域名；本地演示可勾选「不校验合法域名」
```

## 四、演示账号

| 角色 | 账号 | 密码 | 姓名 |
| --- | --- | --- | --- |
| 学生 | 20240101 | 123456 | 林晓雨（另有 20240102～20240121） |
| 教师 | teacher | 123456 | 陈思远 |
| 管理员 | admin | 123456 | 平台管理员 |

## 五、常见问题

1. **前端请求超时 / 无法连接后端**：确认后端已在 3100 端口启动；检查 `src/common/config.js` 的 `BASE_URL`。
2. **数据库连接失败**：确认 MySQL 服务已启动，`DB_PASSWORD` 与本机 root 密码一致。
3. **首次启动较慢**：初始化 23 个用户、36 条动态等种子数据约需 5～10 秒，请等待启动完成。
4. **想重置数据**：停止后端，执行 `DROP DATABASE campus_community;` 后重启后端即可自动重建并重新播种。
5. **端口被占用**：后端端口在 `application.yml` 的 `server.port`；前端端口在 `vite.config.js` 的 `server.port`。

## 六、目录速览

```
campus-server/             # 后端：pom.xml、src、API.md、uploads/（种子图片）、scripts/（验收脚本）
campus-community-uni/      # 前端：src/pages（27 页）、src/components（13 组件）、src/stores（5 Store）
```
