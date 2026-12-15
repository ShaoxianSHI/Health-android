# Garmin Connect Personal API 调研与接入记录

> 调研日期：2026-12-14  
> 适用版本：健康 Android v0.1  
> 说明：本文只记录接口行为、字段结构与接入决策，不包含任何真实 API Key、Token、账号标识或个人健康数值。

---

## 1. 结论摘要

- Garmin 在 2026 年开放了 **Garmin Connect Personal API**：用户在 Garmin Connect 网页版自行创建 Personal API Key（`GCDC_…`），用于读取**自己的** Garmin Connect 数据。
- **Key 不能直接调用数据接口**：先用 `Authorization: ApiKey <key>` 调 Token 端点换取访问令牌，再用 `Authorization: Bearer <token>` 调数据接口。
- Token 有效期 **24 小时**，**没有 refresh token**；过期后重新用 Key 换即可。数据接口全部为只读 GET。
- 国际区 Base URL：`https://personal.connectapi.garmin.com`。Garmin 中国大陆区账号使用独立端点；截至调研时社区实测大陆区令牌交换失败，v0.1 只支持国际区。
- 本次用测试 Key 实测连通：Token、个人设置、每日汇总、睡眠摘要、HRV、运动列表均返回 200 并成功解析；另外手工验证了全天心率、身体电量报告、血氧适应、VO2max、健康活动汇总、睡眠单日详情等端点。

---

## 2. 认证

### 2.1 获取 Key

