# 技术实现详解

本文面向希望阅读、评审或继续开发 ExamSignalScanner 的开发者。它说明当前 `0.1.0` 版本真实存在的实现，不把规划功能写成已经完成的功能。

## 1. 设计目标与边界

项目解决的是“如何把一个房间附近的无线信号按轮次记录下来，并快速看到变化”。设计重点包括：

- 每个房间拥有独立历史，避免跨房间误比较；
- 同一轮中的重复扫描结果需要先聚合，再参与前后轮比较；
- 重点规则必须简单、可解释，并明确属于启发式提示；
- 数据默认保存在本机，不依赖网络服务；
- 现场人员可以提前结束或延长扫描，不需要等待固定流程；
- 目标查找只用 RSSI 变化辅助移动方向判断，不把 RSSI 包装成精确距离。

当前版本不是频谱分析仪，也不解码 Wi-Fi/BLE 业务流量。它读取的是 Android 系统向普通应用开放的扫描元数据。

## 2. 模块职责

| 层 | 主要文件 | 职责 |
| --- | --- | --- |
| UI | `MainActivity.kt` | Compose 页面、列表、详情、趋势图、确认对话框和系统设置跳转 |
| 状态 | `ui/AppViewModel.kt` | `StateFlow` 状态、房间选择、扫描控制、目标追踪和消息处理 |
| 编排 | `data/SignalRepository.kt` | 创建会话、查上一轮、调用扫描器、执行对比、写数据库、导出文件 |
| 扫描 | `scanner/SignalScanner.kt` | Wi-Fi 轮询、BLE 回调、窗口控制、单目标追踪 |
| 权限 | `scanner/PermissionHelper.kt` | 按 Android 版本计算运行时权限，并检查定位/Wi-Fi/蓝牙状态 |
| 匹配 | `scanner/BleTargetMatcher.kt` | BLE 精确地址、已知名称和未知设备广播相似度匹配 |
| 领域 | `domain/SignalAggregator.kt` | 把同一窗口内的多个 RSSI 样本聚合成一条结果 |
| 领域 | `domain/SignalDiffer.kt` | 比较当前轮与同房间上一轮，生成重点标记和消失记录 |
| 导出 | `domain/ExportFormatter.kt` | 生成带完整字段的 CSV 和层级化 JSON |
| 存储 | `data/Entities.kt`, `SignalDao.kt`, `AppDatabase.kt` | Room 表结构、查询、外键和数据库实例 |

## 3. 运行时数据流

```mermaid
sequenceDiagram
    actor Inspector as 巡考人员
    participant UI as Compose UI
    participant VM as AppViewModel
    participant Repo as SignalRepository
    participant DAO as SignalDao
    participant Scanner as SignalScanner
    participant Android as Android Wi-Fi/BLE API

    Inspector->>UI: 输入房间并开始巡检
    UI->>VM: startScan(20_000)
    VM->>VM: 检查权限、定位和 Wi-Fi
    VM->>Repo: runScanWindow(roomId, control)
    Repo->>DAO: 插入未结束的 scan_session
    Repo->>DAO: 读取同房间上一轮记录
    Repo->>Scanner: scanWindow(control)
    Scanner->>Android: Wi-Fi startScan/scanResults
    Scanner->>Android: BLE startScan(low latency)
    Android-->>Scanner: 扫描结果和 BLE 回调
    Scanner-->>VM: 每 500 ms 报告剩余时间和数量
    Scanner-->>Repo: 聚合后的 Wi-Fi/BLE 列表
    Repo->>DAO: 完成会话并插入差异结果
    Repo-->>VM: SessionDetail
    VM-->>UI: 更新结果、重点数和提示消息
```

### 3.1 扫描开始前的门槛

`AppViewModel.startScan()` 在真正创建会话前会刷新环境状态。当前必须满足：

- 所需运行时权限全部已授予；
- 系统定位服务已打开；
- Wi-Fi 已打开。

蓝牙关闭不会阻止整轮扫描，因为 Wi-Fi 仍然可以工作；此时 BLE 列表通常为空。首页会单独显示蓝牙是否就绪。

