package com.example.iiuiexamattendance.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class ColumnSlotType {
    COURSE_A,
    COURSE_B,
    FREE
}

data class CourseSlotConfig(
    val courseCode: String,
    val batchLabel: String, // e.g., "BSCS F23" or "BSIT F24"
    val rawRollInput: String // Accepts ranges like "4971-4980" and individual rolls like "4512-FOC/BSCS/F21"
)

data class SeatAssignment(
    val rollIdentifier: String,
    val displayRoll: String,
    val courseCode: String,
    val columnNumber: Int, // 1-based
    val rowNumber: Int,    // 1-based
    val isCrossBatchRepeater: Boolean = false
) {
    val seatCode: String get() = "C$columnNumber-R$rowNumber"
}

data class RoomAllocationPlan(
    val id: String,
    val department: String,
    val roomNumber: String,
    val examType: String, // "Midterm" or "Final"
    val numColumns: Int,
    val rowsPerColumn: Int,
    val columnAssignments: List<ColumnSlotType>,
    val courseA: CourseSlotConfig,
    val courseB: CourseSlotConfig?,
    val seatMap: Map<String, SeatAssignment>,
    val orderedSeats: List<SeatAssignment>,
    val assignedInvigilatorEmails: List<String> = emptyList() // 1-to-Many: multiple teachers per room
)

object SeatingEngine {

    fun parseRosterTokens(rawInput: String, primaryBatchTag: String): List<Pair<String, Boolean>> {
        val result = mutableListOf<Pair<String, Boolean>>()
        val seen = mutableSetOf<String>()

        val tokens = rawInput
            .split(",", "\n", ";", " ")
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }

        val rangeRegex = Regex("""^(\d{3,6})\s*-\s*(\d{3,6})$""")
        val batchRegex = Regex("""/([FS]\d{2})$""", RegexOption.IGNORE_CASE)

        for (token in tokens) {
            val rangeMatch = rangeRegex.matchEntire(token)
            if (rangeMatch != null) {
                val start = rangeMatch.groupValues[1].toIntOrNull() ?: continue
                val end = rangeMatch.groupValues[2].toIntOrNull() ?: continue
                if (start <= end && (end - start) <= 500) {
                    for (num in start..end) {
                        val key = num.toString()
                        if (seen.add(key)) {
                            result.add(key to false)
                        }
                    }
                }
            } else {
                if (seen.add(token)) {
                    val tokenBatch = batchRegex.find(token)?.groupValues?.get(1)?.uppercase()
                    val isRepeater = primaryBatchTag.isNotBlank() &&
                            tokenBatch != null &&
                            !primaryBatchTag.uppercase().contains(tokenBatch)
                    result.add(token to isRepeater)
                }
            }
        }
        return result
    }

    fun generatePlan(
        id: String,
        department: String,
        roomNumber: String,
        examType: String,
        numColumns: Int,
        rowsPerColumn: Int,
        columnAssignments: List<ColumnSlotType>,
        courseA: CourseSlotConfig,
        courseB: CourseSlotConfig?,
        assignedInvigilatorEmails: List<String> = emptyList()
    ): RoomAllocationPlan {
        val rosterA = parseRosterTokens(courseA.rawRollInput, courseA.batchLabel)
        val rosterB = if (courseB != null && courseB.courseCode.isNotBlank()) {
            parseRosterTokens(courseB.rawRollInput, courseB.batchLabel)
        } else {
            emptyList()
        }

        val orderedSeats = mutableListOf<SeatAssignment>()
        val lookupMap = mutableMapOf<String, SeatAssignment>()

        var idxA = 0
        var idxB = 0

        for (colIndex in 0 until numColumns) {
            val slotType = columnAssignments.getOrElse(colIndex) { ColumnSlotType.FREE }
            val colNum = colIndex + 1

            for (rowNum in 1..rowsPerColumn) {
                when (slotType) {
                    ColumnSlotType.COURSE_A -> {
                        if (idxA < rosterA.size) {
                            val (rollStr, isRepeater) = rosterA[idxA++]
                            val seat = SeatAssignment(
                                rollIdentifier = rollStr,
                                displayRoll = rollStr,
                                courseCode = courseA.courseCode.trim().uppercase(),
                                columnNumber = colNum,
                                rowNumber = rowNum,
                                isCrossBatchRepeater = isRepeater
                            )
                            orderedSeats.add(seat)
                            registerSeatKeys(lookupMap, seat)
                        }
                    }
                    ColumnSlotType.COURSE_B -> {
                        if (courseB != null && idxB < rosterB.size) {
                            val (rollStr, isRepeater) = rosterB[idxB++]
                            val seat = SeatAssignment(
                                rollIdentifier = rollStr,
                                displayRoll = rollStr,
                                courseCode = courseB.courseCode.trim().uppercase(),
                                columnNumber = colNum,
                                rowNumber = rowNum,
                                isCrossBatchRepeater = isRepeater
                            )
                            orderedSeats.add(seat)
                            registerSeatKeys(lookupMap, seat)
                        }
                    }
                    ColumnSlotType.FREE -> {
                        // Intentionally left empty
                    }
                }
            }
        }

        return RoomAllocationPlan(
            id = id,
            department = department,
            roomNumber = roomNumber.trim(),
            examType = examType,
            numColumns = numColumns,
            rowsPerColumn = rowsPerColumn,
            columnAssignments = columnAssignments,
            courseA = courseA,
            courseB = courseB,
            seatMap = lookupMap,
            orderedSeats = orderedSeats,
            assignedInvigilatorEmails = assignedInvigilatorEmails
                .map { it.trim().lowercase() }
                .filter { it.isNotBlank() }
                .distinct()
        )
    }

    private fun registerSeatKeys(map: MutableMap<String, SeatAssignment>, seat: SeatAssignment) {
        val fullKey = seat.rollIdentifier.trim().uppercase()
        map[fullKey] = seat
        val numericPrefix = fullKey.takeWhile { it.isDigit() }
        if (numericPrefix.isNotBlank() && !map.containsKey(numericPrefix)) {
            map[numericPrefix] = seat
        }
    }

    fun findSeatForStudent(plan: RoomAllocationPlan?, scannedRegNo: String): SeatAssignment? {
        if (plan == null) return null
        val clean = scannedRegNo.trim().uppercase()
        plan.seatMap[clean]?.let { return it }
        val numericPrefix = clean.takeWhile { it.isDigit() }
        if (numericPrefix.isNotBlank()) {
            plan.seatMap[numericPrefix]?.let { return it }
        }
        return null
    }
}

