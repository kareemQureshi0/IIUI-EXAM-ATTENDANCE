package com.example.iiuiexamattendance.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    sessionConfig: ExamSessionConfig,
    records: List<AttendanceRecord>,
    isOnline: Boolean,
    onNavigateToScanner: () -> Unit,
    onNavigateToManualEntry: () -> Unit,
    onNavigateToFullList: () -> Unit,
    onNavigateToSyncExport: () -> Unit
) {
    val presentCount = records.size
    val wrongRoomCount = records.count { it.isWrongRoom }
    val unsyncedCount = records.count { !it.isSynced }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${sessionConfig.courseCode} | Room: ${sessionConfig.roomNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sessionConfig.examType} • ${sessionConfig.invigilatorName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                },
                actions = {
                    Surface(
                        color = if (isOnline) Color(0xFF2E7D32) else Color(0xFFEF6C00),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = if (isOnline) "ONLINE ●" else "OFFLINE ●",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Live Hall Metric Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    label = "PRESENT",
                    count = presentCount.toString(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "WRONG ROOM",
                    count = if (wrongRoomCount > 0) "$wrongRoomCount !" else "0",
                    containerColor = if (wrongRoomCount > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (wrongRoomCount > 0) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "UNSYNCED",
                    count = unsyncedCount.toString(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Primary Action: Scan Roll Number Slip QR
            Button(
                onClick = onNavigateToScanner,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "SCAN ROLL SLIP QR",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // 3. Secondary Action: Manual Entry (Fallback for damaged/missing QR)
            OutlinedButton(
                onClick = onNavigateToManualEntry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "MANUAL REG NO. ENTRY",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            HorizontalDivider()

            // 4. Recent Scans Feed
            Text(
                text = "Recent Scans (${records.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No students scanned yet.\nTap 'SCAN ROLL SLIP QR' to begin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(records.take(10), key = { it.id }) { record ->
                        RecentScanItem(record = record)
                    }
                }
            }

            // 5. Bottom Navigation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onNavigateToFullList,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("View Full List")
                }
                FilledTonalButton(
                    onClick = onNavigateToSyncExport,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Sync & Export")
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    count: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RecentScanItem(record: AttendanceRecord) {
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
                Text(
                    text = record.regNo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                val details = buildString {
                    append("Seat: ${record.seatLocation}")
                    if (!record.mainSheetSerial.isNullOrBlank()) {
                        append(" | Sheet #${record.mainSheetSerial}")
                    }
                    if (!record.extraSheetSerial.isNullOrBlank()) {
                        append(" (+${record.extraSheetSerial})")
                    }
                }
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (record.isWrongRoom) {
                Text(
                    text = "WRONG ROOM",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}