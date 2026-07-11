# 中英文演讲稿与答辩材料

本文提供可以直接用于项目介绍的短版和完整版本。措辞刻意保持准确，不把“提示复查”说成“自动检测作弊”。

## 1. 30 秒中文介绍

> 这是一个 Android 手机上的考场信号巡检工具。巡考人员按房间进行一段时间的 Wi-Fi 和 BLE 扫描，应用会记录每个信号的名称、地址、强度、频段和样本数，并与同一房间上一轮结果比较。新增、消失、明显增强、疑似个人热点和特定类型蓝牙会被标成重点，方便人工复查。所有数据默认保存在本机，也可以导出 CSV 和 JSON。它不自动判断违规，作用是把原来靠记忆和手抄的工作变成可追溯的记录与对比。

## 2. 30-Second English Introduction

> ExamSignalScanner is an Android tool for inspecting nearby Wi-Fi and BLE signals by room. It records signal names, addresses, strength statistics, frequency bands, and sample counts, then compares each scan with the previous completed scan for the same room. New, missing, substantially stronger, possible personal-hotspot, and potentially relevant Bluetooth signals are highlighted for manual review. Data stays on the device and can be exported as CSV or JSON. It does not determine misconduct; it turns a memory-based inspection into a documented comparison process.

## 3. 五到七分钟中文演讲稿

### 第一部分：问题背景（约 45 秒）

> 在考场巡检中，普通手机能看到周围一部分 Wi-Fi 和蓝牙信号，但人工查看有两个明显问题。第一，现场信号很多，人员很难记住上一轮有哪些；第二，即使看到一个设备，也很难知道它是刚出现、一直存在，还是信号突然变强。这个 demo 的目标不是替人做结论，而是把每个房间、每一轮、每个信号的变化记录下来，让复查有依据。

### 第二部分：用户流程（约 60 秒）

> 使用时，巡考人员先确认权限、定位服务、Wi-Fi 和蓝牙都已就绪，再输入房间号进入对应房间。点击开始巡检后，默认记录 20 秒。页面会显示剩余时间和已经发现的 Wi-Fi、BLE 数量。现场人员可以提前结束，也可以每次增加 10 秒。巡检结束后，结果按 Wi-Fi 和 BLE 分组显示，重点项排在前面，点击可以展开全部字段。

此处展示 `home.png`、`scanning.png` 和 `result-details.png`。

### 第三部分：数据如何处理（约 75 秒）

> 应用不是只保存某一个瞬间。它会在窗口内多次读取 Wi-Fi 结果，并持续接收 BLE 回调，然后对同一个信号计算平均、最强、最弱 RSSI 和样本数。完成聚合后，当前轮只和同一个房间上一轮已完成的巡检比较。当前有、上一轮没有的标为新增；上一轮有、当前没有的标为消失；当前最强 RSSI 比上一轮提高至少 15 dB 的标为信号增强。
>
> 对疑似个人热点和可疑蓝牙，项目采用可解释的关键词和地址特征规则。例如 SSID 中出现常见手机或 hotspot 字样，或者蓝牙名称中出现 ear、watch、camera 等词。未知 BLE 如果信号很强，也会进入重点列表。这些规则可能误报，也可能漏报，所以界面用的是“疑似”和“重点”，不是“违规”。

### 第四部分：目标查找（约 60 秒）

> 如果需要进一步观察，用户可以从最近一次巡检结果中选一个 Wi-Fi 或 BLE 目标，开始最长 60 秒的查找。界面显示实时 dBm、相对于基准值的百分比和最近趋势。最近几组样本明显增强时，应用提示可能在靠近；明显减弱时，提示可能在远离。BLE 地址可能随机变化，因此未知设备除了地址，还可以用广播内容相似度做回退匹配。这个方法仍然不能保证唯一识别。

此处展示 `finder-targets.png` 和 `signal-tracking.png`，或者播放 `demo.gif`。

### 第五部分：技术结构（约 60 秒）

> 项目使用 Kotlin 和 Jetpack Compose。AppViewModel 用 StateFlow 管理页面状态和协程任务，SignalRepository 负责把扫描、上一轮查询、差异计算、数据库写入和导出串起来。底层扫描直接使用 Android WifiManager 和 BluetoothLeScanner。数据由 Room 保存为房间、会话、Wi-Fi 记录和 BLE 记录四类。导出层生成 CSV 和层级化 JSON。单元测试覆盖样本聚合、差异规则、房间隔离、导出内容和 BLE 目标匹配。

此处展示 README 中的架构图。

### 第六部分：隐私与边界（约 60 秒）

