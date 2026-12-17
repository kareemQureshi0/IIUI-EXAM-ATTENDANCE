package com.example.iiuiexamattendance.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SyncedHallReport(
    val id: String,
    val roomNumber: String,
    val department: String,
    val courseCode: String,
    val examType: String,
    val invigilatorName: String,
    val syncedAtMillis: Long,
    val totalAllocated: Int,
    val records: List<AttendanceRecord>
) {
    val presentCount: Int get() = records.size
    val wrongRoomCount: Int get() = records.count { it.isWrongRoom }
    val absentCount: Int get() = (totalAllocated - records.count { !it.isWrongRoom }).coerceAtLeast(0)
}

class AttendanceReportRepository(context: Context) {
    private val prefs = context.getSharedPreferences("iiui_synced_reports", Context.MODE_PRIVATE)

    fun saveSyncedReport(session: ExamSessionConfig, records: List<AttendanceRecord>) {
        val all = getAllReports().toMutableList()
        val reportId = "${session.roomNumber}_${session.courseCode}".replace(" ", "_").uppercase()
        all.removeAll { it.id == reportId }

        val newReport = SyncedHallReport(
            id = reportId,
            roomNumber = session.roomNumber,
            department = session.department,
            courseCode = session.courseCode,
            examType = session.examType,
            invigilatorName = session.invigilatorName,
            syncedAtMillis = System.currentTimeMillis(),
            totalAllocated = session.allocationPlan?.orderedSeats?.size ?: 0,
            records = records.map { it.copy(isSynced = true) }
        )
        all.add(0, newReport)
        persist(all)
    }

    fun getAllReports(): List<SyncedHallReport> {
        val raw = prefs.getString("reports_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<SyncedHallReport>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val recsArr = obj.getJSONArray("records")
                val recs = mutableListOf<AttendanceRecord>()
                for (j in 0 until recsArr.length()) {
                    val r = recsArr.getJSONObject(j)
                    recs.add(
                        AttendanceRecord(
                            regNo = r.getString("regNo"),
                            verificationUrl = r.optString("verificationUrl", "").ifBlank { null },
                            seatLocation = r.getString("seatLocation"),
                            mainSheetSerial = r.optString("mainSheetSerial", "").ifBlank { null },
                            extraSheetSerial = r.optString("extraSheetSerial", "").ifBlank { null },
                            isWrongRoom = r.optBoolean("isWrongRoom", false),
                            isSynced = true
                        )
                    )
                }
                list.add(
                    SyncedHallReport(
                        id = obj.getString("id"),
                        roomNumber = obj.getString("roomNumber"),
                        department = obj.getString("department"),
                        courseCode = obj.getString("courseCode"),
                        examType = obj.getString("examType"),
                        invigilatorName = obj.getString("invigilatorName"),
                        syncedAtMillis = obj.getLong("syncedAtMillis"),
                        totalAllocated = obj.optInt("totalAllocated", 0),
                        records = recs
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun persist(reports: List<SyncedHallReport>) {
        val arr = JSONArray()
        for (rep in reports) {
            val recsArr = JSONArray()
            for (r in rep.records) {
                recsArr.put(
                    JSONObject().apply {
                        put("regNo", r.regNo)
                        put("verificationUrl", r.verificationUrl ?: "")
                        put("seatLocation", r.seatLocation)
                        put("mainSheetSerial", r.mainSheetSerial ?: "")
                        put("extraSheetSerial", r.extraSheetSerial ?: "")
                        put("isWrongRoom", r.isWrongRoom)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", rep.id)
                    put("roomNumber", rep.roomNumber)
                    put("department", rep.department)
                    put("courseCode", rep.courseCode)
                    put("examType", rep.examType)
                    put("invigilatorName", rep.invigilatorName)
                    put("syncedAtMillis", rep.syncedAtMillis)
                    put("totalAllocated", rep.totalAllocated)
                    put("records", recsArr)
                }
            )
        }
        prefs.edit().putString("reports_json", arr.toString()).apply()
    }
}