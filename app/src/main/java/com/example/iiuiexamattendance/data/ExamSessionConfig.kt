package com.example.iiuiexamattendance.data

data class ExamSessionConfig(
    val department: String,
    val courseCode: String,
    val examType: String, // "Midterm" or "Final"
    val roomNumber: String,
    val invigilatorName: String,
    val rollRangeStart: Int?,
    val rollRangeEnd: Int?,
    val allocationPlan: RoomAllocationPlan? = null
)