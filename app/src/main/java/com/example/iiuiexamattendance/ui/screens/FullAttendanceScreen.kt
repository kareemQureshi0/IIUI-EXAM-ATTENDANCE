package com.example.iiuiexamattendance.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig
import com.example.iiuiexamattendance.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FullAttendanceScreen(
    sessionConfig: ExamSessionConfig,
    records: List<AttendanceRecord>,
    onDeleteRecord: (AttendanceRecord) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var recordToDelete by remember { mutableStateOf<AttendanceRecord?>(null) }

    val filteredRecords = remember(records, searchQuery, selectedFilter) {
        records.filter { record ->
            val matchesSearch = searchQuery.isBlank() ||
                    record.regNo.contains(searchQuery.trim(), ignoreCase = true) ||
                    record.seatLocation.contains(searchQuery.trim(), ignoreCase = true) ||
                    (record.mainSheetSerial?.contains(searchQuery.trim(), ignoreCase = true) == true)

            val matchesFilter = when (selectedFilter) {
                "Wrong Room" -> record.isWrongRoom
                "Unsynced" -> !record.isSynced
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            Surface(color = IiuiEmeraldDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onBack) {
                        Text(
                            text = "← Hall",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Attendance Log (${records.size})",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sessionConfig.courseCode} • ${sessionConfig.roomNumber}",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(modifier = Modifier.width(64.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Reg No., Seat, or Sheet Serial") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = SurfaceCard,
                    focusedContainerColor = SurfaceCard
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Wrong Room", "Unsynced").forEach { filter ->
                    val count = when (filter) {
                        "Wrong Room" -> records.count { it.isWrongRoom }
                        "Unsynced" -> records.count { !it.isSynced }
                        else -> records.size
                    }
                    FilterChip(
                        selected = (selectedFilter == filter),
                        onClick = { selectedFilter = filter },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IiuiEmerald,
                            selectedLabelColor = Color.White,
                            containerColor = SurfaceCard
                        ),
                        label = { Text("$filter ($count)") }
                    )
                }
            }

            if (filteredRecords.isEmpty()) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "No matching records found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextInkSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredRecords, key = { it.id }) { record ->
                        AttendanceLogRow(
                            record = record,
                            onRequestDelete = { recordToDelete = record }
                        )
                    }
                }
            }
        }
    }

    if (recordToDelete != null) {
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text("Remove Attendance Entry?") },
            text = {
                Text("Remove ${recordToDelete!!.regNo} (Seat ${recordToDelete!!.seatLocation}) from this session?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecord(recordToDelete!!)
                        recordToDelete = null
                    }
                ) {
                    Text("Remove", color = StatusAlertText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
                    Text("Cancel", color = TextInkSecondary)
                }
            }
        )
    }
}

@Composable
private fun AttendanceLogRow(
    record: AttendanceRecord,
    onRequestDelete: () -> Unit
) {
    val timeText = remember(record.timestamp) {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(record.timestamp))
    }

    Surface(
        color = if (record.isWrongRoom) StatusAlertBg else SurfaceCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (record.isWrongRoom) StatusAlertText.copy(alpha = 0.45f) else BorderHairline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = record.regNo,
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TextInkPrimary
                    )
                    if (record.isWrongRoom) {
                        Surface(
                            color = StatusAlertText,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "WRONG ROOM",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                val metaInfo = buildString {
                    append("Seat ${record.seatLocation}")
                    if (!record.mainSheetSerial.isNullOrBlank()) {
                        append("  •  Main #${record.mainSheetSerial}")
                    }
                    if (!record.extraSheetSerial.isNullOrBlank()) {
                        append("  •  Extra #${record.extraSheetSerial}")
                    }
                    append("  •  $timeText")
                }

                Text(
                    text = metaInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextInkSecondary
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = if (record.isSynced) "SYNCED TO DEPARTMENT" else "LOCAL OFFLINE COPY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.isSynced) StatusVerifiedText else StatusPendingText
                )
            }

            TextButton(onClick = onRequestDelete) {
                Text(
                    text = "Remove",
                    color = StatusAlertText,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}