# 交接文档 · Cloud Ledger

- 更新：2026-12-23
- 基线 commit：`d8cec47`（本交接文档单独提交，工作区 clean）
- 当前阶段 / 目标：客户端 + 真实服务端主体完成（S0–S13），本轮验收通过；下一批为未做的体验/同步/安全扩展。

## 已完成

### 客户端主体（本次已验证 @d8cec47）
- 六页面：登录、首页统计、账单（Paging 3 + 月份/分类筛选 + 备注搜索 + 空态）、记一笔（自绘数字键盘，金额 Long 存分）、统计报表、我的·云同步
- 账单增强：账单详情页、编辑账单（保留 opId/cloudId，更新后置 PENDING）、长按删除墓碑、删除后 5 秒撤销（同步 Mutex 内按 opId 恢复/重建）
- 分类：自定义分类增删改（名称/收支类型/emoji 图标），分类下有账单时禁止删除
- 统计：Canvas 环形图（分类占比，支出/收入切换）/折线图（极值标注，空数据兜底）；日均支出、最大单笔指标
- 同步：Room 唯一事实源；状态机 PENDING→SYNCING→SYNCED / FAILED；先拉取 `GET /bills` 合并（LWW，按 updateTime，时间相同云端赢）再上传；opId 幂等；墓碑删除；手动/启动/保存/删除即时同步 + WorkManager 联网约束与指数退避
- 账号：登录/首次自动登录注册、scrypt 密码、HMAC token（7 天）存 DataStore、冷启动过期门禁、401 清会话回登录页、refreshToken 自动续期（TokenAuthenticator 重放请求）
- 设置：服务器地址运行时切换、修改密码、关于版本、清空本地数据、退出登录
- 工程：单 Activity + Compose Navigation、手动 DI AppContainer、R8 Release；`docs/迭代计划.md` 记录 S8–S13 与暂缓项

### 服务端（本次已验证 @d8cec47）
- Node 24 + Express 5 + `node:sqlite`：`server/src/app.js`、`db.js`、`auth.js`、`index.js`
- 接口：`POST /auth/login`（登录/自动注册，scrypt）、`POST /auth/refresh`、`POST /auth/password`（改密）、`GET /bills?since=`、`POST /bills`（LWW 幂等 upsert，支持较新时间戳撤销删除）、`DELETE /bills/:cloudId`、`GET /health`
- 账号隔离、参数校验、登录限流（IP+账号 60 秒 10 次，超限 429）、请求日志、SQLite WAL、备份脚本 `npm run backup`（VACUUM INTO 到 `server/backups/`）

### 验证结果
- 服务端测试：`cd server && npm test` → 9/9 通过（本次已验证 @d8cec47）
- Android JVM 单测：`./gradlew :app:testDebugUnitTest` → 16/16 通过（本次已验证 @d8cec47：金额/拦截器/DTO/合并策略/token 刷新）
- 仪器测试：`./gradlew :app:connectedDebugAndroidTest` → 5/5 通过（上次验证 @d8cec47，本轮未重跑，需模拟器）
- 构建：Debug APK 21MB、Release APK 1.9MB（R8），均已构建成功
- 模拟器实测（电脑本地服务端 `http://10.0.2.2:3000/`）：编辑 66→88 详情即时刷新且服务端落库；删除→撤销后服务端 deleted 0→1→0；新增分类 Coffee 成功；统计切收入显示整圆 100%；外部设备上传 123.45 账单后客户端同步拉取成功（状态 2、cloudId 一致）

## 未验证 / 风险
- 云服务器部署未执行：按要求暂缓，仅本地联调；Dockerfile / compose / Nginx + HTTPS 文档未在真实 VPS 验证
- 仪器测试本轮未重跑（仅上次 5/5，需启动模拟器）
- 冲突策略为 LWW + 全量拉取（since 固定 0），未做增量同步；多设备同时修改的极端并发未压测
- 分类、预算仅本地 Room，不同步；跨设备看不到对方的分类/预算
- 服务端为单机 SQLite，未做多实例/高可用；登录自动注册仅适合演示
- Mock / 写死数据 / 未接真实服务的部分：无（服务端为真实 Node+Express+SQLite）。仅 Debug 包有 `DEBUG_SEED` / `DEBUG_EXPIRE` 广播用于演示，不参与正式流程；本地调试允许明文 HTTP，上线需 HTTPS

## 下一步（按优先级）
1. 批量选择删除 + 日期/金额区间筛选
   验收：账单页可多选删除并同步墓碑；按日期/金额区间筛选结果正确
