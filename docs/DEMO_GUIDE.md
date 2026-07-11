# 现场演示与录制指南 / Live Demo Guide

这份文档用于课堂展示、项目答辩、代码评审或录制产品演示。仓库中的现有素材已经可以直接使用，也可以按照下面的步骤在实体 Android 手机上重新演示。

## 1. 仓库内现有素材

| 文件 | 内容 | 适合用途 |
| --- | --- | --- |
| `assets/demo.gif` | 29 秒循环操作动画 | README、快速预览、聊天展示 |
| `assets/demo.mp4` | 同一流程的原始屏幕录像 | 演讲插播、视频剪辑 |
| `assets/screenshots/home.png` | 权限、定位、Wi-Fi、蓝牙就绪状态和房间入口 | 介绍准备条件 |
| `assets/screenshots/room.png` | 房间内的巡检控制 | 解释按房间管理 |
| `assets/screenshots/scanning.png` | 巡检倒计时、实时 Wi-Fi/BLE 数量、结束和延时按钮 | 介绍采集窗口 |
| `assets/screenshots/result-details.png` | `AndroidWifi` 的 SSID、BSSID、RSSI、频率、样本和标记 | 解释记录字段与规则 |
| `assets/screenshots/finder-targets.png` | 最近结果中的可选目标 | 介绍目标来源 |
| `assets/screenshots/signal-tracking.png` | 百分比、dBm 和趋势曲线 | 解释相对方向辅助 |

这些素材采集自 Android 16（API 36）模拟器。画面中的 `AndroidWifi` 和 `00:13:10:85:fe:01` 是模拟器无线网络，不是真实考场数据，也不包含个人信息。

## 2. 三分钟中文现场演示

### 0:00-0:25 说明问题

建议讲解：

> 这个 demo 解决的是巡考人员很难靠记忆比较前后两轮无线信号的问题。它把每个房间附近的 Wi-Fi 和 BLE 结果按轮次保存，再把变化整理成待复查项。它不会自动判断作弊，只是减少手抄和漏看。

此时停留在首页，指向四项准备状态。

### 0:25-0:50 进入房间

1. 输入 `302`。
2. 点击“进入”。
3. 指出房间页面只显示 `302` 的历史。

建议讲解：

> 每个房间单独保存历史。后面的前后轮比较只在同一个房间内进行，302 不会拿 502 的结果来比较。

### 0:50-1:25 开始巡检

1. 点击“开始巡检”。
2. 指出默认剩余时间、当前 Wi-Fi/BLE 唯一结果数。
3. 指向“结束”和“+10秒”。

建议讲解：

> 默认采集 20 秒。现场情况简单时可以提前结束，环境复杂时可以继续增加 10 秒。Wi-Fi 受 Android 扫描节流影响，BLE 回调通常更接近实时。

为了控制答辩时间，可以提前点击“结束”；正式演示最好让窗口完整结束。

### 1:25-2:05 查看结果

1. 指出 Wi-Fi/BLE 数量和“重点”计数。
2. 展开一条结果。
3. 依次指出名称、地址、平均/最强/最弱 RSSI、频段、样本数、能力或广播摘要。
4. 指出“新增”“疑似个人热点”等标记。

建议讲解：

> 这一轮会先聚合同一信号的多个样本，再和这个房间上一轮比较。比如当前有、上一轮没有，会标成新增；最强 RSSI 提高至少 15 dB，会标成信号增强。热点和可疑蓝牙是关键词和地址特征规则，只是提示人工复查，不能作为结论。

### 2:05-2:40 查找目标

1. 返回首页，进入“查找信号”。
2. 选择刚才的一条 Wi-Fi 或 BLE 结果。
3. 点击“开始 60 秒查找”。
4. 缓慢移动手机，观察 dBm、百分比和曲线。

建议讲解：

> 目标查找显示的是相对变化。数值持续增强时，可能在靠近；持续减弱时，可能在远离。RSSI 受遮挡和方向影响，所以要慢速移动、换方向观察，不能把百分比理解为准确距离。

### 2:40-3:00 导出与收尾

1. 返回首页。
2. 点击“导出记录”。
3. 说明会生成 CSV 和 JSON。

建议讲解：

> 所有房间和巡检记录默认保存在本机 Room 数据库。需要留档时可以导出 CSV 和 JSON。应用没有 Internet 权限，不会自动把扫描数据上传到服务器。

## 3. Three-Minute English Demo

### 0:00-0:25 Problem and scope

> This demo helps an inspector compare nearby wireless signals across repeated rounds without relying on memory or handwritten notes. Results are organized by room and highlighted for manual review. The app does not decide whether cheating has occurred.

Show the four readiness indicators on the home screen.

### 0:25-0:50 Room selection

