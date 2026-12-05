package com.example.iiuiexamattendance.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullAttendanceScreen(
    sessionConfig: ExamSessionConfig,
    records: List<AttendanceRecord>,
    onDeleteRecord: (AttendanceRecord) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Wrong Room", "Unsynced"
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
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Full Attendance Log (${records.size})",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sessionConfig.courseCode} • Room ${sessionConfig.roomNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(
                            text = "← Back",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Search by Reg No., Seat, or Sheet Serial
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Reg No., Seat, or Sheet #") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 2. Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Wrong Room", "Unsynced").forEach { filter ->
                    FilterChip(
                        selected = (selectedFilter == filter),
                        onClick = { selectedFilter = filter },
                        label = {
                            val count = when (filter) {
                                "Wrong Room" -> records.count { it.isWrongRoom }
                                "Unsynced" -> records.count { !it.isSynced }
                                else -> records.size
                            }
                            Text("$filter ($count)")
                        }
                    )
                }
            }

            // 3. Scrollable Attendance List
            if (filteredRecords.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching attendance records found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

    // Delete Confirmation Dialog
    if (recordToDelete != null) {
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text("Remove Attendance Entry?") },
            text = {
                Text("Remove ${recordToDelete!!.regNo} (Seat ${recordToDelete!!.seatLocation}) from this exam hall log?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecord(recordToDelete!!)
                        recordToDelete = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
                    Text("Cancel")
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

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (record.isWrongRoom) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (record.isWrongRoom) {
                        Text(
                            text = "WRONG ROOM",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val metaInfo = buildString {
                    append("Seat: ${record.seatLocation}")
                    if (!record.mainSheetSerial.isNullOrBlank()) {
                        append(" | Main #${record.mainSheetSerial}")
                    }
                    if (!record.extraSheetSerial.isNullOrBlank()) {
                        append(" | Extra #${record.extraSheetSerial}")
                    }
                    append(" • $timeText")
                }

                Text(
                    text = metaInfo,
                    style = MaterialTheme.typography.bodySmall
                )

                Text(
                    text = if (record.isSynced) "✓ Synced to Dept" else "● Local Offline Copy",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.isSynced) Color(0xFF2E7D32) else Color(0xFFE65100),
                    fontWeight = FontWeight.SemiBold
                )
            }

            TextButton(onClick = onRequestDelete) {
                Text(
                    text = "Delete",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}