class RoomAllocationRepository(context: Context) {
    private val prefs = context.getSharedPreferences("iiui_room_allocations", Context.MODE_PRIVATE)

    fun savePlan(plan: RoomAllocationPlan) {
        val all = getAllPlans().filterNot { it.id == plan.id }.toMutableList()
        all.add(0, plan)
        persistPlans(all)
    }

    fun deletePlan(planId: String) {
        val remaining = getAllPlans().filterNot { it.id == planId }
        persistPlans(remaining)
    }

    fun getPlanById(planId: String): RoomAllocationPlan? {
        return getAllPlans().firstOrNull { it.id == planId }
    }

    private fun persistPlans(plans: List<RoomAllocationPlan>) {
        val array = JSONArray()
        for (p in plans) {
            val obj = JSONObject().apply {
                put("id", p.id)
                put("department", p.department)
                put("roomNumber", p.roomNumber)
                put("examType", p.examType)
                put("numColumns", p.numColumns)
                put("rowsPerColumn", p.rowsPerColumn)
                put("cols", JSONArray(p.columnAssignments.map { it.name }))
                put("courseACode", p.courseA.courseCode)
                put("courseABatch", p.courseA.batchLabel)
                put("courseARolls", p.courseA.rawRollInput)
                put("hasCourseB", p.courseB != null)
                if (p.courseB != null) {
                    put("courseBCode", p.courseB.courseCode)
                    put("courseBBatch", p.courseB.batchLabel)
                    put("courseBRolls", p.courseB.rawRollInput)
                }
                put("assignedEmails", JSONArray(p.assignedInvigilatorEmails))
            }
            array.put(obj)
        }
        prefs.edit().putString("plans_json", array.toString()).apply()
    }

    fun getAllPlans(): List<RoomAllocationPlan> {
        val raw = prefs.getString("plans_json", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<RoomAllocationPlan>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val colsArr = obj.optJSONArray("cols") ?: continue
                val cols = (0 until colsArr.length()).map { idx ->
                    try {
                        ColumnSlotType.valueOf(colsArr.getString(idx))
                    } catch (e: Exception) {
                        ColumnSlotType.FREE
                    }
                }
                val courseA = CourseSlotConfig(
                    courseCode = obj.optString("courseACode", ""),
                    batchLabel = obj.optString("courseABatch", ""),
                    rawRollInput = obj.optString("courseARolls", "")
                )
                val courseB = if (obj.optBoolean("hasCourseB", false)) {
                    CourseSlotConfig(
                        courseCode = obj.optString("courseBCode", ""),
                        batchLabel = obj.optString("courseBBatch", ""),
                        rawRollInput = obj.optString("courseBRolls", "")
                    )
                } else null

                val emailsArr = obj.optJSONArray("assignedEmails")
                val assignedEmails = if (emailsArr != null) {
                    (0 until emailsArr.length()).map { idx -> emailsArr.getString(idx) }
                } else emptyList()

                list.add(
                    SeatingEngine.generatePlan(
                        id = obj.getString("id"),
                        department = obj.optString("department", FacultyAuthManager.FOC_DEPARTMENTS[1]),
                        roomNumber = obj.optString("roomNumber", "Hall"),
                        examType = obj.optString("examType", "Midterm"),
                        numColumns = obj.optInt("numColumns", 10),
                        rowsPerColumn = obj.optInt("rowsPerColumn", 6),
                        columnAssignments = cols,
                        courseA = courseA,
                        courseB = courseB,
                        assignedInvigilatorEmails = assignedEmails
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getPlansForInvigilator(email: String): List<RoomAllocationPlan> {
        val clean = email.trim().lowercase()
        return getAllPlans().filter { plan ->
            plan.assignedInvigilatorEmails.any { it.trim().lowercase() == clean }
        }
    }
}