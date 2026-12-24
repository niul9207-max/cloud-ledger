# Cloud Ledger

Cloud Ledger（云账本）是一个**能装、能跑、断网可用、连真实服务端**的 Android 个人记账 App。本地 Room 优先，联网后同步到自建 Node 服务端；界面用 Jetpack Compose，统计图表用 Canvas 手绘。

## 组成

| 模块 | 说明 |
|---|---|
| 客户端 `app/` | Android（Kotlin + Compose + Room + Retrofit + WorkManager） |
| 服务端 `server/` | Node 24 + Express 5 + 内置 SQLite（`node:sqlite`），真实 HTTP 接口与落库 |
| 部署 `docs/云服务器部署.md` | 电脑本地运行、局域网真机、云服务器（Docker / systemd + Nginx + HTTPS） |
| 迭代计划 `docs/迭代计划.md` | S8–S13 已完成项、暂缓项与验收记录 |

## 功能

| 页面 | 说明 |
|---|---|
| 登录 | 调服务端 `POST /auth/login`，scrypt 存密码，HMAC token；Token 存 DataStore，冷启动校验过期时间；401 自动用 refreshToken 续期 |
| 首页统计 | 本月结余 / 收入 / 支出、预算进度、近 7 日折线、最近 5 条账单 |
| 账单 | Paging 3 分页 + 月份 / 分类筛选 + 备注搜索 + 空态 + 长按删除（墓碑）+ 5 秒撤销 + 账单详情 + 编辑 |
| 记一笔 | 金额键盘（分为单位存储）、支出/收入切换、分类、日期、备注、保存并同步 |
| 统计报表 | Canvas 环形图（支出/收入分类占比切换）+ 折线图（日支出，标注极值）+ 多月切换 + 日均/最大单笔指标 |
| 我的 · 云同步 | 待同步 / 已同步 / 失败计数、拉取合并（LWW 冲突策略）、手动同步、服务器地址、分类管理（自定义分类增删改）、预算设置、修改密码、关于版本、清空本地数据、退出登录 |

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
Room（bill / category / budget）    Retrofit + OkHttp（Auth / Error / DynamicBaseUrl / TokenAuthenticator）
        ↓                              ↓
    本地数据库（唯一事实源）        DataStore（token / 过期时间 / 服务器地址）
                                   WorkManager（联网约束 + 指数退避）
                                        ↓
                         Node 服务端（Express + SQLite）
                         POST /auth/login · POST /auth/refresh · POST /auth/password
                         GET|POST /bills · DELETE /bills/:cloudId
```

- **本地优先**：所有读写先落 Room，UI 通过 Flow / Paging 自动刷新；网络只负责同步。
- **同步状态机**：`PENDING(0) → SYNCING(1) → SYNCED(2)`，失败进入 `FAILED(3)` 并继续留在重试队列。
- **幂等**：每条账单生成唯一 `opId`，服务端按 `(user, opId)` 唯一约束 upsert，重复上传返回同一 `cloudId`。
- **拉取合并 / 冲突策略**：同步先拉取 `GET /bills`，按 `updateTime` 做 LWW 合并（时间相同以云端为准）；拉取到的新账单插入为已同步，云端已删则本地硬删；本地较新的同步账单标回 PENDING 重新推送。
- **墓碑删除 / 撤销**：删除只置 `deleted = 1` 并上传，服务端标记后本地物理删除；5 秒内撤销会在同步锁内按 `opId` 恢复或重建，并用更新的 `updateTime` 让服务端把 `deleted` 改回 `false`。
- **双重同步**：WorkManager 负责后台重试；App 启动 / 保存 / 删除时前台立即同步一次。
- **认证**：AuthInterceptor 注入 `Authorization`；ErrorInterceptor 捕获 401 后清会话，UI 自动回登录页。
- **服务器地址**：`我的 → 服务器地址` 可改，默认 `http://10.0.2.2:3000/`（模拟器访问宿主机）。

## 快速开始（电脑本地服务器 + 模拟器）

### 环境要求

| 项 | 要求 |
|---|---|
| JDK | 21（Android Studio 自带 JBR 或单独安装，Gradle 通过 `JAVA_HOME` 读取） |
| Android SDK | 安装 Platform 37.1 + Build-Tools；设 `ANDROID_HOME` 或用 Android Studio 打开工程自动生成 `local.properties` |
| Node | ≥ 24（服务端使用内置 `node:sqlite`，低版本无法启动） |
| 设备 | Android 模拟器（API 26+）或真机；需 `adb` |

### 步骤

```bash
# 0. 克隆
git clone https://github.com/niul9207-max/cloud-ledger.git
cd cloud-ledger

# 1. 启动后端（首次需要 npm install）
cd server
npm install
npm start
# 输出 listening on http://0.0.0.0:3000

# 2. 构建并安装客户端（另开终端，回到项目根目录）
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.yunzhangben/.MainActivity
```

> 无本机 Android 环境时，也可直接用 Android Studio 打开项目根目录运行 `app`（需 JDK 21）。

- 模拟器：默认地址 `http://10.0.2.2:3000/`，直接用。
- 真机（同一 WiFi）：`我的 → 服务器地址` 改成 `http://电脑局域网IP:3000/`，Windows 防火墙放行 3000。
- 云服务器：见 [docs/云服务器部署.md](docs/云服务器部署.md)，改地址为 `https://你的域名/`。

演示账号：**任意账号 / 密码 123456**（首次登录自动注册，之后按注册密码校验）。

## 服务端接口

统一响应壳：`{ "code": 0, "message": "ok", "data": ... }`，业务错误 `code != 0`，鉴权失败返回 HTTP 401。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/health` | 健康检查 |
| POST | `/auth/login` | 登录 / 首次自动注册，返回 token、refreshToken、userId、expireAt；同一 IP+账号 60 秒超过 10 次返回 429 |
| POST | `/auth/refresh` | 用 refreshToken 换新 token |
| POST | `/auth/password` | 登录后修改密码（校验原密码，scrypt 重存） |
| GET | `/bills?since=0` | 拉取当前用户账单（含 deleted 墓碑） |
| POST | `/bills` | 上传账单，按 `opId` 幂等 upsert；LWW：旧 `updateTime` 不覆盖新状态 |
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
├── scripts/backup.js          # SQLite 备份（npm run backup）
├── test/server.test.js
├── Dockerfile / docker-compose.yml / .env.example
.github/workflows/android.yml  # CI：服务端测试 + Android 单测/构建
docs/云服务器部署.md / docs/迭代计划.md
```

## 测试

```bash
cd server && npm test                      # 9 个服务端测试：登录/401/幂等/隔离/墓碑/参数/刷新与改密/LWW/限流
./gradlew test                             # 16 个 JVM 单测：金额、拦截器、业务码、DTO、合并策略、token 刷新
./gradlew :app:connectedDebugAndroidTest   # 5 个仪器测试：Room、汇总、重试队列、墓碑、1000 条分页
```

## 构建产物

```bash
./gradlew :app:assembleRelease             # R8 混淆 + 资源压缩，debug 证书签名便于演示安装
```

产物：`app/build/outputs/apk/release/app-release.apk`（约 1.9 MB）。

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

- 同步已支持**拉取合并（LWW 冲突策略）**：先 `GET /bills` 合并再上传；增量同步（`since`）尚未启用，每次全量拉取。
- 分类与预算仅本地保存，不同步。
- 本地调试允许明文 HTTP（`usesCleartextTraffic=true`）；公网部署必须配 HTTPS。
- 完整未实现清单见 `docs/迭代计划.md`。
