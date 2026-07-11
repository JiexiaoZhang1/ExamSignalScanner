# 隐私、合规和技术限制 / Privacy, Compliance, and Technical Limits

## 中文说明

### 1. 当前版本采集什么

应用读取 Android 系统提供的附近无线扫描元数据。

Wi-Fi 记录包括：

- SSID（网络名称，隐藏时使用占位文本）；
- BSSID（接入点地址，系统允许时）；
- RSSI 平均值、最强值和最弱值；
- 频率、推导频段和 capabilities；
- 首次/最后出现时间和样本数；
- 当前轮是否出现，以及启发式标记。

BLE 记录包括：

- 广播名称或未知设备占位文本；
- BLE 地址；
- RSSI 平均值、最强值和最弱值；
- 广播字节的截断十六进制摘要；
- 首次/最后出现时间和样本数；
- 当前轮是否出现，以及启发式标记。

会话还记录房间名称、开始/结束时间和执行扫描的设备型号。

### 2. 当前版本不采集什么

- 不读取或保存 GPS 经纬度；
- 不抓取 Wi-Fi 或蓝牙通信内容；
- 不尝试连接扫描到的热点或 BLE 设备；
- 不读取学生、考生或设备持有人的身份；
- 不使用摄像头、麦克风、联系人或短信；
- 不创建用户账号；
- 不调用云端 API，也不需要 API key；
- 不自动上传扫描结果。

`ACCESS_FINE_LOCATION` 是 Android 暴露 Wi-Fi 扫描结果时的系统权限要求，不代表项目在读取坐标。

### 3. 数据保存位置

房间和巡检记录保存在应用私有 Room 数据库 `exam-signal-scanner.db`。普通其他应用不能直接读取该内部数据库。

CSV/JSON 导出优先写入应用专属外部 Documents 目录，失败时回退到内部 `files/exports`。导出后，用户可能通过文件管理器、USB、备份工具或其他获得文件访问权的流程复制数据；项目不会控制这些后续行为。

当前 Manifest 设置了 `android:allowBackup="true"`。具体 Android 版本、设备厂商和用户备份设置可能允许应用数据进入系统备份。正式部署前应根据组织的数据政策评估以下方案：

- 设置 `allowBackup="false"`；
- 为 Android 12+ 配置明确的数据提取规则；
- 对数据库或导出文件增加加密；
- 设置记录保留期限和自动清理；
- 通过受管设备策略限制复制和备份。

### 4. 网络行为

当前 Manifest 没有声明 `android.permission.INTERNET`。应用代码中也没有 HTTP 客户端、分析 SDK、崩溃上传 SDK 或云端数据库依赖。因此当前版本无法通过普通应用网络接口主动上传数据。

这不等于设备层面的绝对数据隔离：系统备份、用户手动导出、ADB、Root、恶意系统组件或修改后的 APK 属于不同威胁模型。

### 5. 为什么无线标识仍然敏感

SSID、BSSID、BLE 地址和广播内容可能：

- 暴露设备品牌、用户自定义名称或组织网络名称；
- 在特定时间和地点形成环境指纹；
- 被用于关联多轮巡检中的同一设备；
- 在和其他数据结合时推断人员或位置。

因此，真实导出文件不应直接提交到 GitHub、公开 issue、聊天截图或公开演示。仓库现有素材只包含 Android 模拟器生成的网络数据。

### 6. 技术限制

#### Wi-Fi 扫描节流

Android 会限制普通应用主动扫描 Wi-Fi 的频率。即使代码每 5 秒请求刷新，系统仍可能返回缓存结果、拒绝请求或延迟更新。短窗口中的“消失”不一定表示设备真的离开。

#### BLE 地址随机化

现代 BLE 设备可能使用可解析或不可解析的随机地址。同一设备地址变化后，上一轮比较可能把它视为“消失 + 新增”。Finder 的广播相似度回退能减少部分中断，但不能证明候选就是同一设备。

#### RSSI 不是距离

