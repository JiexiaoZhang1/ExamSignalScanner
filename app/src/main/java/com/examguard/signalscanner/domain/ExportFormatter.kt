package com.examguard.signalscanner.domain

import com.examguard.signalscanner.data.BleRecordEntity
import com.examguard.signalscanner.data.ExamRoomEntity
import com.examguard.signalscanner.data.ScanSessionEntity
import com.examguard.signalscanner.data.WifiRecordEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExportFormatter {
    fun csv(
        rooms: List<ExamRoomEntity>,
        sessions: List<ScanSessionEntity>,
        wifiBySession: Map<Long, List<WifiRecordEntity>>,
        bleBySession: Map<Long, List<BleRecordEntity>>
    ): String {
        val roomNames = rooms.associate { it.id to it.name }
        val lines = mutableListOf<String>()
        lines += csvLine(
            "type", "room", "session_id", "started_at", "ended_at", "device", "present",
            "name_or_ssid", "address_or_bssid", "rssi_avg", "rssi_max", "rssi_min",
            "frequency", "sample_count", "flags", "extra"
        )
        sessions.forEach { session ->
            val room = roomNames[session.roomId].orEmpty()
            wifiBySession[session.id].orEmpty().forEach { row ->
                lines += csvLine(
                    "wifi", room, session.id.toString(), iso(session.startedAt), session.endedAt?.let(::iso).orEmpty(),
                    session.deviceModel, row.present.toString(), row.ssid, row.bssid, row.rssiAvg.toString(),
                    row.rssiMax.toString(), row.rssiMin.toString(), row.frequency.toString(),
                    row.sampleCount.toString(), row.flags, row.capabilities
                )
            }
            bleBySession[session.id].orEmpty().forEach { row ->
                lines += csvLine(
                    "ble", room, session.id.toString(), iso(session.startedAt), session.endedAt?.let(::iso).orEmpty(),
                    session.deviceModel, row.present.toString(), row.name, row.address, row.rssiAvg.toString(),
                    row.rssiMax.toString(), row.rssiMin.toString(), "", row.sampleCount.toString(),
                    row.flags, row.advertisement
                )
            }
        }
        return lines.joinToString("\n")
    }

    fun json(
        rooms: List<ExamRoomEntity>,
        sessions: List<ScanSessionEntity>,
        wifiBySession: Map<Long, List<WifiRecordEntity>>,
        bleBySession: Map<Long, List<BleRecordEntity>>
    ): String {
        val root = JSONObject()
        root.put("exportedAt", iso(System.currentTimeMillis()))
        val roomsArray = JSONArray()
        rooms.forEach { room ->
            val roomJson = JSONObject()
                .put("id", room.id)
                .put("name", room.name)
                .put("createdAt", iso(room.createdAt))
                .put("updatedAt", iso(room.updatedAt))
            val roomSessions = JSONArray()
            sessions.filter { it.roomId == room.id }.forEach { session ->
                val sessionJson = JSONObject()
                    .put("id", session.id)
                    .put("startedAt", iso(session.startedAt))
                    .put("endedAt", session.endedAt?.let(::iso))
                    .put("deviceModel", session.deviceModel)
                    .put("wifi", JSONArray(wifiBySession[session.id].orEmpty().map(::wifiJson)))
                    .put("ble", JSONArray(bleBySession[session.id].orEmpty().map(::bleJson)))
                roomSessions.put(sessionJson)
            }
            roomJson.put("sessions", roomSessions)
            roomsArray.put(roomJson)
        }
        root.put("rooms", roomsArray)
        return root.toString(2)
    }

    private fun wifiJson(row: WifiRecordEntity): JSONObject = JSONObject()
        .put("ssid", row.ssid)
        .put("bssid", row.bssid)
        .put("present", row.present)
        .put("rssiAvg", row.rssiAvg)
        .put("rssiMax", row.rssiMax)
        .put("rssiMin", row.rssiMin)
        .put("frequency", row.frequency)
        .put("sampleCount", row.sampleCount)
        .put("flags", row.flags)
        .put("capabilities", row.capabilities)

    private fun bleJson(row: BleRecordEntity): JSONObject = JSONObject()
        .put("name", row.name)
        .put("address", row.address)
        .put("present", row.present)
        .put("rssiAvg", row.rssiAvg)
        .put("rssiMax", row.rssiMax)
        .put("rssiMin", row.rssiMin)
        .put("sampleCount", row.sampleCount)
        .put("flags", row.flags)
        .put("advertisement", row.advertisement)

    private fun csvLine(vararg values: String): String = values.joinToString(",") { value ->
        "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun iso(timestamp: Long): String = formatter.get()!!.format(Date(timestamp))

    companion object {
        private val formatter = ThreadLocal.withInitial {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
        }
    }
}