1. 浏览器登录 [Garmin Connect 网页版](https://connect.garmin.com)。
2. 右上角头像 → 帐户设置（Account Settings）→ **Personal API Key**。
3. Create Key，接受条款，选择有效期（30 / 90 / 180 天或 1 年）。
4. Key 只显示一次，立即复制保存；丢失只能删除重建。
5. 可随时在网页版删除 Key；删除后关联 Token 立即失效。

Key 形态：`GCDC_…`，约 128 个 ASCII 字符，包含 `-`、`.`、`+` 等字符。复制时可能带入首尾空白或换行，客户端连接前会去掉所有空白字符。

### 2.2 换取访问令牌

```http
POST /personalapitoken-service/personal-api/personal-api-key/token
Host: personal.connectapi.garmin.com
Authorization: ApiKey <GCDC_...>
```

- 成功：`200`，`Content-Type: text/plain`，响应体是**原始 JWT 字符串**（不是 JSON）。
- JWT payload 内含 `exp`（秒级 Unix 时间戳），客户端据此计算到期时间；解析失败时按 23 小时保守处理。
- 响应头包含 `Cache-Control: no-cache, no-store, private`。
- 失败：无效 Key 通常 `401`，响应体为空；客户端映射为 `InvalidApiKey` / `SessionExpired`。
- 过期或撤销后重新调用同一端点换取新 Token 即可，无需保存 refresh token。

### 2.3 调用数据接口

```http
GET /<service>/<path>?...
Host: personal.connectapi.garmin.com
Authorization: Bearer <jwt>
Accept: application/json
```

- 响应均为 JSON；`Accept: application/json` 对 JSON 接口有效。
- 若未来接入 FIT / ZIP 下载，应使用 `Accept: */*`（`application/json` 会导致 406）。
- 实测响应头不返回速率限制信息（无 `X-RateLimit-*`）。

### 2.4 客户端实现（`GarminApi.kt`）

| 项 | 实现 |
|---|---|
| 连接 / 读取超时 | 15s / 30s |
| 重定向 | 不跟随（`instanceFollowRedirects = false`）；避免 Authorization 头被带到其他主机 |
| Token 缓存 | `CredentialStore` 加密保存；按 Key 的 SHA-256 指纹绑定；剩余 < 5 分钟提前换新 |
| 401/403 处理 | 数据请求 401/403 → 强制换一次 Token 重试一次 → 仍失败抛 `SessionExpiredException` |
| 错误归一化 | `InvalidApiKey` / `Unauthorized` / `RateLimited` / `Network` / `Server` / `Parse` / `Unknown` |
| 日志 | 不打印请求头、响应体或 Token |
| 依赖 | 仅 `java.net.HttpURLConnection` + `org.json`，无 Android 依赖，可在 JVM 单元测试直连真实接口 |

---

## 3. 本次实测结果

测试时间：2026-12-14（UTC+8 晚间）。测试 Key 由需求方提供，**未写入仓库**。

### 3.1 已接入并实测通过的接口

| 端点 | 方法 | 实测 | 客户端 | 说明 |
|---|---|---|---|---|
| `/personalapitoken-service/personal-api/personal-api-key/token` | POST | 200，纯文本 JWT | `exchangeToken` | 测试 Key 有效；JWT 可解析 |
| `/userprofile-service/userprofile/settings` | GET | 200 | `fetchProfile` | 返回时区（`Asia/Hong_Kong` 类 IANA 时区字符串）、`measurementSystem`、`firstDayOfWeek.dayName` 等 |
| `/usersummary-service/v2/dailysummaries?startDate&endDate` | GET | 200 | `fetchDailySummaries` | 返回 30 天范围内可得的多日汇总，结构为 `{ "data": [...] }` |
| `/sleep-service/sleep/dailySleepSummariesByDate?startDate&endDate` | GET | 200 | `fetchSleep` | 返回数组；按醒来日期 `calendarDate` 归档；含评分、阶段、睡眠需求、睡眠心率 / 呼吸 / 压力 |
| `/hrv-service/hrv/daily/{from}/{to}` | GET | 200 | `fetchHrv` | 返回 `{ "hrvSummaries": [...] }`；含 lastNightAvg、weeklyAvg、baseline、status、feedbackPhrase |
| `/activitylist-service/activities/search/activities?start&limit&startDate&endDate` | GET | 200 | `fetchActivities` | 返回数组；每条约 100 个字段，列表即含心率区间、训练效果、负荷、身体电量影响等，无需再查详情 |
| `/wellness-service/wellness/dailyHeartRate?date=` | GET | 200 | `fetchHeartRateSeries`（待 UI 接入） | 返回 `heartRateValues`：`[[epochMillis, bpm], ...]`，全天采样 |

**在线冒烟测试**（`GarminLiveSmokeTest`）验证了 Token、profile、最近 7 天 daily / sleep / hrv 和最近活动列表；2026-12-14 运行通过。

### 3.2 手工验证可用、v0.1 未接入的端点

| 端点 | 实测 | 后续用途 |
|---|---|---|
| `/wellness-service/wellness/bodyBattery/reports/daily?startDate&endDate` | 200，返回每日对象：`charged`、`drained`、`bodyBatteryValuesArray`、`bodyBatteryActivityEvent` | 日内身体电量曲线、睡眠 / 运动事件对电量的影响 |
| `/wellness-service/wellness/daily/spo2acclimation/{date}` | 200 | 血氧趋势；注意实测账号该响应 `averageSpO2` 等字段为 `null`，仅 `spO2HourlyAverages` 含环境 / 海拔字段 |
| `/metrics-service/metrics/maxmet/daily/{from}/{to}` | 200，`[]` | VO2max / 健身指标；无数据时为空数组，不能当错误 |
| `/wellnessactivity-service/activity/summary/range/{from}/{to}` | 200，`[]` | 健康活动（非运动）汇总；无数据时为空数组 |
| `/sleep-service/sleep/dailySleep?date=` | 200 | 单晚详情；与 range 端点字段基本一致，单日端点没有午睡明细 |
| `/sleep-service/sleep/dailySleepSummariesByDate?startDate&endDate&…`（单日） | 200 | 返回额外包含 `dailyNapDTOS`、呼吸紊乱等级等字段 |

### 3.3 范围上限（社区实测，客户端保守分片）

Garmin 官方 FAQ / Swagger 未完整标明每个端点的最大范围；以下来自社区对真实接口的实测（November 2026），客户端采用更保守的分片：

| 端点 | 社区实测上限 | 客户端分片 |
|---|---|---|
| daily summaries | 180 天 | 90 天 / 次 |
| sleep summaries | 31 晚 | 30 天 / 次 |
| HRV daily | 365 天 | 180 天 / 次 |
| body battery 报告 | 31 天 | 暂未接入（v0.2 按 30 天） |
| steps / stress 统计 | 28 天 | 暂未接入 |
| hydration 统计 | 31 天 | 暂未接入 |
| activity search | 每页最多 100 条（`limit=100`） | 60 天 / 次，每次 `limit=100`，满页按 `start` 翻页（单片最多 5 页） |

超出上限可能返回 400，个别端点 500。客户端对范围做确定性切片，并保持相邻切片首尾相接（见 `splitRange` 测试）。

### 3.4 社区反馈的已知问题

- 2026 年 11 月有 Garmin 论坛用户反馈账号状态正常但 Token 端点返回 401，官方客户端同样失败；属于账号 / 服务端侧问题，应用只能显示“Key 无效或已过期”并提示重新创建 / 稍后再试。
- Garmin 中国大陆区账号使用 `personal.connectapi.garmin.cn` 类端点；社区 2026-10 实测令牌交换返回 HTTP 526 / `TOKEN_EXCHANGE_FAILED`。因此 v0.1 不提供区域切换，避免把大陆 Key 发到国际端点。

---

## 4. 实测响应结构与解析要点

### 4.1 个人设置

```json
{
  "displayName": "…",
  "preferredLocale": "zh_CN",
  "measurementSystem": "metric",
  "firstDayOfWeek": { "dayId": 2, "dayName": "sunday", "sortOrder": 2 },
  "timeZone": "Asia/Hong_Kong"
}
```

- `displayName` 实测是 UUID 形态，不适合展示给用户；v0.1 不显示昵称 / 头像。
- `firstDayOfWeek` 用 `dayName` 解析为 `DayOfWeek`；缺失时回退周一。
- `measurementSystem` 为 `metric` 时用公里 / 米，`statute_us` / `imperial` 时用英里 / mph。

### 4.2 每日汇总（`data` 数组）

实测字段（全部按可空解析）：

```json
{
  "calendarDate": "YYYY-MM-DD",
  "movement": {
    "steps": { "goal": 3250, "value": 2208, "distanceInMeters": 1778.0 },
    "floorsAscended": { "goal": 10, "value": 3 },
    "floorsDescended": { "value": 1 }
  },
  "calories": { "burnedResting": 1543, "burnedActive": 335, "burnedTotal": 1878 },
  "heartRate": { "minValue": 50, "maxValue": 150, "restingValue": 51 },
  "stress": {
    "avgLevel": 38, "maxLevel": 92, "qualifier": "balanced",
    "restDurationInMillis": 26580000,
    "lowStressDurationInMillis": 7140000,
    "mediumStressDurationInMillis": 19320000,
    "highStressDurationInMillis": 3300000
  },
  "bodyBattery": { "minValue": 22, "maxValue": 84, "chargedValue": 53, "drainedValue": 62, "latestValue": 22 },
  "respiration": { "avgValue": 16, "minValue": 7, "maxValue": 23 },
  "hydration": { "goalInMl": 3173, "consumedInMl": 0 },
  "intensityMinutes": { "goal": 150, "moderate": 2, "vigorous": 21 },
  "pulseOx": { "avgAltitudeInMeters": 50.0 }
}
```

要点：

- 上述数值均为**结构示例**，不代表任何真实账号。
- `stress` 的时长字段为毫秒，解析时四舍五入到分钟。
- `pulseOx` 在实测响应里没有 `averageSpO2` / `lowestSpO2`，只有海拔；不能假设该对象存在就代表有血氧数据。
- `bodyBattery` 的 `latestValue` 可能随时间变化（同一天多次请求结果不同）；UI 每次同步覆盖当天记录。
- 当日汇总可能在凌晨较早时段就返回对象，但字段可能不完整；所有字段独立可空。
- **高强度分钟**：`intensityMinutes.moderate` / `vigorous` 为两个分量；客户端保存原始值，首页展示当日原始和（中等 + 高强度），周目标进度按 Garmin 规则 `moderate + 2 × vigorous` 计算。⚠️ 待 v0.2 对照 Garmin Connect 官方周数值核实接口字段是否已经折算，目前属于已知待核对项。

### 4.3 睡眠摘要

实测为数组，每个元素包含：

| 字段 | 解析 | 说明 |
|---|---|---|
| `calendarDate` | `date` | 醒来日期（不是入睡日期） |
| `sleepScores.overall.{value, qualifierKey}` | `score`, `scoreQualifier` | 总评分 0–100 与等级；实测等级为 `FAIR` 等，映射为中文 |
| `sleepTimeSeconds` | `totalMinutes` | 实际睡眠秒 → 分钟（四舍五入） |
| `deepSleepSeconds` / `lightSleepSeconds` / `remSleepSeconds` / `awakeSleepSeconds` | 各阶段分钟 | 阶段条与图例 |
| `napTimeSeconds` | `napMinutes` | 午睡；v0.1 只入库，UI 暂未单独展示 |
| `sleepStartTimestampLocal` / `sleepEndTimestampLocal` | `start` / `end` | **本地墙上时间编码成 UTC 毫秒**，按 UTC 取 `LocalDateTime` 得到 01:05 这类墙上时间 |
| `sleepNeed.actual` | `needMinutes` | 睡眠需求（分钟） |
| `avgHeartRate` / `avgSleepStress` / `averageRespirationValue` | 同名 Double | 睡眠心率、压力、呼吸 |
| `awakeCount` | `awakeCount` | 清醒次数 |

- 同一晚只在醒来日期出现一次；`dailySleepSummariesByDate` 和 `dailySleep` 的 `calendarDate` 都是醒来日期。
- `sleepNeed` 是嵌套对象，`actual` 为睡眠需求分钟数，`baseline` 是基线；`nextSleepNeed` 是次日建议，v0.1 不展示，避免与“睡眠需求”混淆。

### 4.4 HRV

```json
{
  "hrvSummaries": [
    {
      "calendarDate": "YYYY-MM-DD",
      "weeklyAvg": 40,
      "lastNightAvg": 46,
      "lastNight5MinHigh": 85,
      "baseline": { "lowUpper": 36, "balancedLow": 37, "balancedUpper": 45, "markerValue": 0.4375 },
      "status": "BALANCED",
      "feedbackPhrase": "HRV_BALANCED_6"
    }
  ]
}
```

- 某些日期 `lastNightAvg` 可为 `null`；`feedbackPhrase` 是英文枚举，v0.1 不直接展示，只展示 `status` 映射的中文（均衡 / 失衡 / 偏低 / 较差 / 暂无）。
- 基线只入库，v0.1 用于详情页扩展与 HrvBaseline 辅助方法，首页/日历暂未单独画基线区间。

### 4.5 运动列表

实测列表元素约 100 个字段，v0.1 解析并在详情展示的字段：

| 分组 | 字段 | 备注 |
|---|---|---|
| 标识 | `activityId`, `activityName`, `activityType.typeKey`, `activityType.typeId` | 名称可能是中文“骑行”等；UI 名称等于类型标签时不重复显示 |
| 时间 | `startTimeLocal`, `beginTimestamp` | `startTimeLocal` 是 `yyyy-MM-dd HH:mm:ss` 无时区字符串，按墙上时间直接解析；`beginTimestamp` 为备用毫秒值 |
| 距离 / 时长 | `distance`（米）, `duration`, `movingDuration`, `elapsedDuration`（秒） | 无距离运动（如力量训练）字段缺失或为 0 |
| 速度 | `averageSpeed`, `maxSpeed`（m/s） | 跑步 / 步行显示配速，骑行等显示 km/h 或 mph |
| 心率 | `averageHR`, `maxHR`, `hrTimeInZone_1..5`（秒） | 5 个区间秒数直接来自列表；全 0 时详情隐藏心率区间卡 |
| 消耗 / 负荷 | `calories`, `bmrCalories`, `activityTrainingLoad`, `differenceBodyBattery` | `differenceBodyBattery` 为运动对身体电量的影响（负数） |
| 训练效果 | `aerobicTrainingEffect`, `anaerobicTrainingEffect`（0–5）, `trainingEffectLabel` | label 为 `RECOVERY` / `TEMPO` 等；有氧优先展示 label，缺失回退区间描述 |
| 地形 / 其他 | `elevationGain`, `elevationLoss`, `averageRunningCadenceInStepsPerMinute` / `averageBikeCadence`, `avgPower`, `normPower`, `locationName`, `startLatitude`, `startLongitude` | 缺失则详情不显示对应格；坐标字段仅解析不入快照、不展示 |
| 收藏 / PR | `isFavorite`, `favorite`, `isPR`, `pr` | v0.1 未展示 |

要点：

- 列表端点支持 `startDate` / `endDate` / `start` / `limit`；实测按日期过滤生效（`limit=100` 可超过 20 条）。
- `trainingEffectLabel` 与数值区间描述不是同一维度：例如有氧 1.4 的 label 可以是 `RECOVERY`（恢复），区间描述是“维持水平”；UI 只展示一个，避免冲突。
- `startLatitude` / `startLongitude` 只在有 GPS 的运动中出现；无 GPS 的运动缺省。
- 详情接口 `/activity-service/activity/{id}` 与 `/details` 流（服务端降采样）存在但 v0.1 未接入；列表字段已足够支撑当前详情页。

### 4.6 全天心率（已封装）

```json
{
  "calendarDate": "YYYY-MM-DD",
  "maxHeartRate": 106,
  "minHeartRate": 48,
  "restingHeartRate": 55,
  "heartRateValues": [[1797091200000, 60], [1797091320000, 62]]
}
```

- 时间戳为 epoch 毫秒，值可能为 `null` 或稀疏（佩戴时段）；解析时跳过空值。
- v0.1 未调用该接口；v0.2 用于健康详情的日内曲线。

---

## 5. 客户端映射与错误处理

### 5.1 领域模型

| 领域模型 | 源端点 | 关键字段 |
|---|---|---|
| `UserProfile` | profile settings | `timeZoneId`, `measurementSystem`, `locale`, `firstDayOfWeek` |
| `DailyHealth` | daily summaries | 步数/目标/距离、楼层、热量、心率、压力（均值/最高/分级/四段分钟）、身体电量、呼吸、水分、强度分钟、血氧（可空） |
| `SleepRecord` | sleep summaries | 醒来日期、评分/等级、总时长、深/浅/REM/清醒/午睡分钟、开始/结束墙上时间、睡眠需求、平均心率/压力/呼吸、清醒次数 |
| `HrvRecord` | hrv daily | 日期、昨夜均值、周均、5 分钟最高、基线低/均衡上下界、状态、反馈枚举 |
| `ActivityRecord` | activity search | ID、名称、类型、开始时间、时长、距离、热量、心率、负荷、训练效果、5 区间秒数、身体电量影响、爬升、速度、步频/踏频、功率、位置名 |
| `HealthSnapshot` | 聚合 | profile + 四类列表 + `loadedRanges` + 范围边界 + `syncedAtMillis` |

所有 Garmin 字段读取通过可空辅助函数（`obj/str/int/long/dbl`），空值、缺失、类型不符都回退为 `null`，不抛异常。

### 5.2 异常到用户文案

| 异常 | 触发 | 引导页文案 | 主界面文案 |
|---|---|---|---|
| `InvalidApiKey`（Token 端点 400/401/403/526） | Key 无效、过期、区域不符 | 这个 API Key 无效或已过期… | — |
| `SessionExpiredException` | 数据请求 401 重试后仍失败 / 换 Token 失败 | 顶部提示：API Key 已失效或已过期… | 清凭据回引导页 |
| `Network` | `IOException` | 无法连接 Garmin，请检查网络后重试。 | 同左，保留缓存 |
| `RateLimited`（429） | 请求过频 | 请求过于频繁，请稍后再试。 | 同左 |
| `Server`（5xx） | Garmin 服务异常 | Garmin 服务暂时不可用，请稍后重试。 | 同左 |
| `Parse` | JSON 结构不符 | Garmin 返回了无法识别的数据，请稍后重试。 | 同左 |
| `Unknown` | 其他 HTTP 错误 | 同步失败（Garmin 返回 xxx）… | 同左 |

### 5.3 日期 / 时区 / 单位

- 所有“日”的归属用 Garmin 账号时区的本地日期，不使用设备时区。例：账号时区 `Asia/Hong_Kong`，设备在 UTC 时，首页“今天”仍按香港日期。
- 同步时间戳（`syncedAtMillis`）用设备当前时间毫秒，展示时转账号时区。
- 睡眠开始 / 结束用 UTC 读取墙上时间字段，不做时区转换。
- 公制：公里、米、km/h、cm；英制：英里、英尺、mph、英寸；体重接口使用克（v0.1 未接入）。
- 配速换算：`秒/单位 = 单位米数 / 平均速度(m/s)`（公制 1000，英制 1609.344）。

---

## 6. 隐私与凭据处理

- 测试 Key 仅在需求方会话与在线冒烟测试的环境变量中出现，**不写入仓库、文档、fixture、日志或 APK**。
- Live smoke 测试只打印各接口返回条数和时区名，不打印 Key、Token、账号标识或任何健康数值。
- 测试 fixture 全部为手工构造的匿名数据，结构与真实响应一致。
- 应用内 Key / Token 用 Android Keystore 加密；设置页只展示 `maskApiKey` 的前 9 位 + 后 4 位。
- 应用只申请 `INTERNET`，不申请定位 / 存储 / 通知权限；不下载 FIT 或 GPS 轨迹。

---

## 7. 参考来源

- Garmin Connect Personal API 官方页：<https://developer.garmin.com/gc-developer-program/personal/>
- Garmin Connect Personal API FAQ：<https://developer.garmin.com/gc-developer-program/personal/personal-faq/>
- Garmin Connect Personal API Swagger 文档：<https://developer.garmin.com/gc-developer-program/personal/swagger-docs/>
- Garmin 官方示例客户端（Python）：<https://github.com/garmin/connect-personal-api-python>
- 社区接口行为笔记（范围上限、端点差异、单位与时间格式）：<https://github.com/hannta/garmin-connect-personal-api-mcp/blob/main/docs/garmin-api-notes.md>
- Garmin 支持：Using Garmin Connect Personal API

---

## 8. 待办与后续验证

1. 用真实账号对照 Garmin Connect 官方数值，确认 `intensityMinutes` 的两个字段是否已经按 2 倍折算。
2. 接入日内曲线：全天心率、身体电量报告（`bodyBatteryValuesArray` + `activityEvents`）、压力日内数据（如接口可用）。
3. 接入睡眠午睡与呼吸明细；评估单日详情接口与 range 端点的字段差异是否值得多发一次请求。
4. 评估夜览睡眠时间线：Personal API 当前公开响应没有逐阶段时间线；后续如需要，应评估 FIT 文件解析（体积、隐私与复杂度）或放弃该视图。
5. 观察 Garmin 对中国大陆区端点的支持进展；在官方可用前不开放区域切换。
6. 为 API 响应结构变化增加“fixture 快照测试 + 在线冒烟测试”双重防护。