RSSI 会受到以下因素影响：

- 发射功率和天线设计；
- 手机朝向、握持方式和人体遮挡；
- 墙体、门、金属物体和座位布局；
- 多径传播和同频干扰；
- 设备广播周期和操作系统缓存。

界面百分比只是相对于固定基准的显示，不能解释为距离、概率或置信度。

#### 启发式规则

热点和 BLE 关键词规则可能出现：

- 误报：普通路由器名称包含手机品牌，或合法设备使用本地管理地址；
- 漏报：设备被改名、隐藏 SSID、没有广播名称，或广播数据被截断；
- 重复：同型号 BLE 设备可能具有相似广播；
- 瞬时触发：`rssiMax` 可能受单个峰值影响。

界面标记的目的只是让人先看哪些项目。

### 7. 合规使用建议

在真实环境部署前，使用方应自行确认当地法律、学校政策、劳动与隐私要求。建议至少做到：

1. 明确巡检目的、权限和责任人；
2. 只在有授权的场所和时间运行；
3. 让操作人员理解“重点不等于违规”；
4. 设定最少必要的数据字段和保留期限；
5. 限制导出文件访问并记录交接；
6. 对公开演示、工单和日志中的标识做脱敏；
7. 对任何后续处置保留独立的人工作证据和复核流程；
8. 正式发布时使用正式签名、关闭调试、评估备份并完成真实设备测试。

## English Summary

### 1. Data collected

The app reads wireless scan metadata exposed by Android. Wi-Fi records may include SSID, BSSID, RSSI statistics, frequency, capabilities, timestamps, sample count, presence state, and review flags. BLE records may include the advertised name, device address, RSSI statistics, a truncated hexadecimal advertisement summary, timestamps, sample count, presence state, and review flags. Scan sessions also store the room name, start/end time, and scanning-device model.

### 2. Data not collected

The current version does not read or store GPS coordinates, capture Wi-Fi/Bluetooth traffic content, connect to discovered devices, identify device owners, access the camera/microphone/contacts/messages, create accounts, call cloud APIs, or upload scans automatically. Android requires precise-location permission to expose Wi-Fi scan results, but the project does not call location-coordinate APIs.

### 3. Storage and backup

Records are stored in the private Room database `exam-signal-scanner.db`. User-initiated CSV/JSON exports are written to an app-specific Documents directory, with internal storage as a fallback. Once exported, files can be copied through user-controlled file access, USB, backup software, or other authorized tools.

The current manifest sets `android:allowBackup="true"`. Depending on Android version, manufacturer, and user policy, app data may be eligible for system backup. A production deployment should consider disabling backup, defining data-extraction rules, adding encryption, enforcing retention limits, and using managed-device controls.

### 4. Network behavior

The manifest does not request `android.permission.INTERNET`, and the code has no HTTP, analytics, crash-upload, or cloud database dependency. The current app therefore cannot upload records through normal application networking. System backup, manual export, ADB, root access, malicious system software, or a modified APK are separate threat models.

### 5. Sensitive identifiers

SSIDs, BSSIDs, BLE addresses, and advertisements can reveal custom names, network names, device types, environmental fingerprints, and repeated presence. Real exports must not be attached to public GitHub issues, demos, or documentation without redaction. Repository screenshots contain emulator-generated data only.

### 6. Technical limits

- Android Wi-Fi throttling can produce cached, delayed, or missing results.
- BLE address rotation can make one physical device appear as a disappearance and a new arrival.
- Advertisement similarity is not proof of device identity.
- RSSI is affected by radio power, antennas, orientation, people, walls, multipath, and interference; it is not distance.
- Keyword and address heuristics produce false positives and false negatives.
- Maximum RSSI can be influenced by a brief spike.

### 7. Responsible deployment

Before real-world use, obtain appropriate authorization, define purpose and retention, restrict exports, redact public material, train operators that a flag is not a violation, keep independent human evidence for any follow-up, and complete production signing, backup review, and physical-device testing.

