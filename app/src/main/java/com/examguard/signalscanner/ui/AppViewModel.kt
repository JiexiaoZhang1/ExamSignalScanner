package com.examguard.signalscanner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.examguard.signalscanner.SignalScannerApplication
import com.examguard.signalscanner.data.BleRecordEntity
import com.examguard.signalscanner.data.ExamRoomEntity
import com.examguard.signalscanner.data.RoomSummary
import com.examguard.signalscanner.data.SessionDetail
import com.examguard.signalscanner.data.SignalRepository
import com.examguard.signalscanner.data.WifiRecordEntity
import com.examguard.signalscanner.domain.SignalSample
import com.examguard.signalscanner.scanner.ActiveScanControl
import com.examguard.signalscanner.scanner.PermissionHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanStatus(
    val running: Boolean = false,
    val remainingMs: Long = 0,
    val wifiCount: Int = 0,
    val bleCount: Int = 0
)

data class FinderTarget(
    val type: TargetType,
    val id: String,
    val label: String,
    val subtitle: String,
    val rssi: Int,
    val advertisement: String = ""
)

enum class TargetType { WIFI, BLE }

data class FinderState(
    val targets: List<FinderTarget> = emptyList(),
    val selected: FinderTarget? = null,
    val running: Boolean = false,
    val samples: List<SignalSample> = emptyList()
)