> 应用没有声明 Internet 权限，也不需要账号或 API 密钥。记录默认只在本机，导出由用户主动触发。不过 Wi-Fi 名称、MAC 地址和 BLE 广播仍然可能属于敏感环境数据，导出后需要按巡检记录管理。RSSI 也不能直接换算成距离，因为墙体、人体、手机方向和无线干扰都会影响它。这个项目最重要的边界是：它提供记录、比较和方向辅助，不提供自动定性。

### 结束语（约 20 秒）

> 简单说，这个 demo 把“这一轮好像多了一个信号”变成“哪个房间、哪一轮、什么信号、强度怎样、和上一轮有什么变化”的可查记录。它减少记忆和手抄负担，把最终判断保留给现场人员。

## 4. Five-to-Seven-Minute English Script

### Part 1: The problem (about 45 seconds)

> During an exam-room inspection, a phone can expose some nearby Wi-Fi and Bluetooth metadata, but manually reviewing it has two practical weaknesses. An inspector cannot reliably remember every signal from the previous round, and a single observation does not show whether a device is new, persistent, missing, or substantially stronger. This demo does not replace human judgment. It records each room, each scan, and each change so that follow-up has an auditable basis.

### Part 2: User workflow (about 60 seconds)

> The inspector first confirms that permissions, location services, Wi-Fi, and Bluetooth are ready, then enters a room number. A scan runs for twenty seconds by default. The screen shows the remaining time and the number of unique Wi-Fi and BLE results collected so far. The inspector can stop early or add ten seconds. At completion, results are separated by technology, highlighted items appear first, and every row can be expanded to show its captured fields.

Show `home.png`, `scanning.png`, and `result-details.png`.

### Part 3: Processing and comparison (about 75 seconds)

> The app does not keep only one instant. It reads Wi-Fi results several times during the window and continuously receives BLE callbacks. Samples for the same signal are aggregated into average, maximum, and minimum RSSI values and a sample count. The completed result is compared only with the previous completed scan for the same room. A signal is marked new if it was absent before, disappeared if it was present before but missing now, and stronger if its maximum RSSI increased by at least fifteen decibels.
>
> Possible hotspots and relevant BLE devices are identified with explainable keyword and address heuristics. For example, an SSID may include a phone brand or the word hotspot, while a Bluetooth name may include terms associated with earphones, watches, glasses, or cameras. A strong unnamed BLE device is also highlighted. These rules can produce false positives and false negatives, which is why the UI says possible and review, not violation.

### Part 4: Target finder (about 60 seconds)

> For closer observation, the inspector can select a Wi-Fi or BLE target from the latest scan and track it for up to sixty seconds. The finder shows dBm, a percentage relative to a baseline, and a recent trend. If recent sample groups become clearly stronger, it suggests that the inspector may be moving closer; if they become weaker, the inspector may be moving away. BLE addresses can rotate, so an unnamed target can fall back to advertisement-content similarity. That improves continuity but does not guarantee unique identification.

Show `finder-targets.png`, `signal-tracking.png`, or play `demo.gif`.

### Part 5: Technical structure (about 60 seconds)

> The project uses Kotlin and Jetpack Compose. AppViewModel manages UI state and coroutine jobs through StateFlow. SignalRepository coordinates scanning, previous-session lookup, comparison, persistence, and export. The scanner calls Android WifiManager and BluetoothLeScanner directly. Room stores rooms, scan sessions, Wi-Fi records, and BLE records. ExportFormatter produces CSV and hierarchical JSON. Unit tests cover aggregation, comparison rules, room isolation, export output, and BLE target matching.

Show the architecture diagram in the README.

### Part 6: Privacy and boundaries (about 60 seconds)

> The app does not request Internet access and needs no account or API key. Records remain on the phone unless a user deliberately exports them. However, SSIDs, device addresses, and advertisements can still be sensitive environmental data and must be handled appropriately after export. RSSI cannot be converted directly into distance because walls, bodies, device orientation, and interference all affect it. The central boundary is simple: this tool records, compares, and assists direction finding; it does not make an automated misconduct decision.

### Closing (about 20 seconds)

> In short, the demo turns “I think a signal appeared” into a traceable record of which room, which scan, which signal, what strength, and what changed. It reduces memory and paperwork while leaving the final decision with authorized staff.

## 5. 建议幻灯片结构 / Suggested Slide Outline

