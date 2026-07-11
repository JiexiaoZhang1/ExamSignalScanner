package com.examguard.signalscanner.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SignalDao {
    @Query("SELECT * FROM exam_rooms ORDER BY updatedAt DESC")
    fun observeRooms(): Flow<List<ExamRoomEntity>>

    @Query("SELECT * FROM exam_rooms WHERE id = :roomId LIMIT 1")
    suspend fun getRoom(roomId: Long): ExamRoomEntity?

    @Query("SELECT * FROM exam_rooms WHERE lower(name) = lower(:name) LIMIT 1")
    suspend fun findRoomByName(name: String): ExamRoomEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRoom(room: ExamRoomEntity): Long

    @Query("UPDATE exam_rooms SET updatedAt = :updatedAt WHERE id = :roomId")
    suspend fun touchRoom(roomId: Long, updatedAt: Long)

    @Query("DELETE FROM exam_rooms")
    suspend fun clearAll()

    @Query("DELETE FROM scan_sessions WHERE roomId = :roomId")
    suspend fun clearRoom(roomId: Long)

    @Insert
    suspend fun insertSession(session: ScanSessionEntity): Long

    @Query("UPDATE scan_sessions SET endedAt = :endedAt WHERE id = :sessionId")
    suspend fun finishSession(sessionId: Long, endedAt: Long)

    @Query("SELECT * FROM scan_sessions WHERE roomId = :roomId ORDER BY startedAt DESC")
    fun observeSessions(roomId: Long): Flow<List<ScanSessionEntity>>

    @Query("SELECT * FROM scan_sessions WHERE roomId = :roomId AND id != :excludeSessionId AND endedAt IS NOT NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun previousSession(roomId: Long, excludeSessionId: Long): ScanSessionEntity?

    @Query("SELECT * FROM scan_sessions WHERE roomId = :roomId AND endedAt IS NOT NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun latestSession(roomId: Long): ScanSessionEntity?

    @Query("SELECT * FROM scan_sessions WHERE endedAt IS NOT NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun latestSessionAnyRoom(): ScanSessionEntity?

    @Query("SELECT COUNT(*) FROM scan_sessions WHERE roomId = :roomId AND endedAt IS NOT NULL")
    suspend fun sessionCount(roomId: Long): Int

    @Insert
    suspend fun insertWifi(records: List<WifiRecordEntity>)

    @Insert
    suspend fun insertBle(records: List<BleRecordEntity>)

    @Query("SELECT * FROM wifi_records WHERE sessionId = :sessionId ORDER BY present DESC, flags DESC, rssiMax DESC")
    suspend fun wifiForSession(sessionId: Long): List<WifiRecordEntity>

    @Query("SELECT * FROM ble_records WHERE sessionId = :sessionId ORDER BY present DESC, flags DESC, rssiMax DESC")
    suspend fun bleForSession(sessionId: Long): List<BleRecordEntity>

    @Query("SELECT * FROM scan_sessions WHERE endedAt IS NOT NULL ORDER BY startedAt ASC")
    suspend fun allSessions(): List<ScanSessionEntity>

    @Query("SELECT * FROM exam_rooms ORDER BY name ASC")
    suspend fun allRooms(): List<ExamRoomEntity>
}
