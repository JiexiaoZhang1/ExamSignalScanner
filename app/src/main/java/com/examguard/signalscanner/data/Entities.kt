package com.examguard.signalscanner.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exam_rooms",
    indices = [Index(value = ["name"], unique = true)]
)
data class ExamRoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "scan_sessions",
    foreignKeys = [
        ForeignKey(
            entity = ExamRoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("roomId"), Index("startedAt")]
)
data class ScanSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomId: Long,
    val startedAt: Long,
    val endedAt: Long?,
    val deviceModel: String,
    val note: String = ""
)

@Entity(
    tableName = "wifi_records",
    foreignKeys = [
        ForeignKey(
            entity = ScanSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("key")]
)
data class WifiRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val key: String,
    val ssid: String,
    val bssid: String,
    val rssiAvg: Int,
    val rssiMax: Int,
    val rssiMin: Int,
    val frequency: Int,
    val capabilities: String,
    val firstSeenAt: Long,
    val lastSeenAt: Long,
    val sampleCount: Int,
    val present: Boolean,
    val flags: String
)

@Entity(
    tableName = "ble_records",
    foreignKeys = [
        ForeignKey(
            entity = ScanSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("address")]
)
data class BleRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val address: String,
    val name: String,
    val rssiAvg: Int,
    val rssiMax: Int,
    val rssiMin: Int,
    val advertisement: String,
    val firstSeenAt: Long,
    val lastSeenAt: Long,
    val sampleCount: Int,
    val present: Boolean,
    val flags: String
)