| 页 | 标题 | 画面 | 讲解重点 |
| --- | --- | --- | --- |
| 1 | ExamSignalScanner / 考场信号巡检 | 项目名 + 首页截图 | 一句话说明用途和“不自动定性” |
| 2 | 现场问题 / The Field Problem | 传统手抄流程与本项目流程 | 记忆困难、缺少前后轮比较 |
| 3 | 使用流程 / Workflow | 首页、扫描中、结果详情 | 房间 -> 扫描 -> 聚合 -> 对比 |
| 4 | 重点规则 / Review Flags | 规则表 | 新增、消失、增强、热点、BLE 均为线索 |
| 5 | 目标查找 / Target Finder | Finder 截图或 GIF | dBm、相对百分比、趋势，不是测距 |
| 6 | 技术架构 / Architecture | Mermaid 架构图 | Compose、ViewModel、Repository、Scanner、Room |
| 7 | 隐私与限制 / Privacy and Limits | 权限表 + 无 Internet 权限 | 本地数据、导出敏感、系统节流、地址随机化 |
| 8 | 总结 / Takeaway | 三个短语：记录、比较、复查 | 减少记忆和手抄，把判断留给人 |

## 6. 常见答辩问题 / Common Q&A

### Q1：它能判断作弊吗？ / Can it detect cheating?

不能。它只能观察 Android 提供的无线扫描元数据，整理变化并提示人工复查。信号本身不能证明设备用途、持有人或行为。

No. It observes wireless metadata exposed by Android, organizes changes, and highlights review candidates. A signal cannot prove device purpose, ownership, or behavior.

### Q2：为什么需要定位权限？ / Why is location permission required?

Android 把 Wi-Fi 扫描结果视为可能推断位置的信息，因此要求精确位置权限和系统定位服务。项目不调用 GPS 定位 API，也不保存经纬度。

Android treats Wi-Fi scan results as potentially location-revealing data, so it requires precise-location permission and enabled location services. The project does not call GPS APIs or store coordinates.

### Q3：为什么 Wi-Fi 不是实时刷新？ / Why is Wi-Fi not fully real time?

Android 会限制应用主动发起 Wi-Fi 扫描的频率。代码每 5 秒请求一次，但系统可能返回缓存结果。BLE 回调一般更连续。

Android throttles active Wi-Fi scans. The code requests a refresh every five seconds, but the system may return cached data. BLE callbacks are usually more continuous.

### Q4：RSSI 能换算成距离吗？ / Can RSSI be converted into distance?

不能可靠换算。发射功率、天线、墙体、人体、手机方向和干扰都会改变 RSSI。项目只使用短时间相对变化辅助移动方向。

Not reliably. Transmit power, antennas, walls, people, orientation, and interference all affect RSSI. The app uses only short-term relative change to assist movement direction.

### Q5：BLE 地址变了还能跟踪吗？ / What if a BLE address rotates?

已知名称设备可以按名称回退；未知设备可以比较广播内容相似度。但相似广播不保证是同一个物理设备，所以界面明确提示可能有误差。

A named device can fall back to exact name matching. An unnamed target can use advertisement similarity. Similar advertisements do not guarantee the same physical device, so the UI warns about possible error.

### Q6：数据会上传吗？ / Is data uploaded?

不会由当前应用自动上传。Manifest 没有 Internet 权限，数据保存在本机 Room 数据库，导出由用户主动触发。

Not by the current app. The manifest has no Internet permission, data is stored in a local Room database, and export is user-initiated.

### Q7：为什么比较最强 RSSI，而不是平均值？ / Why compare maximum RSSI instead of average RSSI?

当前实现用最强样本捕捉窗口内曾经出现的明显靠近信号，同时保存平均和最弱值供人工查看。代价是单个瞬时峰值可能触发增强标记，后续可以改成可配置或组合统计。

The current implementation uses the strongest sample to capture a clear close observation within the window, while retaining average and minimum values for review. A brief spike can therefore trigger the stronger flag; a future version could make the rule configurable or combine statistics.

### Q8：不同房间会不会互相误报？ / Can rooms be compared accidentally?

不会。查询上一轮时带有当前 `roomId`，测试也专门覆盖了房间隔离。

No. The previous-session query is constrained by the current `roomId`, and a unit test explicitly covers room isolation.

### Q9：为什么没有服务器？ / Why is there no backend?

这个版本优先验证现场采集、比较和导出闭环。本地优先也减少了部署复杂度和自动传输敏感扫描记录的风险。多设备集中管理属于后续独立设计问题。

This version validates the complete local collection, comparison, and export workflow first. Local-first operation also avoids deployment complexity and automatic transmission of sensitive scan records. Central multi-device management is a separate future design problem.

### Q10：模拟器结果能代表真实考场吗？ / Does the emulator represent a real exam room?

不能。模拟器适合验证页面、数据库、Wi-Fi 流程和截图；真实 BLE 密度、手机厂商限制和现场遮挡必须在授权的实体环境中测试。

No. The emulator is useful for UI, database, Wi-Fi flow, and documentation screenshots. Real BLE density, vendor restrictions, and physical obstruction require authorized testing on actual hardware.