2. 同步历史页 + 单条失败原因/重试
   验收：同步页能看到每次同步记录、失败条目原因并可单独重试
3. 分类与预算同步到服务端
   验收：同一账号两台设备登录后看到相同分类与预算
4. 分类预算、预算历史、超支通知
   验收：可按分类设预算并展示进度；可查历史月份；超支有提醒
5. 账单图片附件、周期记账、标签、导入导出 CSV、多账本、多币种
   验收：新增对应入口，数据落 Room 并参与同步/导入去重
6. 深色模式、多语言、记账提醒、桌面小组件
   验收：切换深色全页面可读；提醒按时通知；组件显示本月支出
7. 安全与适配：SQLCipher、凭据加密、接口签名、隐私政策、平板/无障碍、冷启动优化、覆盖率/崩溃监控/正式签名/Hilt
   验收：对应测试/检查通过并记录证据
8. 真云服务器部署（用户暂缓）：按 `docs/云服务器部署.md` 上云并验证 HTTPS
   验收：`https://域名/health` 返回 ok，App 改地址后登录同步成功

## 关键文件 / 命令
- 项目根：`D:\opencode\yunzhangben`
- `README.md`（架构/运行/接口）、`docs/迭代计划.md`（S8–S13 与暂缓项）、`docs/云服务器部署.md`
- 客户端：`app/src/main/java/com/example/yunzhangben/`（`ui/page/{home,bills,add,detail,stats,sync,category,login}`、`data/{db,local,remote,repository,sync}`、`worker/`、`di/AppContainer.kt`）
- 服务端：`server/src/`、`server/test/server.test.js`、`server/scripts/backup.js`
- 产物：`app/build/outputs/apk/debug/app-debug.apk`、`app/build/outputs/apk/release/app-release.apk`
- 启动：`cd server && npm start`；自测：`cd server && npm test`、`./gradlew :app:testDebugUnitTest --no-daemon`、`./gradlew :app:connectedDebugAndroidTest --no-daemon`
- 构建：`./gradlew :app:assembleDebug --no-daemon`、`./gradlew :app:assembleRelease --no-daemon`
- 模拟器/真机地址：默认 `http://10.0.2.2:3000/`（模拟器）；我的 → 服务器地址可改
- 演示账号：任意账号 / 密码 `123456`（首次登录自动注册）
- 调试：`adb shell am broadcast -a com.example.yunzhangben.DEBUG_SEED -p com.example.yunzhangben` 灌演示数据

## 决策与坑
- 本地优先：Room 是唯一事实源；UI 只读 Flow/Paging；同步失败保留 FAILED 在重试队列
- 幂等：客户端生成 UUID opId；服务端 (user_id, op_id) 唯一约束 upsert，cloudId 确定性哈希；重复上传返回同一 cloudId
- 撤销删除竞态：删除会立刻同步并可能硬删本地；撤销必须在 SyncEngine Mutex 内按 opId 恢复/重建并写更大 updateTime，服务端 LWW 才会把 deleted 改回 0
- 冲突策略：LWW 按 updateTime，时间相同云端赢；服务端 upsert 用 `WHERE excluded.update_time >= bills.update_time`
- 认证：AuthInterceptor 注入 token、TokenAuthenticator 401 自动刷新、ErrorInterceptor 兜底清会话；刷新接口用独立无鉴权 Retrofit，避免递归
- 图表不引第三方库，Canvas 手绘；环形图百分比用最大余数法凑 100%
- compileSdk 37.1 / targetSdk 36（AndroidX 2026 依赖要求）；未用 Hilt，用手动 AppContainer
- `gradle.properties` 为低内存机器设为 1GB 进程内 Kotlin 编译（`kotlin.compiler.execution.strategy=in-process`）；构建时 JVM OOM 需先关内存占用大的程序
- 服务端备份 Docker 卷在 `/data`；本地库 `server/data/yunzhangben.db`（已 gitignore）

## 环境 / 外部状态
- 后端与模拟器均已停止；重新启动后端：`cd D:\opencode\yunzhangben\server && npm start`（监听 3000，需 Node ≥24）
- 模拟器启动：`D:/Developweb/A-sdk/emulator/emulator.exe -avd Pixel_6`
- 本地服务端数据库：`server/data/yunzhangben.db`（不随 git 提交；当前保留本地测试数据）
- 无密钥写入本文件；`TOKEN_SECRET` 默认仅开发用，上线前必须改
