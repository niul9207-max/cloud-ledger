# 云账本 YunZhangBen

一个**能装、能跑、断网可用**的 Android 个人记账 App。本地 Room 优先，联网后通过 WorkManager 自动同步；界面用 Jetpack Compose 实现，统计图表用 Canvas 手绘。

## 功能

| 页面 | 说明 |
|---|---|
| 登录 | 本地 Mock 接口登录，Token 存 DataStore；冷启动校验过期时间，过期自动回登录页 |
| 首页统计 | 本月结余 / 收入 / 支出、预算进度、近 7 日折线、最近 5 条账单 |
| 账单 | Paging 3 分页 + 月份 / 分类筛选 + 备注搜索 + 空态 + 长按删除（墓碑） |
| 记一笔 | 金额键盘（分为单位存储）、支出/收入切换、分类、日期、备注、保存并同步 |
| 统计报表 | Canvas 环形图（分类占比）+ 折线图（日支出，标注极值）+ 多月切换 |
| 我的 · 云同步 | 待同步 / 已同步 / 失败计数、手动同步、分类管理、预算设置、退出登录 |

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

## 架构

```
Compose UI（6 页面）
        ↓ StateFlow / PagingData
ViewModel（Home / Bills / Add / Stats / Sync / Login）
        ↓
Repository（Bill / Category / Budget / Auth / SyncEngine）
        ↓                              ↓
Room（bill / category / budget）    Retrofit + OkHttp（Auth / Error / Mock 拦截器）
        ↓                              ↓
    本地数据库（唯一事实源）        DataStore（token / 过期时间 / 上次同步）
                                   WorkManager（联网约束 + 指数退避）
```

- **本地优先**：所有读写先落 Room，UI 通过 Flow / Paging 自动刷新；网络只负责同步。
- **同步状态机**：`PENDING(0) → SYNCING(1) → SYNCED(2)`，失败进入 `FAILED(3)` 并继续留在重试队列。
- **幂等**：每条账单生成唯一 `opId`，服务端按 `opId` 去重；重复同步不会产生重复账单。
- **墓碑删除**：删除只置 `deleted = 1` 并入队，服务端确认后本地物理删除。
- **双重同步**：WorkManager 负责后台重试（联网约束 + 指数退避）；App 启动 / 保存账单时前台立即补一次，避免等调度。
- **认证**：AuthInterceptor 注入 `Authorization`；ErrorInterceptor 捕获 401（或业务码 401）后清会话，UI 自动回登录页。

> 演示用 Mock 服务端由 OkHttp 拦截器实现，会读取真实网络状态：断网时直接抛 IOException，因此离线 / 联网行为与真实后端一致。替换 `ApiClient.BASE_URL` 并关闭 `mock` 即可接真实服务。

## 目录

```
app/src/main/java/com/example/yunzhangben/
├── data/
│   ├── db/          Room 三表、DAO、建库预置分类
│   ├── local/       SessionManager、SettingsStore（DataStore）
│   ├── model/       Bill / Category / Budget / 查询模型
│   ├── remote/      ApiService、拦截器、Mock 服务端、统一响应
│   ├── repository/  数据收口
│   └── sync/        SyncEngine（上传、墓碑、幂等）
├── di/              AppContainer（手动依赖注入）
├── ui/
│   ├── component/   卡片、状态徽章、环形图、折线图
│   ├── format/      分↔元、金额格式化
│   ├── page/        login / home / bills / add / stats / sync
│   ├── theme/       配色与排版
│   ├── AppRoot.kt   登录态门禁
│   └── MainScaffold.kt 底部导航 + NavHost
└── worker/          SyncWorker、SyncScheduler
```

## 运行

1. 用 Android Studio 打开项目根目录（Gradle JDK 选 Android Studio 自带 JBR 21）。
2. 项目已在 `gradle.properties` 锁定 `org.gradle.java.home=D:/Developweb/Andorid/jbr`，换机器请改成自己的 JBR 路径。
3. 模拟器 API 26+，执行：

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.yunzhangben/.MainActivity
```

4. 演示账号：**任意账号 / 密码 123456**。

## 测试

```bash
./gradlew test                     # 9 个 JVM 单测：金额格式化、拦截器、401、业务码、幂等
./gradlew :app:connectedDebugAndroidTest   # 5 个仪器测试：Room 查询、收支汇总、失败重试队列、墓碑、1000 条分页
```

## 构建产物

```bash
./gradlew :app:assembleRelease     # 已开启 R8（混淆 + 资源压缩），使用 debug 证书签名便于演示安装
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
# 灌入跨 3 个月的演示数据
adb shell am broadcast -a com.example.yunzhangben.DEBUG_SEED -p com.example.yunzhangben

# 把当前会话改成已过期，验证冷启动回登录页
adb shell am broadcast -a com.example.yunzhangben.DEBUG_EXPIRE -p com.example.yunzhangben
```

## 边界

- 服务端为本地 Mock，仅用于演示客户端完整链路；不包含真实账号体系与云端存储。
- 单账本、单币种；导入导出、多账本不在范围内。
