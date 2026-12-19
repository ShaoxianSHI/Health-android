# 健康 · Health Android

第三方 Garmin 健康信息展示应用：**粘贴你自己的 Garmin Connect Personal API Key，把佳明里能读到的健康与运动数据，用一个更清爽、更好读的界面展示出来。**

- 只读同步，不修改 Garmin 数据，不经过任何第三方服务器
- API Key 与访问令牌只保存在本机，使用 Android Keystore（AES-GCM）加密
- 底部导航：**健康 / 运动 / 日历**
- 外观：**Things 3 风格**（与 Gallery Android 的 Things 3 主题一致：分组灰底、白色圆角卡片、iOS 蓝强调色、悬浮胶囊底栏），界面以图标表达功能、尽量少用解释性小字
- 当前版本：`0.1.0`（可编译、可安装、已接通真实 Garmin 接口）

> 本项目是第三方应用，与 Garmin 没有关联，也不是医疗器械；展示内容不构成医疗建议。

## 当前已实现

- **接入**：首次启动引导页，粘贴 `GCDC_…` 个人 API Key，真实换取 24 小时访问令牌并验证连接
- **数据同步**：读取个人设置、每日汇总、睡眠、HRV、运动列表；按日期范围拉取与合并，支持离线快照
- **顶栏**：健康 / 运动 / 日历三页右上角在设置按钮左侧提供 Garmin Connect 跳转按钮（已安装 App 时直接打开，否则用浏览器打开 Garmin Connect 网页）
- **健康页**：今日三圆环（步数 / 身体电量 / 睡眠）、健康指标卡（静息心率、HRV、压力、呼吸、水分、强度分钟、血氧）、今日运动
- **身体电量详情**：日内电量曲线（可按住拖动查看各时间点）与睡眠 / 运动 / 压力等电量事件（按日按需加载）
- **运动详情**：按需补拉单次运动扩展数据（RPE、主观感受、最低心率、移动平均速度、强度分钟、预计饮水、海拔范围）；心率区间按个人配置显示阈值；GPS 轨迹预览
- **睡眠详情**：入睡 / 醒来时间、睡眠阶段与比例、评分构成（时长 / 压力 / 清醒 / 不安）、睡眠需求 / 基线 / 下一晚需求、午睡、睡眠心率 / 压力 / 呼吸、睡眠血氧（有数据时）
- **日历页**：Things 3 风格月历格 + 每日数据指示点、左右滑动切换月份并按需加载、选中日期的步数 / 睡眠 / 身体电量 / 当天运动
- **指标趋势**：点击健康指标或 HRV 进入 14 天柱状趋势与最低 / 平均 / 最高；心率 / HRV / 血氧 / 身体电量支持按日查看日内曲线
- **设置**：脱敏 Key、连接状态、图标化的立即同步 / 更换 Key / 断开连接；移除动态色彩设置，固定使用 Things 3 配色（深色跟随系统）
- **测试**：解析 / 快照 / 范围合并 / 格式化单元测试；可选的在线冒烟测试

文档：

- [初版设计方案](docs/00-初版设计方案.md)（数据流转与初始产品范围）
- [Garmin Personal API 调研](docs/01-Garmin-Personal-API-调研.md)
- [Things 3 界面改版与图标优先规范](docs/02-Things3-界面改版.md)（当前界面与视觉规范）

## 快速开始

环境与 Gallery Android 保持一致：

- JDK 21
- Android SDK `platforms;android-37.2`、`build-tools;37.0.0`
- 最低 Android 8.0（API 26），目标 API 36

```bash
# 构建 debug APK
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# 单元测试
./gradlew :app:testDebugUnitTest
```

安装后：

