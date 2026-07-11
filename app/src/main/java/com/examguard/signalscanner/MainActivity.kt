package com.examguard.signalscanner

import android.content.Intent
import android.provider.Settings
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.examguard.signalscanner.data.BleRecordEntity
import com.examguard.signalscanner.data.RoomSummary
import com.examguard.signalscanner.data.WifiRecordEntity
import com.examguard.signalscanner.domain.SignalSample
import com.examguard.signalscanner.scanner.PermissionHelper
import com.examguard.signalscanner.ui.AppUiState
import com.examguard.signalscanner.ui.AppViewModel
import com.examguard.signalscanner.ui.FinderTarget
import com.examguard.signalscanner.ui.ScanStatus
import com.examguard.signalscanner.ui.TargetType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ExamSignalScannerApp()
        }
    }

    override fun onResume() {
        super.onResume()
        // ViewModel is refreshed from Compose as well; this keeps system setting returns tidy.
    }
}

private enum class Screen { HOME, FINDER }

private enum class TargetFilter { ALL, WIFI, BLE }

@Composable
fun ExamSignalScannerApp(viewModel: AppViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var screen by remember { mutableStateOf(Screen.HOME) }

    LaunchedEffect(Unit) {
        viewModel.refreshEnvironment()
        viewModel.refreshFinderTargets()
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }
    val closeFinder = {
        viewModel.stopFinder()
        screen = Screen.HOME
    }
    BackHandler(enabled = state.selectedRoom != null || screen == Screen.FINDER) {
        if (state.selectedRoom != null) {
            viewModel.closeRoom()
        } else {
            closeFinder()
        }
    }

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Color(0xFF2563EB),
            secondary = Color(0xFF0F766E),
            surface = Color(0xFFF7F8FA),
            background = Color(0xFFF7F8FA)
        )
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color(0xFFF7F8FA)
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when {
                    state.selectedRoom != null -> RoomScreen(state, viewModel)
                    screen == Screen.FINDER -> FinderScreen(state, viewModel, onBack = closeFinder)
                    else -> HomeScreen(
                        state = state,
                        viewModel = viewModel,
                        onFinder = {
                            viewModel.refreshFinderTargets()
                            screen = Screen.FINDER
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onFinder: () -> Unit
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshEnvironment()
    }
    var roomName by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("考场信号巡检", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "按房间记录 Wi‑Fi / BLE 信号变化，只做重点复查提示，不做自动定性。",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF5B6472)
            )
        }
        item {
            StatusPanel(
                state = state,
                onPermission = { permissionLauncher.launch(PermissionHelper.requiredPermissions()) },
                onLocation = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                onWifi = { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) },
                onBluetooth = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
            )
        }
        item {
            SectionCard {
                Text("进入房间", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { roomName = it },
                        label = { Text("房间号，例如 302 / 502") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        viewModel.openRoom(roomName)
                        roomName = ""
                    }) {
                        Text("进入")
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onFinder, modifier = Modifier.weight(1f)) {
                    Text("查找信号")
                }
                OutlinedButton(onClick = { viewModel.exportAll() }, modifier = Modifier.weight(1f)) {
                    Text("导出记录")
                }
            }
            state.lastExportMessage?.let { message ->
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = Color(0xFFEFF6FF),
                    contentColor = Color(0xFF1D4ED8),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        message,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.fillMaxWidth()) {
                Text("清空全部数据")
            }
        }
        item {
            Text("房间记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (state.rooms.isEmpty()) {
            item {
                EmptyCard("还没有房间记录。输入房间号后开始第一次巡检。")
            }
        } else {
            items(state.rooms, key = { it.room.id }) { summary ->
                RoomSummaryRow(summary) { viewModel.selectRoom(summary.room.id) }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空全部数据") },
            text = { Text("所有房间、巡检会话和导出前记录都会被删除。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearAll()
                }) {
                    Text("确认清空")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun RoomScreen(state: AppUiState, viewModel: AppViewModel) {
    val room = state.selectedRoom ?: return
    var confirmClear by remember { mutableStateOf(false) }
    val sessionId = state.latestDetail?.session?.id
    var expandedWifi by remember(room.id, sessionId) { mutableStateOf(emptySet<String>()) }
    var expandedBle by remember(room.id, sessionId) { mutableStateOf(emptySet<String>()) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(room.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Text(
                    "同房间对比",
                    color = Color(0xFF5B6472),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { viewModel.closeRoom() }) {
                    Text("返回")
                }
            }
        }
        item {
            CompactControlPanel {
                if (state.scanStatus.running) {
                    val seconds = (state.scanStatus.remainingMs / 1000).toInt()
                    Column(Modifier.weight(1f)) {
                        Text("巡检中，剩余 ${seconds}s", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Wi‑Fi ${state.scanStatus.wifiCount} · BLE ${state.scanStatus.bleCount}",
                            color = Color(0xFF5B6472),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(5.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { viewModel.stopScanEarly() }) {
                        Text("结束")
                    }
                    Button(onClick = { viewModel.extendScan() }) {
                        Text("+10秒")
                    }
                } else {
                    val session = state.latestDetail?.session
                    Column(Modifier.weight(1f)) {
                        Text("巡检控制", fontWeight = FontWeight.SemiBold)
                        Text(
                            session?.let { "最近 ${time(it.startedAt)} - ${it.endedAt?.let(::clock).orEmpty()}" }
                                ?: "默认记录 20 秒窗口",
                            color = Color(0xFF5B6472),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { viewModel.startScan() }) {
                        Text("开始巡检")
                    }
                    OutlinedButton(onClick = { confirmClear = true }) {
                        Text("清空本房间")
                    }
                }
            }
        }
        if (!state.scanStatus.running && state.latestDetail == null) item {
            val session = state.latestDetail?.session
            Text(
                if (session == null) "尚无巡检结果" else "最近巡检：${time(session.startedAt)} - ${session.endedAt?.let(::time).orEmpty()}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (state.scanStatus.running) {
            item { LiveCollectionCard(state.scanStatus) }
        } else {
            item {
                val wifiRows = state.latestDetail?.wifi.orEmpty()
                RecordsSection(
                    title = "Wi‑Fi",
                    empty = "本次没有 Wi‑Fi 记录。",
                    count = wifiRows.size,
                    highlightCount = wifiRows.count { it.flags.isNotBlank() || !it.present }
                ) {
                    wifiRows.forEachIndexed { index, row ->
                        WifiRow(
                            row = row,
                            expanded = row.key in expandedWifi,
                            onToggle = {
                                expandedWifi = if (row.key in expandedWifi) {
                                    expandedWifi - row.key
                                } else {
                                    expandedWifi + row.key
                                }
                            }
                        )
                        if (index != wifiRows.lastIndex) HorizontalDivider(color = Color(0xFFE5E7EB))
                    }
                }
            }
            item {
                val bleRows = state.latestDetail?.ble.orEmpty()
                RecordsSection(
                    title = "蓝牙 / BLE",
                    empty = "本次没有 BLE 记录。",
                    count = bleRows.size,
                    highlightCount = bleRows.count { it.flags.isNotBlank() || !it.present }
                ) {
                    bleRows.forEachIndexed { index, row ->
                        BleRow(
                            row = row,
                            expanded = row.address in expandedBle,
                            onToggle = {
                                expandedBle = if (row.address in expandedBle) {
                                    expandedBle - row.address
                                } else {
                                    expandedBle + row.address
                                }
                            }
                        )
                        if (index != bleRows.lastIndex) HorizontalDivider(color = Color(0xFFE5E7EB))
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空 ${room.name}") },
            text = { Text("只删除这个房间的巡检记录，其他房间不受影响。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    viewModel.clearSelectedRoom()
                }) { Text("确认清空") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun FinderScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    var targetFilter by remember { mutableStateOf(TargetFilter.ALL) }
    val filteredTargets = remember(state.finder.targets, targetFilter) {
        state.finder.targets.filter { target ->
            when (targetFilter) {
                TargetFilter.ALL -> true
                TargetFilter.WIFI -> target.type == TargetType.WIFI
                TargetFilter.BLE -> target.type == TargetType.BLE
            }
        }
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("查找信号", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Wi‑Fi 受 Android 扫描节流限制；BLE 刷新更接近实时。", color = Color(0xFF5B6472))
                }
                TextButton(onClick = onBack) { Text("返回") }
            }
        }
        item {
            SectionCard {
                val selected = state.finder.selected
                Text(selected?.label ?: "请选择一个目标", fontWeight = FontWeight.SemiBold)
                Text(selected?.subtitle ?: "目标来自最近一次巡检结果", color = Color(0xFF5B6472))
                if (selected?.type == TargetType.BLE && selected.label.startsWith("<未知")) {
                    Text(
                        "未知蓝牙使用地址和广播指纹追踪；随机地址设备可能会有少量误差。",
                        color = Color(0xFF5B6472),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (state.finder.running) {
                    OutlinedButton(onClick = { viewModel.stopFinder() }, modifier = Modifier.fillMaxWidth()) {
                        Text("停止查找")
                    }
                } else {
                    Button(
                        onClick = { viewModel.startFinder() },
                        enabled = selected != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("开始 60 秒查找")
                    }
                }
                Spacer(Modifier.height(12.dp))
                SignalMeter(samples = state.finder.samples, targetType = selected?.type)
            }
        }
        item {
            Text("可选目标", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TargetFilterChip("全部 ${state.finder.targets.size}", targetFilter == TargetFilter.ALL) {
                    targetFilter = TargetFilter.ALL
                }
                TargetFilterChip("Wi‑Fi ${state.finder.targets.count { it.type == TargetType.WIFI }}", targetFilter == TargetFilter.WIFI) {
                    targetFilter = TargetFilter.WIFI
                }
                TargetFilterChip("BLE ${state.finder.targets.count { it.type == TargetType.BLE }}", targetFilter == TargetFilter.BLE) {
                    targetFilter = TargetFilter.BLE
                }
            }
        }
        if (state.finder.targets.isEmpty()) {
            item { EmptyCard("还没有可查找目标。先在任意房间完成一次巡检。") }
        } else if (filteredTargets.isEmpty()) {
            item { EmptyCard("这个分类下没有可查找目标。") }
        } else {
            items(filteredTargets, key = { it.type.name + it.id }) { target ->
                FinderTargetRow(target, selected = state.finder.selected?.id == target.id) {
                    viewModel.selectFinderTarget(target)
                }
            }
        }
    }
}

@Composable
private fun StatusPanel(
    state: AppUiState,
    onPermission: () -> Unit,
    onLocation: () -> Unit,
    onWifi: () -> Unit,
    onBluetooth: () -> Unit
) {
    SectionCard {
        Text("扫描准备", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        StatusLine("权限", state.hasPermissions, onPermission)
        StatusLine("定位服务", state.locationEnabled, onLocation)
        StatusLine("Wi‑Fi", state.wifiEnabled, onWifi)
        StatusLine("蓝牙", state.bluetoothEnabled, onBluetooth)
    }
}

@Composable
private fun StatusLine(label: String, ok: Boolean, action: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(if (ok) Color(0xFF16A34A) else Color(0xFFDC2626))
        Spacer(Modifier.width(8.dp))
        Text(label, modifier = Modifier.weight(1f))
        TextButton(onClick = action) {
            Text(if (ok) "已就绪" else "去设置")
        }
    }
}

@Composable
private fun RoomSummaryRow(summary: RoomSummary, onClick: () -> Unit) {
    SectionCard(
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(summary.room.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("巡检 ${summary.scanCount} 次", color = Color(0xFF5B6472))
            }
            Text(summary.latestStartedAt?.let(::time) ?: "未巡检", color = Color(0xFF5B6472))
        }
    }
}

@Composable
private fun RecordsSection(
    title: String,
    empty: String,
    count: Int,
    highlightCount: Int,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$title ($count)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            if (highlightCount > 0) {
                CompactFlag("重点 $highlightCount", Color(0xFFEA580C))
            }
        }
        Spacer(Modifier.height(4.dp))
        if (count == 0) {
            Text(empty, color = Color(0xFF5B6472))
        } else {
            Column(content = content)
        }
        }
    }
}

@Composable
private fun LiveCollectionCard(status: ScanStatus) {
    SectionCard {
        Text("正在采集结果", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "已发现 Wi‑Fi ${status.wifiCount} · BLE ${status.bleCount}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            "结束后生成新增、消失和信号增强对比。",
            color = Color(0xFF5B6472),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun WifiRow(
    row: WifiRecordEntity,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    DenseSignalRow(
        title = row.ssid,
        subtitle = "${row.bssid.ifBlank { "无 BSSID" }} · ${bandText(row.frequency)} · ${row.sampleCount} 样本",
        rssi = row.rssiMax,
        baseline = -50,
        flags = row.flags,
        present = row.present,
        typeLabel = "Wi‑Fi",
        expanded = expanded,
        onToggle = onToggle
    ) {
        DetailGrid(
            listOf(
                "SSID" to row.ssid,
                "BSSID" to row.bssid.ifBlank { "无" },
                "平均/最强/最弱" to "${row.rssiAvg} / ${row.rssiMax} / ${row.rssiMin} dBm",
                "强度基准" to "${signalPercent(row.rssiMax, -50)}%（-50 dBm = 100%）",
                "频率" to "${row.frequency} MHz · ${bandText(row.frequency)}",
                "样本数" to row.sampleCount.toString(),
                "能力" to row.capabilities.ifBlank { "无" },
                "状态" to detailStatus(row.flags, row.present)
            )
        )
    }
}

@Composable
private fun BleRow(
    row: BleRecordEntity,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    DenseSignalRow(
        title = displayBleName(row.name, row.address),
        subtitle = "${row.address} · ${row.sampleCount} 样本",
        rssi = row.rssiMax,
        baseline = -55,
        flags = row.flags,
        present = row.present,
        typeLabel = "BLE",
        expanded = expanded,
        onToggle = onToggle
    ) {
        DetailGrid(
            listOf(
                "名称" to row.name,
                "地址" to row.address,
                "平均/最强/最弱" to "${row.rssiAvg} / ${row.rssiMax} / ${row.rssiMin} dBm",
                "强度基准" to "${signalPercent(row.rssiMax, -55)}%（-55 dBm = 100%）",
                "样本数" to row.sampleCount.toString(),
                "广播摘要" to row.advertisement.ifBlank { "无" },
                "状态" to detailStatus(row.flags, row.present)
            )
        )
    }
}

@Composable
private fun DenseSignalRow(
    title: String,
    subtitle: String,
    rssi: Int,
    baseline: Int,
    flags: String,
    present: Boolean,
    typeLabel: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val percent = signalPercent(rssi, baseline)
    val accent = when {
        !present -> Color(0xFF6B7280)
        flags.isNotBlank() -> Color(0xFFEA580C)
        typeLabel == "Wi‑Fi" -> Color(0xFF2563EB)
        else -> Color(0xFF0F766E)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SignalGlyph(
                percent = percent,
                color = accent,
                modifier = Modifier.size(width = 18.dp, height = 18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (flags.isNotBlank() || !present) {
                    Spacer(Modifier.width(6.dp))
                    CompactFlag(primaryFlag(flags, present), accent)
                }
            }
            Spacer(Modifier.width(8.dp))
            StrengthCell(
                percent = percent,
                color = accent,
                modifier = Modifier.width(146.dp)
            )
        }
        if (expanded) {
            Spacer(Modifier.height(6.dp))
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun DetailGrid(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        items.forEach { (label, value) ->
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    label,
                    color = Color(0xFF64748B),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.width(92.dp)
                )
                Text(
                    value,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompactFlag(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        contentColor = color,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun StrengthCell(
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Text(
            "$percent%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.width(52.dp)
        )
        Spacer(Modifier.width(5.dp))
        SegmentedStrengthBar(
            percent = percent,
            color = color,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SegmentedStrengthBar(
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val totalSegments = 24
    val filledSegments = ceil(percent / 100f * 6f).toInt().coerceIn(1, totalSegments)
    Canvas(
        modifier = modifier
            .height(10.dp)
            .background(Color(0xFFF1F5F9), RoundedCornerShape(4.dp))
    ) {
        val gap = 1.4.dp.toPx()
        val segmentWidth = (size.width - gap * (totalSegments - 1)) / totalSegments
        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        repeat(totalSegments) { index ->
            drawRoundRect(
                color = if (index < filledSegments) color.copy(alpha = 0.92f) else Color(0xFFE2E8F0),
                topLeft = Offset(index * (segmentWidth + gap), 0f),
                size = androidx.compose.ui.geometry.Size(segmentWidth, size.height),
                cornerRadius = radius
            )
        }
    }
}

@Composable
private fun SignalGlyph(
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val bars = when {
            percent >= 100 -> 4
            percent >= 70 -> 3
            percent >= 35 -> 2
            percent >= 8 -> 1
            else -> 0
        }
        val gap = size.width * 0.09f
        val barWidth = (size.width - gap * 3) / 4
        repeat(4) { index ->
            val height = size.height * (0.25f + index * 0.18f)
            val top = size.height - height
            drawRoundRect(
                color = if (index < bars) color else Color(0xFFD1D5DB),
                topLeft = Offset(index * (barWidth + gap), top),
                size = androidx.compose.ui.geometry.Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
            )
        }
    }
}

@Composable
private fun FinderTargetRow(target: FinderTarget, selected: Boolean, onClick: () -> Unit) {
    val baseline = if (target.type == TargetType.WIFI) -50 else -55
    val accent = if (target.type == TargetType.WIFI) Color(0xFF2563EB) else Color(0xFF0F766E)
    val title = if (target.type == TargetType.BLE) displayBleName(target.label, target.subtitle) else target.label
    val subtitle = "${target.subtitle} · ${target.rssi} dBm"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        border = if (selected) BorderStroke(2.dp, accent) else null,
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (target.type == TargetType.WIFI) "Wi‑Fi" else "BLE",
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Color(0xFF5B6472), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            StrengthCell(
                percent = signalPercent(target.rssi, baseline),
                color = accent,
                modifier = Modifier.width(132.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TargetFilterChip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, maxLines = 1) }
    )
}

@Composable
private fun SignalMeter(samples: List<SignalSample>, targetType: TargetType?) {
    val latest = samples.lastOrNull()
    val baseline = if (targetType == TargetType.BLE) -55 else -50
    val percent = latest?.let { signalPercent(it.rssi, baseline) }
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(percent?.toString() ?: "--", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Text("%", modifier = Modifier.padding(bottom = 8.dp), color = Color(0xFF5B6472))
        }
        latest?.let {
            SegmentedStrengthBar(
                percent = percent ?: 1,
                color = if (targetType == TargetType.BLE) Color(0xFF0F766E) else Color(0xFF2563EB),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text("${it.rssi} dBm · ${signalHint(samples)}", color = Color(0xFF5B6472))
        } ?: Text(signalHint(samples), color = Color(0xFF5B6472))
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .background(Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
        ) {
            if (samples.size >= 2) {
                val values = samples.takeLast(30)
                val widthStep = size.width / (values.size - 1).coerceAtLeast(1)
                val path = Path()
                values.forEachIndexed { index, sample ->
                    val normalized = ((sample.rssi + 100).coerceIn(0, 70)) / 70f
                    val point = Offset(index * widthStep, size.height - normalized * size.height)
                    if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
                }
                drawPath(
                    path = path,
                    color = Color(0xFF2563EB),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun signalHint(samples: List<SignalSample>): String {
    if (samples.size < 3) return "移动手机观察信号变化，百分比越高通常越近。"
    val recent = samples.takeLast(3).map { it.rssi }.average()
    val previous = samples.dropLast(3).takeLast(3).map { it.rssi }.average()
    return when {
        recent - previous > 5 -> "信号正在增强，可能在靠近目标。"
        previous - recent > 5 -> "信号正在减弱，可能在远离目标。"
        else -> "信号变化不明显，建议换方向慢速移动。"
    }
}

private fun signalPercent(rssi: Int, baseline: Int): Int {
    val ratio = 10.0.pow((rssi - baseline) / 20.0)
    return (ratio * 100.0).roundToInt().coerceIn(1, 9999)
}

private fun bandText(frequency: Int): String {
    return when {
        frequency >= 5925 -> "6GHz"
        frequency >= 4900 -> "5GHz"
        frequency >= 2400 -> "2.4GHz"
        frequency > 0 -> "${frequency}MHz"
        else -> "未知频段"
    }
}

private fun primaryFlag(flags: String, present: Boolean): String {
    if (!present) return "消失"
    return flags.split("|").firstOrNull { it.isNotBlank() } ?: "重点"
}

private fun detailStatus(flags: String, present: Boolean): String {
    return when {
        !present -> "消失，上一轮出现但本轮未出现"
        flags.isBlank() -> "正常记录"
        else -> flags.replace("|", " / ")
    }
}

private fun displayBleName(name: String, address: String): String {
    return if (name.startsWith("<未知") || name.isBlank()) {
        "${name.ifBlank { "<未知蓝牙>" }} · ${shortAddress(address)}"
    } else {
        name
    }
}

private fun shortAddress(address: String): String {
    val parts = address.split(":").filter { it.isNotBlank() }
    return parts.takeLast(2).joinToString(":").ifBlank { address.takeLast(5).ifBlank { "--" } }
}

@Composable
private fun CompactControlPanel(
    content: @Composable RowScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(14.dp), content = content)
    }
}

@Composable
private fun EmptyCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Text(text, modifier = Modifier.padding(14.dp), color = Color(0xFF5B6472))
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(color, CircleShape)
    )
}

private fun time(timestamp: Long): String = SimpleDateFormat("MM-dd HH:mm:ss", Locale.CHINA).format(Date(timestamp))

private fun clock(timestamp: Long): String = SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(Date(timestamp))
