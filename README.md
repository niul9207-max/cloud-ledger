# 云账本 YunZhangBen

一个**能装、能跑、断网可用、连真实服务端**的 Android 个人记账 App。本地 Room 优先，联网后同步到自建 Node 服务端；界面用 Jetpack Compose，统计图表用 Canvas 手绘。

## 组成

| 模块 | 说明 |
|---|---|
| 客户端 `app/` | Android（Kotlin + Compose + Room + Retrofit + WorkManager） |
| 服务端 `server/` | Node 24 + Express 5 + 内置 SQLite（`node:sqlite`），真实 HTTP 接口与落库 |
| 部署 `docs/云服务器部署.md` | 电脑本地运行、局域网真机、云服务器（Docker / systemd + Nginx + HTTPS） |

## 功能

| 页面 | 说明 |
|---|---|
| 登录 | 调服务端 `POST /auth/login`，scrypt 存密码，HMAC token；Token 存 DataStore，冷启动校验过期时间 |
| 首页统计 | 本月结余 / 收入 / 支出、预算进度、近 7 日折线、最近 5 条账单 |
| 账单 | Paging 3 分页 + 月份 / 分类筛选 + 备注搜索 + 空态 + 长按删除（墓碑） |
| 记一笔 | 金额键盘（分为单位存储）、支出/收入切换、分类、日期、备注、保存并同步 |
| 统计报表 | Canvas 环形图（分类占比）+ 折线图（日支出，标注极值）+ 多月切换 |
| 我的 · 云同步 | 待同步 / 已同步 / 失败计数、手动同步、服务器地址设置、分类管理、预算设置、退出登录 |

## 技术栈

| 项 | 版本 |
|---|---|
| Gradle | 9.5.0 |
| AGP | 9.3.1 |
| Kotlin | 2.2.10 |
| Compose BOM | 2026.02.01 |
| compileSdk | 37.1（AndroidX 2026 版本要求） |
| targetSdk | 36 |
| minSdk | 26 |
| JDK | Android Studio JBR 21 |
| Room | 2.7.2 |
| Paging | 3.3.6 |
| WorkManager | 2.9.1 |
| Retrofit / OkHttp | 2.11.0 / 4.12.0 |
| DataStore | 1.1.7 |
| 服务端 | Node ≥24、Express 5、node:sqlite |

## 架构

```
Compose UI（6 页面）
        ↓ StateFlow / PagingData
ViewModel（Home / Bills / Add / Stats / Sync / Login）
        ↓
Repository（Bill / Category / Budget / Auth / SyncEngine）
        ↓                              ↓
Room（bill / category / budget）    Retrofit + OkHttp（Auth / Error / DynamicBaseUrl 拦截器）
        ↓                              ↓
    本地数据库（唯一事实源）        DataStore（token / 过期时间 / 服务器地址）
                                   WorkManager（联网约束 + 指数退避）
                                        ↓
                         Node 服务端（Express + SQLite）
                         POST /auth/login · GET|POST /bills · DELETE /bills/:cloudId
```

- **本地优先**：所有读写先落 Room，UI 通过 Flow / Paging 自动刷新；网络只负责同步。
- **同步状态机**：`PENDING(0) → SYNCING(1) → SYNCED(2)`，失败进入 `FAILED(3)` 并继续留在重试队列。
- **幂等**：每条账单生成唯一 `opId`，服务端按 `(user, opId)` 唯一约束 upsert，重复上传返回同一 `cloudId`。
- **墓碑删除**：删除只置 `deleted = 1` 并上传，服务端标记后本地物理删除。
- **双重同步**：WorkManager 负责后台重试；App 启动 / 保存 / 删除时前台立即同步一次。
- **认证**：AuthInterceptor 注入 `Authorization`；ErrorInterceptor 捕获 401 后清会话，UI 自动回登录页。
- **服务器地址**：`我的 → 服务器地址` 可改，默认 `http://10.0.2.2:3000/`（模拟器访问宿主机）。

## 快速开始（电脑本地服务器 + 模拟器）

```bash
# 1. 启动后端（首次需要 npm install）
cd server
npm install
npm start
# 输出 listening on http://0.0.0.0:3000

# 2. 构建并安装客户端
cd ..
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.yunzhangben/.MainActivity
```

- 模拟器：默认地址 `http://10.0.2.2:3000/`，直接用。
- 真机（同一 WiFi）：`我的 → 服务器地址` 改成 `http://电脑局域网IP:3000/`，Windows 防火墙放行 3000。
- 云服务器：见 [docs/云服务器部署.md](docs/云服务器部署.md)，改地址为 `https://你的域名/`。

演示账号：**任意账号 / 密码 123456**（首次登录自动注册，之后按注册密码校验）。

## 服务端接口

统一响应壳：`{ "code": 0, "message": "ok", "data": ... }`，业务错误 `code != 0`，鉴权失败返回 HTTP 401。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/health` | 健康检查 |
| POST | `/auth/login` | 登录 / 首次自动注册，返回 token、refreshToken、userId、expireAt |
| GET | `/bills?since=0` | 拉取当前用户账单（含 deleted 墓碑） |
| POST | `/bills` | 上传账单，按 `opId` 幂等 upsert，返回 `cloudId` |
| DELETE | `/bills/:cloudId` | 删除账单（幂等） |

## 目录

```
app/src/main/java/com/example/yunzhangben/
├── data/{db,local,model,remote,repository,sync}
├── di/              AppContainer（手动依赖注入）
├── ui/{component,format,page,theme}
└── worker/          SyncWorker、SyncScheduler
server/
├── src/{app.js,db.js,auth.js,index.js}
├── test/server.test.js
├── Dockerfile / docker-compose.yml / .env.example
docs/云服务器部署.md
```

## 测试

```bash
cd server && npm test                      # 6 个服务端测试：登录/401/幂等/账号隔离/墓碑/参数校验
./gradlew test                             # 9 个 JVM 单测：金额格式化、拦截器、401、业务码、DTO 映射
./gradlew :app:connectedDebugAndroidTest   # 5 个仪器测试：Room、汇总、重试队列、墓碑、1000 条分页
```

## 构建产物

```bash
./gradlew :app:assembleRelease             # R8 混淆 + 资源压缩，debug 证书签名便于演示安装
```

产物：`app/build/outputs/apk/release/app-release.apk`（约 1.8 MB）。

## 截图

| 登录 | 首页 | 账单 |
|---|---|---|
| ![登录](docs/screenshots/login.png) | ![首页](docs/screenshots/home.png) | ![账单](docs/screenshots/bills.png) |

| 记一笔 | 统计报表 | 云同步 |
|---|---|---|
| ![记一笔](docs/screenshots/add.png) | ![统计](docs/screenshots/stats.png) | ![同步](docs/screenshots/sync.png) |

## 演示辅助（仅 Debug 包）

```bash
# 灌入跨 3 个月的演示数据（本地 Room，随后可同步到服务端）
adb shell am broadcast -a com.example.yunzhangben.DEBUG_SEED -p com.example.yunzhangben

# 把当前会话改成已过期，验证冷启动回登录页
adb shell am broadcast -a com.example.yunzhangben.DEBUG_EXPIRE -p com.example.yunzhangben
```

## 当前边界

- 同步为**单向推送**：App 上传本地账单与删除墓碑，暂未做多设备拉取合并（`GET /bills` 已提供）。
- 分类与预算仅本地保存，不同步。
- 本地调试允许明文 HTTP（`usesCleartextTraffic=true`）；公网部署必须配 HTTPS。