1. 在浏览器登录 [Garmin Connect 网页版](https://connect.garmin.com)，进入「帐户设置 › Personal API Key」创建 Key（只显示一次，立即复制）。
2. 在应用引导页粘贴完整 Key，点击「连接并同步」。
3. 首次会同步最近 30 天；之后打开应用会先显示本机快照，再静默刷新。

> v0.1 只连接 Garmin 国际区接口 `personal.connectapi.garmin.com`。Garmin 中国大陆区账号使用独立端点，目前不在支持范围内。
> Key 具有有效期（30 天 / 90 天 / 180 天 / 1 年），过期后应用会提示重新创建并更换。

### 在线冒烟测试（可选）

默认测试不会访问网络。设置环境变量后会额外验证真实接口（不打印 Key、Token 或健康数值）：

```bash
GARMIN_PERSONAL_API_KEY='GCDC_...' ./gradlew :app:testDebugUnitTest \
  --tests '*GarminLiveSmokeTest' --rerun-tasks
```

## 技术栈

- Kotlin 2.4.21、AGP 9.5.1、Gradle 9.9.2
- Jetpack Compose + Material 3（BOM 2026.11.01），单 Activity
- 协程 + `StateFlow`，手写依赖容器与 `ViewModelProvider.Factory`
- `HttpURLConnection` + `org.json`：Garmin 客户端不依赖 Android SDK，便于 JVM 测试
- Android Keystore + SharedPreferences：加密保存 API Key / Token
- 应用私有 JSON 快照：v0.1 离线缓存（后续范围扩大时迁移 Room）
- 主题：固定 Things 3 配色 / 字号 / 圆角（浅色、深色跟随系统），不再使用动态取色

没有引入 Hilt、Navigation Compose、Room、WorkManager：v0.1 只有一条数据链路和三个根页面，保持依赖最少；引入时机见设计文档路线图。

## 工程结构

```text
app/src/main/java/io/github/shaoxianshi/health/
├── HealthApplication.kt          # AppContainer（手动依赖）
├── MainActivity.kt
├── core/
│   ├── model/HealthModels.kt     # UserProfile / DailyHealth / SleepRecord / HRV / ActivityRecord / Snapshot
│   └── data/
│       ├── garmin/GarminApi.kt   # Token 交换 + 只读 GET
│       ├── garmin/GarminParser.kt
│       ├── HealthRepository.kt   # 唯一数据入口：凭据、刷新、范围分片、合并、缓存
│       ├── cache/SnapshotCache.kt + SnapshotCodec.kt
│       └── settings/CredentialStore.kt
└── ui/
    ├── HealthApp.kt              # 主题、阶段路由、Things 3 悬浮胶囊底栏、全屏覆盖层
    ├── HealthViewModel.kt        # 单一 UiState + 同步互斥 + 日期/月份选择
    ├── onboarding/ health/ sports/ calendar/ metric/ settings/
    ├── components/               # Things 3 卡片、顶栏、迷你趋势、图标重试横幅等
    └── theme/                    # Things 3 配色 / 字体 / 形状、指标色、格式化函数
```

## 数据与安全

- 应用只申请 `INTERNET` 权限；不读取定位、相册、通知，也不下载原始 FIT 文件或 GPS 轨迹（运动列表里的起终点经纬度只解析，不写入快照、不进界面、不用于地图）。
- API Key 与访问令牌使用 Android Keystore 的 AES-GCM 密钥加密，`allowBackup=false`，卸载即清除。
- 明文凭据不会进入日志、崩溃信息或 UI；设置页只显示脱敏后的 Key（如 `GCDC_7c2e…91ab`）。
- 健康快照保存在应用私有目录 `files/health_snapshot.json`，不参与系统备份。
- 仓库中不包含任何真实 API Key、Token 或个人健康数据；测试使用手工构造的匿名 fixture。

## 路线图

- **v0.2**：Room 长期缓存、心率 / 压力 / 身体电量日内曲线、睡眠与运动详情补全、WorkManager 周期同步、错误状态细化
- **v0.3**：体重 / 体脂 / 健身年龄 / 血氧等扩展指标、周报月报、可配置卡片与导航、更多语言
- **后续评估**：Garmin 中国大陆区端点、导出 / 备份、桌面端

## 许可证

[MIT](LICENSE)