data class AppUiState(
    val rooms: List<RoomSummary> = emptyList(),
    val selectedRoom: ExamRoomEntity? = null,
    val latestDetail: SessionDetail? = null,
    val scanStatus: ScanStatus = ScanStatus(),
    val finder: FinderState = FinderState(),
    val hasPermissions: Boolean = false,
    val locationEnabled: Boolean = false,
    val wifiEnabled: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val lastExportMessage: String? = null,
    val message: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SignalRepository =
        (application as SignalScannerApplication).repository
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var roomObserveJob: Job? = null
    private var finderJob: Job? = null
    private var scanControl: ActiveScanControl? = null

    init {
        refreshEnvironment()
        viewModelScope.launch {
            repository.observeRooms().collectLatest { rooms ->
                _uiState.update { it.copy(rooms = repository.roomSummaries(rooms)) }
            }
        }
    }

    fun refreshEnvironment() {
        val context = getApplication<Application>()
        _uiState.update {
            it.copy(
                hasPermissions = PermissionHelper.hasPermissions(context),
                locationEnabled = PermissionHelper.isLocationEnabled(context),
                wifiEnabled = PermissionHelper.isWifiEnabled(context),
                bluetoothEnabled = PermissionHelper.isBluetoothEnabled()
            )
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun openRoom(name: String) {
        viewModelScope.launch {
            val room = repository.getOrCreateRoom(name)
            selectRoom(room.id)
        }
    }

    fun selectRoom(roomId: Long) {
        roomObserveJob?.cancel()
        viewModelScope.launch {
            val room = repository.room(roomId) ?: return@launch
            _uiState.update { it.copy(selectedRoom = room) }
            loadLatest(roomId)
            roomObserveJob = viewModelScope.launch {
                repository.observeSessions(roomId).collectLatest {
                    loadLatest(roomId)
                }
            }
        }
    }

    fun closeRoom() {
        roomObserveJob?.cancel()
        roomObserveJob = null
        _uiState.update { it.copy(selectedRoom = null, latestDetail = null) }
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.clearAll()
            _uiState.update {
                it.copy(
                    selectedRoom = null,
                    latestDetail = null,
                    finder = FinderState(),
                    lastExportMessage = null,
                    message = "已清空全部记录"
                )
            }
        }
    }

    fun clearSelectedRoom() {
        val room = _uiState.value.selectedRoom ?: return
        viewModelScope.launch {
            repository.clearRoom(room.id)
            _uiState.update { it.copy(latestDetail = null, message = "已清空 ${room.name} 的记录") }
        }
    }

    fun startScan(durationMs: Long = 20_000) {
        val room = _uiState.value.selectedRoom ?: return
        if (_uiState.value.scanStatus.running) return
        refreshEnvironment()
        val current = _uiState.value
        if (!current.hasPermissions || !current.locationEnabled || !current.wifiEnabled) {
            _uiState.update { it.copy(message = "请先授予权限，并打开定位服务与 Wi‑Fi") }
            return
        }
        viewModelScope.launch {
            val control = ActiveScanControl(durationMs)
            scanControl = control
            _uiState.update { it.copy(scanStatus = ScanStatus(running = true)) }
            runCatching {
                repository.runScanWindow(room.id, control) { progress ->
                    _uiState.update {
                        it.copy(
                            scanStatus = ScanStatus(
                                running = true,
                                remainingMs = progress.remainingMs,
                                wifiCount = progress.wifiCount,
                                bleCount = progress.bleCount
                            )
                        )
                    }
                }
            }.onSuccess { detail ->
                scanControl = null
                _uiState.update {
                    it.copy(
                        latestDetail = detail,
                        scanStatus = ScanStatus(),
                        message = "巡检完成：Wi‑Fi ${detail.wifi.size}，BLE ${detail.ble.size}"
                    )
                }
                refreshFinderTargets()
            }.onFailure { error ->
                scanControl = null
                _uiState.update { it.copy(scanStatus = ScanStatus(), message = "巡检失败：${error.message}") }
            }
        }
    }

    fun stopScanEarly() {
        scanControl?.stop()
    }

    fun extendScan(extraMs: Long = 10_000) {
        scanControl?.extend(extraMs)
    }

    fun exportAll() {
        viewModelScope.launch {
            runCatching { repository.exportAll() }
                .onSuccess { result ->
                    val exportMessage = "已导出：${result.csvFile.name} / ${result.jsonFile.name}"
                    _uiState.update {
                        it.copy(lastExportMessage = exportMessage, message = exportMessage)
                    }
                }
                .onFailure { error ->
                    val exportMessage = "导出失败：${error.message}"
                    _uiState.update { it.copy(lastExportMessage = exportMessage, message = exportMessage) }
                }
        }
    }

    fun refreshFinderTargets() {
        viewModelScope.launch {
            val detail = repository.latestAnyDetail()
            val wifi = detail?.wifi.orEmpty().filter { it.present }.map {
                FinderTarget(
                    type = TargetType.WIFI,
                    id = it.key,
                    label = it.ssid,
                    subtitle = it.bssid,
                    rssi = it.rssiMax
                )
            }
            val ble = detail?.ble.orEmpty().filter { it.present }.map {
                FinderTarget(
                    type = TargetType.BLE,
                    id = it.address,
                    label = it.name,
                    subtitle = it.address,
                    rssi = it.rssiMax,
                    advertisement = it.advertisement
                )
            }
            _uiState.update { it.copy(finder = it.finder.copy(targets = wifi + ble)) }
        }
    }

    fun selectFinderTarget(target: FinderTarget) {
        _uiState.update { it.copy(finder = it.finder.copy(selected = target, samples = emptyList())) }
    }

    fun startFinder(durationMs: Long = 60_000) {
        val target = _uiState.value.finder.selected ?: return
        finderJob?.cancel()
        finderJob = viewModelScope.launch {
            _uiState.update { it.copy(finder = it.finder.copy(running = true, samples = emptyList())) }
            val collector: suspend (SignalSample) -> Unit = { sample ->
                _uiState.update { state ->
                    val samples = (state.finder.samples + sample).takeLast(40)
                    state.copy(finder = state.finder.copy(samples = samples))
                }
            }
            runCatching {
                when (target.type) {
                    TargetType.WIFI -> repository.trackWifi(target.id, durationMs, collector)
                    TargetType.BLE -> repository.trackBle(
                        targetAddress = target.id,
                        targetName = target.label,
                        targetAdvertisement = target.advertisement,
                        durationMs = durationMs,
                        onSample = collector
                    )
                }
            }.onFailure { error ->
                _uiState.update { it.copy(message = "查找失败：${error.message}") }
            }
            _uiState.update { it.copy(finder = it.finder.copy(running = false)) }
        }
    }

    fun stopFinder() {
        finderJob?.cancel()
        finderJob = null
        _uiState.update { it.copy(finder = it.finder.copy(running = false)) }
    }

    private suspend fun loadLatest(roomId: Long) {
        _uiState.update { it.copy(latestDetail = repository.latestDetail(roomId)) }
    }
}
