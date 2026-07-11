package com.examguard.signalscanner.data

import android.content.Context
import android.os.Build
import android.os.Environment
import com.examguard.signalscanner.domain.BleSignalAggregate
import com.examguard.signalscanner.domain.ExportFormatter
import com.examguard.signalscanner.domain.SignalDiffer
import com.examguard.signalscanner.domain.SignalSample
import com.examguard.signalscanner.domain.WifiSignalAggregate
import com.examguard.signalscanner.scanner.ScanProgress
import com.examguard.signalscanner.scanner.ActiveScanControl
import com.examguard.signalscanner.scanner.SignalScanner
import kotlinx.coroutines.flow.Flow
import java.io.File

data class RoomSummary(
    val room: ExamRoomEntity,
    val scanCount: Int,
    val latestStartedAt: Long?
)

data class SessionDetail(
    val session: ScanSessionEntity,
    val wifi: List<WifiRecordEntity>,
    val ble: List<BleRecordEntity>
)

data class ExportResult(
    val csvFile: File,
    val jsonFile: File
)

class SignalRepository(
    private val context: Context,
    private val dao: SignalDao,
    private val scanner: SignalScanner,
    private val differ: SignalDiffer = SignalDiffer(),
    private val formatter: ExportFormatter = ExportFormatter()
) {
    fun observeRooms(): Flow<List<ExamRoomEntity>> = dao.observeRooms()

    fun observeSessions(roomId: Long): Flow<List<ScanSessionEntity>> = dao.observeSessions(roomId)

    suspend fun roomSummaries(rooms: List<ExamRoomEntity>): List<RoomSummary> {
        return rooms.map { room ->
            RoomSummary(
                room = room,
                scanCount = dao.sessionCount(room.id),
                latestStartedAt = dao.latestSession(room.id)?.startedAt
            )
        }
    }

    suspend fun getOrCreateRoom(name: String): ExamRoomEntity {
        val cleanName = name.trim().ifBlank { "未命名房间" }
        dao.findRoomByName(cleanName)?.let { return it }
        val now = System.currentTimeMillis()
        val id = dao.insertRoom(ExamRoomEntity(name = cleanName, createdAt = now, updatedAt = now))
        return dao.getRoom(id) ?: error("Room insert failed")
    }

    suspend fun room(roomId: Long): ExamRoomEntity? = dao.getRoom(roomId)

    suspend fun latestDetail(roomId: Long): SessionDetail? {
        val session = dao.latestSession(roomId) ?: return null
        return detail(session)
    }

    suspend fun latestAnyDetail(): SessionDetail? {
        val session = dao.latestSessionAnyRoom() ?: return null
        return detail(session)
    }

    suspend fun detail(session: ScanSessionEntity): SessionDetail {
        return SessionDetail(
            session = session,
            wifi = dao.wifiForSession(session.id),
            ble = dao.bleForSession(session.id)
        )
    }

    suspend fun clearAll() = dao.clearAll()

    suspend fun clearRoom(roomId: Long) {
        dao.clearRoom(roomId)
        dao.touchRoom(roomId, System.currentTimeMillis())
    }

    suspend fun runScanWindow(
        roomId: Long,
        control: ActiveScanControl,
        onProgress: suspend (ScanProgress) -> Unit
    ): SessionDetail {
        val startedAt = System.currentTimeMillis()
        val sessionId = dao.insertSession(
            ScanSessionEntity(
                roomId = roomId,
                startedAt = startedAt,
                endedAt = null,
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}"
            )
        )
        dao.touchRoom(roomId, startedAt)
        val previousSession = dao.previousSession(roomId, sessionId)
        val previousWifi = previousSession?.let { dao.wifiForSession(it.id) }.orEmpty()
        val previousBle = previousSession?.let { dao.bleForSession(it.id) }.orEmpty()

        val result = scanner.scanWindow(control, onProgress)
        val endedAt = System.currentTimeMillis()
        dao.finishSession(sessionId, endedAt)
        dao.insertWifi(differ.diffWifi(sessionId, previousWifi, result.wifi))
        dao.insertBle(differ.diffBle(sessionId, previousBle, result.ble))
        dao.touchRoom(roomId, endedAt)
        return detail(ScanSessionEntity(sessionId, roomId, startedAt, endedAt, "${Build.MANUFACTURER} ${Build.MODEL}"))
    }

    suspend fun exportAll(): ExportResult {
        val rooms = dao.allRooms()
        val sessions = dao.allSessions()
        val wifi = sessions.associate { it.id to dao.wifiForSession(it.id) }
        val ble = sessions.associate { it.id to dao.bleForSession(it.id) }
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: File(context.filesDir, "exports")
        dir.mkdirs()
        val stamp = System.currentTimeMillis()
        val csvFile = File(dir, "exam-signal-$stamp.csv")
        val jsonFile = File(dir, "exam-signal-$stamp.json")
        csvFile.writeText(formatter.csv(rooms, sessions, wifi, ble))
        jsonFile.writeText(formatter.json(rooms, sessions, wifi, ble))
        return ExportResult(csvFile, jsonFile)
    }

    suspend fun trackWifi(
        targetKey: String,
        durationMs: Long,
        onSample: suspend (SignalSample) -> Unit
    ) = scanner.trackWifi(targetKey, durationMs, onSample)

    suspend fun trackBle(
        targetAddress: String,
        targetName: String,
        targetAdvertisement: String,
        durationMs: Long,
        onSample: suspend (SignalSample) -> Unit
    ) = scanner.trackBle(targetAddress, targetName, targetAdvertisement, durationMs, onSample)
}

fun WifiRecordEntity.toAggregate(): WifiSignalAggregate = WifiSignalAggregate(
    key = key,
    ssid = ssid,
    bssid = bssid,
    rssiAvg = rssiAvg,
    rssiMax = rssiMax,
    rssiMin = rssiMin,
    frequency = frequency,
    capabilities = capabilities,
    firstSeenAt = firstSeenAt,
    lastSeenAt = lastSeenAt,
    sampleCount = sampleCount
)

fun BleRecordEntity.toAggregate(): BleSignalAggregate = BleSignalAggregate(
    address = address,
    name = name,
    rssiAvg = rssiAvg,
    rssiMax = rssiMax,
    rssiMin = rssiMin,
    advertisement = advertisement,
    firstSeenAt = firstSeenAt,
    lastSeenAt = lastSeenAt,
    sampleCount = sampleCount
)
