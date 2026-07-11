package com.examguard.signalscanner.scanner

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.examguard.signalscanner.domain.BleSignalAggregate
import com.examguard.signalscanner.domain.SignalAggregator
import com.examguard.signalscanner.domain.SignalSample
import com.examguard.signalscanner.domain.WifiSignalAggregate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class ScanWindowResult(
    val wifi: List<WifiSignalAggregate>,
    val ble: List<BleSignalAggregate>
)

data class ScanProgress(
    val remainingMs: Long,
    val wifiCount: Int,
    val bleCount: Int
)

class ActiveScanControl(durationMs: Long) {
    private val stopRequested = AtomicBoolean(false)
    private val endsAt = AtomicLong(System.currentTimeMillis() + durationMs)

    fun stop() {
        stopRequested.set(true)
    }

    fun extend(extraMs: Long) {
        endsAt.addAndGet(extraMs)
    }

    fun shouldContinue(): Boolean = !stopRequested.get() && System.currentTimeMillis() < endsAt.get()

    fun remainingMs(): Long = (endsAt.get() - System.currentTimeMillis()).coerceAtLeast(0)
}

class SignalScanner(private val context: Context) {
    private val appContext = context.applicationContext
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    suspend fun scanWindow(
        control: ActiveScanControl,
        onProgress: suspend (ScanProgress) -> Unit
    ): ScanWindowResult = withContext(Dispatchers.Default) {
        val aggregator = SignalAggregator()

        val wifiJob = launchWifiCollector(aggregator, control)
        val bleController = BleScanController(appContext, aggregator)
        bleController.start()

        try {
            while (coroutineContext.isActive && control.shouldContinue()) {
                onProgress(
                    ScanProgress(
                        remainingMs = control.remainingMs(),
                        wifiCount = aggregator.wifiResults().size,
                        bleCount = aggregator.bleResults().size
                    )
                )
                delay(500)
            }
        } finally {
            wifiJob.cancel()
            bleController.stop()
        }

        ScanWindowResult(
            wifi = aggregator.wifiResults(),
            ble = aggregator.bleResults()
        )
    }

    suspend fun trackWifi(
        targetKey: String,
        durationMs: Long,
        onSample: suspend (SignalSample) -> Unit
    ) = withContext(Dispatchers.Default) {
        val endsAt = System.currentTimeMillis() + durationMs
        while (coroutineContext.isActive && System.currentTimeMillis() < endsAt) {
            collectWifiNow().firstOrNull { it.key == targetKey }?.let {
                onSample(SignalSample(it.rssiMax, System.currentTimeMillis()))
            }
            delay(4_000)
        }
    }

    suspend fun trackBle(
        targetAddress: String,
        targetName: String,
        targetAdvertisement: String,
        durationMs: Long,
        onSample: suspend (SignalSample) -> Unit
    ) = withContext(Dispatchers.Default) {
        val adapter = BluetoothAdapter.getDefaultAdapter()
        val scanner = adapter?.bluetoothLeScanner ?: return@withContext
        if (!hasBluetoothScanPermission()) return@withContext
        val callbackScope = CoroutineScope(coroutineContext)
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                collectIfMatched(result)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach(::collectIfMatched)
            }

            private fun collectIfMatched(result: ScanResult) {
                val candidateName = result.bleName()
                val candidateAdvertisement = result.advertisementHex()
                if (
                    BleTargetMatcher.matches(
                        targetAddress = targetAddress,
                        targetName = targetName,
                        targetAdvertisement = targetAdvertisement,
                        candidateAddress = result.device.address.orEmpty(),
                        candidateName = candidateName,
                        candidateAdvertisement = candidateAdvertisement
                    )
                ) {
                    callbackScope.launch {
                        onSample(SignalSample(result.rssi, System.currentTimeMillis()))
                    }
                }
            }
        }
        try {
            @SuppressLint("MissingPermission")
            scanner.startScan(null, lowLatencySettings(), callback)
            delay(durationMs)
        } finally {
            @SuppressLint("MissingPermission")
            scanner.stopScan(callback)
        }
    }

    private fun CoroutineScope.launchWifiCollector(
        aggregator: SignalAggregator,
        control: ActiveScanControl
    ): Job = launch {
        while (isActive && control.shouldContinue()) {
            collectWifiNow().forEach { item ->
                aggregator.addWifi(
                    ssid = item.ssid,
                    bssid = item.bssid,
                    rssi = item.rssiMax,
                    frequency = item.frequency,
                    capabilities = item.capabilities,
                    seenAt = System.currentTimeMillis()
                )
            }
            delay(5_000)
        }
    }

    @SuppressLint("MissingPermission")
    private fun collectWifiNow(): List<WifiSignalAggregate> {
        if (!hasWifiScanPermission()) return emptyList()
        runCatching { wifiManager.startScan() }
        val now = System.currentTimeMillis()
        val aggregator = SignalAggregator()
        @Suppress("DEPRECATION")
        wifiManager.scanResults.orEmpty().forEach { result ->
            aggregator.addWifi(
                ssid = result.SSID.orEmpty(),
                bssid = result.BSSID.orEmpty(),
                rssi = result.level,
                frequency = result.frequency,
                capabilities = result.capabilities.orEmpty(),
                seenAt = now
            )
        }
        return aggregator.wifiResults()
    }

    private fun hasWifiScanPermission(): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineLocation && ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_WIFI_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasBluetoothScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun lowLatencySettings(): ScanSettings = ScanSettings.Builder()
        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
        .build()

    @SuppressLint("MissingPermission")
    private fun ScanResult.bleName(): String {
        return scanRecord?.deviceName
            ?: runCatching { device.name }.getOrNull()
            ?: ""
    }

    private fun ScanResult.advertisementHex(): String {
        return scanRecord?.bytes?.joinToString(" ") { "%02X".format(it) }.orEmpty()
    }
}

private class BleScanController(
    private val context: Context,
    private val aggregator: SignalAggregator
) {
    private var scanner: BluetoothLeScanner? = null
    private var callback: ScanCallback? = null

    fun start() {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return
        if (!adapter.isEnabled || !hasScanPermission()) return
        scanner = adapter.bluetoothLeScanner ?: return
        callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                add(result)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach(::add)
            }
        }
        @SuppressLint("MissingPermission")
        scanner?.startScan(
            null,
            ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
            callback
        )
    }

    fun stop() {
        val cb = callback ?: return
        @SuppressLint("MissingPermission")
        scanner?.stopScan(cb)
        callback = null
        scanner = null
    }

    private fun add(result: ScanResult) {
        val name = result.scanRecord?.deviceName
            ?: runCatching {
                @SuppressLint("MissingPermission")
                result.device.name
            }.getOrNull()
            ?: ""
        val advertisement = result.scanRecord?.bytes?.joinToString(" ") { "%02X".format(it) }.orEmpty()
        aggregator.addBle(
            address = result.device.address.orEmpty(),
            name = name,
            rssi = result.rssi,
            advertisement = advertisement.take(160),
            seenAt = System.currentTimeMillis()
        )
    }

    private fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}