### 3.2 可变时间窗口

`ActiveScanControl` 使用两个线程安全字段：

- `AtomicBoolean stopRequested`：收到提前结束操作后停止；
- `AtomicLong endsAt`：保存结束时间，`+10秒` 直接把结束时间向后移动。

默认窗口为 20 秒。进度循环每 500 毫秒读取剩余时间、Wi-Fi 唯一结果数和 BLE 唯一结果数。

## 4. Wi-Fi 采集与聚合

### 4.1 采集周期

扫描窗口内启动一个协程，大约每 5 秒执行一次：

1. 调用 `WifiManager.startScan()` 请求刷新；
2. 立即读取 `WifiManager.scanResults`；
3. 把当前列表中的每条结果加入窗口聚合器；
4. 等待 5 秒后重复。

Android 可能拒绝或节流主动扫描请求，因此读取到的结果可能来自缓存。代码使用 `runCatching` 包装 `startScan()`，即使刷新请求失败，也会尝试读取系统当前可见结果。

### 4.2 Wi-Fi 身份键

聚合时优先使用小写 BSSID 作为键。如果 BSSID 为空，或是 Android 隐私占位值 `02:00:00:00:00:00`，则回退到：

```text
ssid:<lowercase-ssid>
```

隐藏 SSID 会显示为 `<隐藏SSID>`。回退到 SSID 意味着多个同名接入点可能被合并，这是 Android 没有提供可用 BSSID 时的折中。

### 4.3 聚合字段

对于同一窗口、同一身份键的所有样本，聚合器保存：

- `rssiAvg`：算术平均值，四舍五入为整数；
- `rssiMax`：数值最大的 RSSI，也就是最强样本；
- `rssiMin`：数值最小的 RSSI，也就是最弱样本；
- `sampleCount`：加入聚合器的样本数；
- `firstSeenAt` / `lastSeenAt`：窗口内首次和最后出现时间；
- `frequency` / `capabilities`：保留最近样本的值。

频段展示规则是：`>= 5925 MHz` 为 6 GHz，`>= 4900 MHz` 为 5 GHz，`>= 2400 MHz` 为 2.4 GHz。

## 5. BLE 采集与聚合

BLE 扫描使用 `BluetoothLeScanner.startScan()`，不设置过滤器，模式为 `SCAN_MODE_LOW_LATENCY`。单条回调和批量回调都会进入同一聚合器。

聚合键是小写 BLE 地址。空名称显示为 `<未知蓝牙>`。如果早期样本没有名称、后续样本出现名称，会用后续名称替换占位内容。

广播字节转换为以空格分隔的十六进制文本，并在写入聚合器前截取前 160 个字符。聚合统计字段与 Wi-Fi 相同，但 BLE 没有频率和 capabilities 字段。

BLE 地址随机化会让同一物理设备在不同时刻使用不同地址。窗口内聚合仍以地址为准；只有“目标查找”阶段提供广播指纹相似度回退。

## 6. 同房间差异比较

### 6.1 上一轮选择

新会话插入后，DAO 查询：

```sql
SELECT * FROM scan_sessions
WHERE roomId = :roomId
  AND id != :currentSessionId
  AND endedAt IS NOT NULL
ORDER BY startedAt DESC
LIMIT 1
```

因此比较对象满足三个条件：同一个房间、不是当前会话、已经正常完成。不同房间不会互相影响。

### 6.2 Wi-Fi 规则

| 规则 | 条件 |
| --- | --- |
| 新增 | 当前身份键在上一轮不存在 |
| 信号增强 | 上一轮存在，且 `current.rssiMax - previous.rssiMax >= 15` |
| 疑似个人热点 | 名称/地址/能力字段命中关键词，或 BSSID 首字节的 `0x02` 位为 1 |
| 消失 | 上一轮记录 `present = true`，当前轮没有相同身份键 |

