package com.example.iiuiexamattendance.data

data class AttendanceRecord(
    val id: Long = System.currentTimeMillis(),
    val regNo: String,
    val verificationUrl: String? = null,
    val seatLocation: String,
    val mainSheetSerial: String? = null,
    val extraSheetSerial: String? = null,
    val isWrongRoom: Boolean = false,
    val isSynced: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)