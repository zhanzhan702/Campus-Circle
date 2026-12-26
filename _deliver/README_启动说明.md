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
npm run dev        # 等价 npm run dev:h5；启动后终端自动打印手机局域网访问地址
# 或 npm run dev:h5
```

浏览器打开 **http://localhost:5181**。H5 已配置 hash 路由，可直接访问
`http://localhost:5181/#/pages/login/login`。窗口宽度 ≥960px 时自动切换桌面端版式（居中版心、首页两栏、活动两列卡片、居中底部导航坞）；手机端或窄窗口保持原单栏布局。

后端地址由 `src/common/config.js` 的 `resolveBaseUrl()` 决定：H5 页面按当前访问主机名自动拼出 `http://<主机名>:3100`（本机 `localhost:5181` → `localhost:3100`；手机 `http://<电脑IP>:5181` → `http://<电脑IP>:3100`），也可用环境变量 `VITE_API_BASE` 显式覆盖；小程序等非 H5 环境回退 `http://localhost:3100`。

### 手机 / 局域网访问（同一 Wi-Fi）

1. 电脑与手机连接同一个 Wi-Fi / 热点，确认后端 3100 与前端 5181 已在运行；
2. 启动前端 `npm run dev` 后，终端会自动打印「校园圈 · 手机 / 局域网访问」提示框，给出本机局域网 IP 与手机访问地址 `http://<电脑IP>:5181`；
3. 手机浏览器打开该地址并登录即可（例如 `http://192.168.1.23:5181`）；不要用 `localhost`；
4. 手机打不开时：关闭 VPN/代理，确认路由器未开 AP 隔离，并用管理员 PowerShell 执行 `New-NetFirewallRule -DisplayName "校园圈 5181/3100" -Direction Inbound -Protocol TCP -LocalPort 5181,3100 -Action Allow -Profile Private` 为 5181/3100 添加专用网络入站规则。
5. 手机浏览器签到：二维码活动的签到页点击「拍照识别二维码」，可调起手机相机拍照或从相册选二维码图片，使用 jsQR 在本地识别后自动签到（无需 HTTPS、App 或微信）；刷新后已签到状态仍显示成功。系统相机/微信扫描二维码链接也可直接打开确认签到。

> 局域网访问：`npm run dev` 启动就绪后，终端会打印「校园圈 · 手机 / 局域网访问」提示框（真实网卡 IP，自动跳过 WSL/Hyper-V 虚拟网卡），直接给出 `http://<电脑IP>:5181`，无需手查 IP。

> 实时推送：登录后前端自动连接 `ws://<当前主机>:3100/ws?token=<JWT>`（复用 3100 端口，无需额外配置/端口）；25 秒心跳、断线自动重连，离线期间的新消息/新通知在进入页面或重连后由 REST 补齐。
>
> 「我的」页的「未读消息」直接读取消息 store 的 `unreadMessages + unreadNotifications`，收到 WebSocket 推送时实时变化；它显示私信未读 + 系统通知未读的总数，点击进入消息页。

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

1. **前端请求超时 / 无法连接后端**：确认后端已在 3100 端口启动；`src/common/config.js` 会自动使用当前页面主机名的 3100 端口（也可用 `VITE_API_BASE` 覆盖）。手机访问请用电脑局域网 IP，见上文「手机 / 局域网访问」。
2. **数据库连接失败**：确认 MySQL 服务已启动，`DB_PASSWORD` 与本机 root 密码一致。
3. **首次启动较慢**：初始化 23 个用户、36 条动态等种子数据约需 5～10 秒，请等待启动完成。
4. **想重置数据**：停止后端，执行 `DROP DATABASE campus_community;` 后重启后端即可自动重建并重新播种。
5. **端口被占用**：后端端口在 `application.yml` 的 `server.port`；前端端口在 `vite.config.js` 的 `server.port`。

## 六、目录速览

```
campus-server/             # 后端：pom.xml、src、API.md、uploads/（种子图片）、scripts/（验收脚本）
campus-community-uni/      # 前端：src/pages（28 页）、src/components（13 组件）、src/stores（5 Store）
```