热点关键词包括常见手机品牌、`iphone`、`ipad`、`android`、`手机`、`热点` 和 `hotspot` 等。BSSID 本地管理位常见于随机化或软件生成地址，但并不是手机热点的充分条件。

### 6.3 BLE 规则

| 规则 | 条件 |
| --- | --- |
| 新增 | 当前地址在上一轮不存在 |
| 信号增强 | 上一轮存在，且 `current.rssiMax - previous.rssiMax >= 15` |
| 可疑蓝牙 | 名称/广播命中耳机、眼镜、摄像、手表等关键词 |
| 强未知设备 | 名称以 `<未知` 开头，且 `rssiMax >= -55 dBm` |
| 消失 | 上一轮记录 `present = true`，当前轮没有相同地址 |

“消失”记录会复制上一轮字段，改为新的会话 ID，设置 `present = false`，并把标记改为 `消失`。这样列表和导出文件都能直接表达“上一轮有、本轮没有”。

### 6.4 排序

Wi-Fi 和 BLE 结果都按以下优先级排序：

1. 有标记或已消失的记录优先；
2. 同组内按 `rssiMax` 从强到弱。

## 7. 目标查找

### 7.1 目标来源

目标列表来自所有房间中最近一次完成的巡检，但只保留 `present = true` 的 Wi-Fi 和 BLE 记录。用户可以按全部、Wi-Fi 或 BLE 过滤。

### 7.2 Wi-Fi 追踪

Wi-Fi 目标按身份键匹配。追踪循环大约每 4 秒读取一次系统 Wi-Fi 结果，并提交匹配目标的 `rssiMax` 样本。Android Wi-Fi 扫描节流仍然适用，因此短时间内可能连续得到相同值。

### 7.3 BLE 追踪匹配顺序

`BleTargetMatcher` 按以下顺序判断：

1. 候选地址与目标地址完全一致，不区分大小写；
2. 目标有可识别名称时，候选名称与目标名称完全一致，不区分大小写；
3. 目标为未知设备且地址不同，比较目标广播和候选广播。

广播回退至少需要 8 个有效十六进制字节，然后满足任一条件：

- 对齐位置上相同字节数量达到比较长度的约 82%；
- 前 32 个字节 token 集合的 Jaccard 相似度达到 72%。

该方法只提高随机地址场景下的连续观察概率，不保证唯一性。两个同型号设备可能广播相似内容。

### 7.4 样本、百分比和趋势

ViewModel 只保留最近 40 个追踪样本，曲线绘制最近 30 个。界面百分比是相对于基准 RSSI 的比例：

```text
percent = round(100 * 10 ^ ((rssi - baseline) / 20))
```

结果限制在 `1..9999`。Wi-Fi 基准为 `-50 dBm = 100%`，BLE 基准为 `-55 dBm = 100%`。这个百分比只用于同一目标、同一手机、短时间移动时的相对观察，不是概率，也不是距离百分比。

趋势提示至少需要 3 个样本。样本足够时，代码比较最近 3 个样本平均值与此前最多 3 个样本平均值：

- 最近平均值高出超过 5 dB：提示“可能在靠近”；
- 最近平均值低出超过 5 dB：提示“可能在远离”；
- 其他情况：提示变化不明显，建议换方向慢速移动。

## 8. Room 数据模型

```mermaid
erDiagram
    EXAM_ROOMS ||--o{ SCAN_SESSIONS : contains
    SCAN_SESSIONS ||--o{ WIFI_RECORDS : contains
    SCAN_SESSIONS ||--o{ BLE_RECORDS : contains

    EXAM_ROOMS {
        long id PK
        string name UK
        long createdAt
        long updatedAt
    }
    SCAN_SESSIONS {
        long id PK
        long roomId FK
        long startedAt
        long endedAt
        string deviceModel
        string note
    }
    WIFI_RECORDS {
        long id PK
        long sessionId FK
        string key
        string ssid
        string bssid
        int rssiAvg
        int rssiMax
        int rssiMin
        int frequency
        int sampleCount
        boolean present
        string flags
    }
    BLE_RECORDS {
        long id PK
        long sessionId FK
        string address
        string name
        int rssiAvg
        int rssiMax
        int rssiMin
        int sampleCount
        boolean present
        string flags
    }
```

