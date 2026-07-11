# ExamSignalScanner / 考场信号巡检

[中文](README.md) | [English](README_EN.md)

[![Android CI](https://github.com/JiexiaoZhang1/ExamSignalScanner/actions/workflows/android.yml/badge.svg)](https://github.com/JiexiaoZhang1/ExamSignalScanner/actions/workflows/android.yml)
![Android 9+](https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Offline](https://img.shields.io/badge/data-local--only-0F766E)

这是一个运行在 Android 手机上的考场无线信号巡检 demo。巡考人员按房间建立巡检记录，应用在指定时间窗口内采集周围的 Wi-Fi 和 Bluetooth Low Energy（BLE）信号，保存名称、地址、RSSI、频段、样本数和广播摘要，并与同一房间的上一轮结果进行对比。它会把新增、消失、明显增强、疑似个人热点和疑似特定类型 BLE 设备标成“重点”，还可以从最近一次结果中选择目标，连续观察信号变化，辅助人工判断移动方向。

> [!IMPORTANT]
> 本项目只整理无线信号和提示复查线索，不会也不能自动认定作弊。设备名称、MAC 地址和 RSSI 都可能受系统限制、地址随机化、墙体遮挡、人员移动和无线环境影响。所有提示都需要结合现场情况人工复核。

## 实际演示

下面的动画和截图均来自本项目 APK 在 Android 16（API 36）模拟器中的真实运行结果，不是静态设计稿。

<p align="center">
  <img src="docs/assets/demo.gif" width="360" alt="ExamSignalScanner 操作演示">
</p>

完整录像：[MP4 演示文件](docs/assets/demo.mp4)

<table>
  <tr>
    <td align="center"><img src="docs/assets/screenshots/home.png" width="250" alt="首页"><br><sub>环境检查与房间入口</sub></td>
    <td align="center"><img src="docs/assets/screenshots/scanning.png" width="250" alt="巡检中"><br><sub>20 秒巡检窗口</sub></td>
    <td align="center"><img src="docs/assets/screenshots/result-details.png" width="250" alt="结果详情"><br><sub>信号详情与重点标记</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/assets/screenshots/finder-targets.png" width="250" alt="目标列表"><br><sub>从最近结果选择目标</sub></td>
    <td align="center"><img src="docs/assets/screenshots/signal-tracking.png" width="250" alt="信号追踪"><br><sub>RSSI 百分比和趋势曲线</sub></td>
    <td align="center"><img src="docs/assets/screenshots/room.png" width="250" alt="房间页面"><br><sub>按房间保存巡检记录</sub></td>
  </tr>
</table>

## 主要功能

- **按房间管理**：房间名不区分大小写，分别保存巡检次数和最近巡检时间。
- **Wi-Fi 扫描**：记录 SSID、BSSID、RSSI 平均值/最强值/最弱值、频率、频段、能力字段和样本数。
- **BLE 扫描**：记录设备名称、地址、RSSI 统计值、样本数和最多 160 个字符的广播十六进制摘要。
- **同房间对比**：每轮只和当前房间上一轮已完成的巡检比较，不会把不同房间的数据混在一起。
- **重点提示**：标记新增、消失、信号增强、疑似个人热点和可疑蓝牙，重点项优先展示。
- **可控巡检窗口**：默认 20 秒，可以提前结束，也可以每次增加 10 秒。
- **目标查找**：从最近一次已出现的 Wi-Fi/BLE 结果中选择目标，进行最长 60 秒的连续观察。
- **本地记录与导出**：Room 数据库保存在设备本机，可导出完整 CSV 和层级化 JSON。
- **离线运行**：应用清单没有网络访问权限，不依赖服务器、账号或 API 密钥。

## 使用流程

1. 首次启动时授予附近 Wi-Fi、精确位置和蓝牙扫描权限，并打开定位服务、Wi-Fi 和蓝牙。
2. 输入房间号或房间名称，例如 `302`，进入该房间。
3. 点击“开始巡检”。默认窗口是 20 秒，Wi-Fi 大约每 5 秒读取一次系统扫描结果，BLE 使用低延迟扫描回调持续收集。
4. 巡检结束后，应用对同一信号的多个样本求平均值、最强值和最弱值，再与该房间上一轮结果比较。
5. 展开任意结果查看完整字段。带橙色标记的内容是待人工复查项，不是自动结论。
6. 返回首页进入“查找信号”，选择一个目标后观察百分比、dBm 和趋势曲线。
7. 需要留档时点击“导出记录”，生成 CSV 和 JSON 文件。

## 对比规则

| 标记 | 当前实现 | 含义与注意事项 |
| --- | --- | --- |
| 新增 | 当前轮存在，上一轮不存在 | 可能是新设备，也可能是上一轮没有扫到 |
| 消失 | 上一轮存在，当前轮不存在 | 可能离开、关闭，也可能受扫描节流或遮挡影响 |
| 信号增强 | 当前 `rssiMax - 上一轮 rssiMax >= 15 dB` | 说明最强样本明显提高，不等于距离精确缩短 |
| 疑似个人热点 | SSID/能力字段命中手机或热点关键词，或 BSSID 首字节带本地管理位 | 是启发式规则，普通路由器或随机地址也可能命中 |
| 可疑蓝牙 | 名称/广播命中耳机、眼镜、摄像、手表等关键词；或未知设备最强 RSSI 不低于 `-55 dBm` | 只用于缩小复查范围，不能判断设备用途或持有人 |

详细规则见 [技术说明](docs/TECHNICAL_GUIDE.md)。

## 架构

```mermaid
flowchart LR
    UI["Jetpack Compose UI"] --> VM["AppViewModel / StateFlow"]
    VM --> REPO["SignalRepository"]
    REPO --> SCAN["SignalScanner"]
    SCAN --> WIFI["Android WifiManager"]
    SCAN --> BLE["BluetoothLeScanner"]
    REPO --> DIFF["SignalAggregator + SignalDiffer"]
    REPO --> DB["Room Database"]
    REPO --> EXPORT["CSV / JSON ExportFormatter"]
    DB --> VM
```

界面只负责显示状态和接收操作；`AppViewModel` 管理页面状态和协程任务；`SignalRepository` 负责房间、会话、扫描、对比和导出之间的协调；扫描器直接调用 Android Wi-Fi/BLE API；结果通过 Room 持久化。

## 技术栈

| 项目 | 版本/用途 |
| --- | --- |
| Kotlin | `2.2.21` |
| Android Gradle Plugin | `8.13.2` |
| Gradle Wrapper | `8.14.3` |
| Jetpack Compose + Material 3 | 声明式界面 |
| Lifecycle + StateFlow + Coroutines | 状态和异步任务 |
| Room `2.8.4` + KSP | 本地关系型数据存储 |
| Android `WifiManager` | Wi-Fi 扫描结果 |
| Android `BluetoothLeScanner` | BLE 低延迟扫描 |
| JUnit 4 | 聚合、对比、导出和 BLE 匹配单元测试 |

构建参数：`minSdk 28`、`targetSdk 36`、`compileSdk 36`、Java/Kotlin 目标版本 17。

## 安装

### 直接安装 demo APK

1. 打开 [Releases](https://github.com/JiexiaoZhang1/ExamSignalScanner/releases/latest)。
2. 下载 `ExamSignalScanner-v0.1.0-debug.apk` 和 `SHA256SUMS.txt`。
3. 校验 SHA-256 后，在 Android 9 或更高版本设备上允许当前文件管理器/浏览器“安装未知应用”。
4. 安装并按应用内提示授予权限。

Release 中的 APK 使用 Android debug key 签名，只适合演示和测试，不适合正式分发或应用商店发布。

### 从源码构建

准备 Java 17、Android SDK 36 和可用的 Android 构建工具，然后执行：

```bash
git clone https://github.com/JiexiaoZhang1/ExamSignalScanner.git
cd ExamSignalScanner
./gradlew test
./gradlew assembleDebug
```

生成文件位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

也可以直接用 Android Studio 打开仓库根目录，等待 Gradle 同步后运行 `app` 配置。

## Android 权限

| 权限 | 使用原因 |
| --- | --- |
| `ACCESS_FINE_LOCATION` | Android Wi-Fi 扫描结果访问要求；应用本身不读取 GPS 坐标 |
| `NEARBY_WIFI_DEVICES` | Android 13+ 的附近 Wi-Fi 权限 |
| `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` | 检查 Wi-Fi 状态并请求系统刷新扫描结果 |
| `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` | Android 12+ BLE 扫描和设备信息访问 |
| 旧版 `BLUETOOTH` / `BLUETOOTH_ADMIN` | 兼容 Android 11 及更低版本 |

项目没有声明 `INTERNET` 权限。数据不会由应用自动上传。

## 数据与导出

本地数据库名为 `exam-signal-scanner.db`，包含四张表：房间、巡检会话、Wi-Fi 记录和 BLE 记录。删除房间时，对应会话和信号记录通过外键级联删除。

导出文件保存到应用专属 Documents 目录；如果该目录不可用，则回退到内部 `files/exports`。CSV 适合表格查看，JSON 保留“房间 -> 会话 -> Wi-Fi/BLE”的层级关系。导出内容可能包含无线设备名称和地址，应按敏感巡检记录管理。

## 项目结构

```text
app/src/main/java/com/examguard/signalscanner/
├── MainActivity.kt                 # Compose 页面和信号可视化
├── SignalScannerApplication.kt     # 数据库与仓库初始化
├── ui/AppViewModel.kt              # 页面状态、扫描和查找任务
├── scanner/
│   ├── SignalScanner.kt            # Wi-Fi/BLE 扫描与追踪
│   ├── PermissionHelper.kt         # 权限和系统状态检查
│   └── BleTargetMatcher.kt         # BLE 地址/名称/广播指纹匹配
├── domain/
│   ├── SignalAggregator.kt         # 窗口内样本聚合
│   ├── SignalDiffer.kt             # 同房间前后轮差异标记
│   ├── SignalModels.kt             # 领域模型和标记常量
│   └── ExportFormatter.kt          # CSV/JSON 序列化
└── data/
    ├── Entities.kt                 # Room 实体
    ├── SignalDao.kt                # 查询与写入接口
    ├── AppDatabase.kt              # 数据库配置
    └── SignalRepository.kt         # 数据和扫描流程协调
```

## 测试与持续集成

当前单元测试覆盖：

- Wi-Fi/BLE 多样本聚合；
- 新增、消失、增强和启发式重点标记；
- 不同房间之间的比较隔离；
- CSV/JSON 导出字段；
- BLE 精确地址匹配和随机地址下的广播相似度回退。

```bash
./gradlew test
./gradlew assembleDebug
```

GitHub Actions 会在推送和 Pull Request 时使用 Java 17、Android SDK 36 执行相同检查。

## 已知限制

- Android 会限制 Wi-Fi 主动扫描频率，因此短时间内的结果可能重复或延迟。
- BLE 地址可能随机变化；广播指纹回退能提高连续追踪概率，但不能保证唯一识别。
- RSSI 不是距离。手机握持方向、人体遮挡、墙体、天线和同频干扰都会影响数值。
- 关键词规则会出现误报和漏报，尤其是改名设备、隐藏 SSID 和未知 BLE。
- 当前版本只保存本机数据，没有账号同步、云端后台、多设备合并或集中管理。
- 模拟器可以验证页面和 Wi-Fi 流程，真实 BLE 效果必须在实体 Android 设备上测试。

更完整的边界说明见 [隐私与限制](docs/PRIVACY_AND_LIMITATIONS.md)。

## 文档

- [技术实现详解](docs/TECHNICAL_GUIDE.md)
- [现场演示与录制指南](docs/DEMO_GUIDE.md)
- [中英文演讲稿与常见问答](docs/PRESENTATION_SCRIPT.md)
- [隐私、合规和技术限制](docs/PRIVACY_AND_LIMITATIONS.md)
- [贡献指南](CONTRIBUTING.md)
- [安全报告说明](SECURITY.md)
- [版本记录](CHANGELOG.md)

## 维护者与授权

维护者：[JiexiaoZhang1](https://github.com/JiexiaoZhang1)

本仓库当前未授予开源许可证。除非维护者另有书面说明，否则保留所有权利；公开可见不等于允许复制、修改或再分发。