Enter `302` and open the room.

> Each room has an independent history. A scan in room 302 is compared only with the previous completed scan in room 302, never with another room.

### 0:50-1:25 Timed inspection

Start a scan and point out the remaining time, live Wi-Fi/BLE counts, early-stop button, and ten-second extension.

> The default window is twenty seconds. Wi-Fi is read periodically and is subject to Android scan throttling. BLE uses low-latency callbacks and normally updates more continuously.

### 1:25-2:05 Results and review flags

Expand a row and show the name, address, average/maximum/minimum RSSI, band, sample count, and capabilities or advertisement summary.

> Multiple observations are aggregated before comparison. A signal that was not in the previous scan is marked new, while an increase of at least fifteen decibels in maximum RSSI is marked stronger. Hotspot and BLE labels are explainable heuristics, not findings of misconduct.

### 2:05-2:40 Target finder

Open **Find Signal**, select a result, and start tracking.

> The finder shows relative signal change. A sustained increase may indicate that the phone is moving closer, while a decrease may indicate movement away. RSSI is strongly affected by obstruction and orientation, so it must not be treated as exact distance.

### 2:40-3:00 Export and close

> Records stay in a local Room database. CSV and JSON exports are available for authorized review. The app has no Internet permission and does not upload inspection data automatically.

## 4. 实体手机演示准备

建议在演示前 10 分钟完成以下检查：

- 使用 Android 9 或更高版本手机；
- 安装 Release 中的 APK，并确认来源和 SHA-256；
- 授予精确位置、附近 Wi-Fi、蓝牙扫描和连接权限；
- 打开定位服务、Wi-Fi 和蓝牙；
- 关闭省电模式，避免后台或扫描限制进一步收紧；
- 准备一个名称容易识别的测试热点，例如 `DemoPhoneHotspot`；
- 准备一个普通 BLE 设备，例如耳机或手表，但不要在真实考场中为演示临时制造干扰；
- 先做一次基线巡检，再打开测试热点或 BLE 设备做第二轮，这样“新增”差异最直观；
- 不要在录屏中展示真实学生姓名、真实考场编号或未脱敏设备地址。

## 5. 推荐的可重复演示场景

### 场景 A：新增热点

1. 关闭测试手机热点；
2. 在 `DEMO-302` 做第一轮巡检；
3. 打开热点；
4. 做第二轮巡检；
5. 观察新增和疑似个人热点标记。

### 场景 B：信号增强

1. 在距离测试设备较远的位置做第一轮；
2. 保持设备状态不变，把巡检手机移近；
3. 做第二轮；
4. 如果最强 RSSI 增加至少 15 dB，会出现“信号增强”。

### 场景 C：目标追踪

1. 从最近结果选择一个稳定可见目标；
2. 开始 60 秒查找；
3. 每次只向一个方向缓慢移动几步；
4. 停留几秒等待新样本；
5. 换方向重复，结合曲线判断哪一侧更可能靠近。

## 6. 没有扫到设备时怎么办

- 确认首页四项状态均为“已就绪”；
- Android 13+ 检查“附近的设备”和“附近 Wi-Fi”权限；
- 检查系统定位服务，而不仅是应用权限；
- 等待 20 秒完整窗口，不要立即结束；
- Wi-Fi 主动扫描可能被系统节流，间隔一段时间再试；
- BLE 设备必须在广播，已经连接不代表一定持续广播；
- 模拟器通常无法代表真实 BLE 环境，BLE 演示优先使用实体手机；
- 隐藏 SSID 可能显示为 `<隐藏SSID>`，未知 BLE 显示为 `<未知蓝牙>`。

## 7. 演示时可以说和不应说的话

| 可以准确表达 | 不应过度表达 |
| --- | --- |
| “这个信号比上一轮最强样本高了 15 dB 以上” | “这个设备一定就在某个人身上” |
| “规则把它标为疑似个人热点” | “应用已经确认这是作弊热点” |
| “移动后 RSSI 整体增强，可能在靠近” | “目标距离还有 3 米” |
| “本机没有 Internet 权限，不会自动上传” | “任何情况下都绝对不会发生数据外流” |
| “同房间前后轮结果被记录并比较” | “系统不会漏掉任何设备” |

## 8. 重新录制

开发者可以使用 Android SDK 的 `adb` 录屏：

```bash
adb shell screenrecord --size 540x1200 --bit-rate 2500000 \
  --time-limit 30 /sdcard/exam-signal-scanner-demo.mp4
adb pull /sdcard/exam-signal-scanner-demo.mp4 ./demo.mp4
```

发布新素材前，请逐帧检查通知栏、房间名、SSID、BSSID、BLE 地址和导出路径，确认没有真实个人或考场数据。