数据库版本为 1，文件名为 `exam-signal-scanner.db`。房间名称有唯一索引并采用不区分大小写的查找。会话删除时 Wi-Fi/BLE 记录级联删除；删除全部房间时整套历史随外键关系清理。

当前 `runScanWindow()` 没有用单个 Room transaction 包裹“创建会话、完成扫描、写入结果”的整个长流程。扫描异常时可能留下 `endedAt = NULL` 的未完成会话；查询上一轮和导出时只使用已完成会话，因此未完成会话不会参与比较，但未来可以增加失败状态和清理策略。

## 9. 导出格式

### 9.1 CSV

CSV 每行代表一条 Wi-Fi 或 BLE 记录，所有字段都进行双引号转义。列包括：

```text
type, room, session_id, started_at, ended_at, device, present,
name_or_ssid, address_or_bssid, rssi_avg, rssi_max, rssi_min,
frequency, sample_count, flags, extra
```

Wi-Fi 的 `extra` 是 capabilities；BLE 的 `extra` 是广播摘要。时间格式为 `yyyy-MM-dd HH:mm:ss`，区域设置为 `Locale.CHINA`。

### 9.2 JSON

JSON 保留层级：

```json
{
  "exportedAt": "2026-07-11 12:16:30",
  "rooms": [
    {
      "id": 1,
      "name": "302",
      "sessions": [
        {
          "id": 1,
          "startedAt": "2026-07-11 12:16:06",
          "endedAt": "2026-07-11 12:16:27",
          "deviceModel": "Google sdk_gphone64_arm64",
          "wifi": [],
          "ble": []
        }
      ]
    }
  ]
}
```

文件优先写入应用专属 Documents 目录，失败时回退到内部 `files/exports`。应用没有实现上传或分享动作。

## 10. 协程与线程

- `AppViewModel` 使用 `viewModelScope` 管理房间观察、扫描和 Finder 任务；
- 扫描器通过 `withContext(Dispatchers.Default)` 离开主线程；
- Wi-Fi 采集是扫描窗口内的子协程；
- BLE Android 回调通过继承当前 coroutine context 的 `CoroutineScope` 提交样本；
- 停止 Finder 会取消 `finderJob`，BLE 的 `finally` 负责停止系统扫描；
- UI 通过 `StateFlow` 收集不可变 `AppUiState`。

## 11. 测试映射

| 测试文件 | 当前覆盖 |
| --- | --- |
| `SignalAggregatorTest.kt` | Wi-Fi/BLE 平均、最强、最弱和样本数 |
| `SignalDifferTest.kt` | 新增、消失、增强、热点、可疑 BLE 和房间隔离 |
| `BleTargetMatcherTest.kt` | 精确地址、广播相似度回退和无关设备拒绝 |
| `ExportFormatterTest.kt` | CSV/JSON 中的房间、信号和标记字段 |

当前没有仪器化 UI 测试，也没有真实多品牌手机上的 BLE 兼容矩阵。仓库中的截图来自 Android 16 API 36 模拟器；真实 BLE 扫描必须用实体设备验证。

## 12. 可扩展方向

按现有边界扩展时，可以优先考虑：

1. 把重点规则抽成可配置策略，并在导出中记录规则版本；
2. 给会话增加 `running/completed/failed/cancelled` 状态，清理异常中断记录；
3. 增加 Room schema export 和 migration 测试；
4. 为真实设备增加可重复的 BLE 测试协议和兼容性记录；
5. 对导出文件提供显式分享、加密或自动过期策略；
6. 允许用户配置扫描时间、增强阈值和基准 RSSI；
7. 增加 Compose UI 测试和无障碍检查；
8. 在正式分发前关闭或严格配置 Android Auto Backup，并使用正式签名。

任何扩展都应继续保留核心边界：提示是线索，不是违规判定；RSSI 是相对指标，不是精确测距。

