package com.example.iiuiexamattendance.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig
import com.example.iiuiexamattendance.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
        containerColor = SurfaceCanvas,
        topBar = {
            Surface(color = IiuiEmeraldDark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IIUIExamCrestLogo(size = 34.dp, lightOnDark = true)
                        Column {
                            Text(
                                text = "${sessionConfig.courseCode} • ${sessionConfig.roomNumber}",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${sessionConfig.examType} Exam • ${sessionConfig.invigilatorName}",
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Surface(
                        color = if (isOnline) StatusVerifiedBg else StatusPendingBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isOnline) "SYNCED" else "LOCAL",
                            color = if (isOnline) StatusVerifiedText else StatusPendingText,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onNavigateToFullList,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Full Log (${records.size})",
                            color = TextInkPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Button(
                        onClick = onNavigateToSyncExport,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IiuiEmeraldDark),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Sync & Export",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Three-Column Hall Counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "PRESENT",
                    value = presentCount.toString(),
                    accentColor = IiuiEmerald,
                    bgColor = SurfaceCard,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "WRONG ROOM",
                    value = wrongRoomCount.toString(),
                    accentColor = if (wrongRoomCount > 0) StatusAlertText else TextInkSecondary,
                    bgColor = if (wrongRoomCount > 0) StatusAlertBg else SurfaceCard,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "UNSYNCED",
                    value = unsyncedCount.toString(),
                    accentColor = if (unsyncedCount > 0) StatusPendingText else StatusVerifiedText,
                    bgColor = SurfaceCard,
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Primary & Secondary Capture Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onNavigateToScanner,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IiuiEmerald),
                    modifier = Modifier
                        .weight(1.45f)
                        .height(54.dp)
                ) {
                    Text(
                        text = "SCAN QR SLIP",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onNavigateToManualEntry,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, IiuiEmerald),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IiuiEmerald),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                ) {
                    Text(
                        text = "MANUAL",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 3. Recent Activity Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT HALL ENTRIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextInkSecondary
                )
                if (sessionConfig.rollRangeStart != null && sessionConfig.rollRangeEnd != null) {
                    Text(
                        text = "Range: ${sessionConfig.rollRangeStart}–${sessionConfig.rollRangeEnd}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextInkSecondary
                    )
                }
            }

            // 4. Recent Scans Feed
            if (records.isEmpty()) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Hall Attendance Ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextInkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Scan QR Slip to verify student roll slips.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextInkSecondary
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(records.take(12), key = { it.id }) { record ->
                        RecentScanCard(record = record)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accentColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                color = accentColor,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = TextInkSecondary,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun RecentScanCard(record: AttendanceRecord) {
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
                Text(
                    text = record.regNo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TextInkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                val meta = buildString {
                    append("Seat ${record.seatLocation}")
                    if (!record.mainSheetSerial.isNullOrBlank()) {
                        append("  •  Sheet #${record.mainSheetSerial}")
                    }
                    if (!record.extraSheetSerial.isNullOrBlank()) {
                        append(" (+${record.extraSheetSerial})")
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextInkSecondary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                if (record.isWrongRoom) {
                    Surface(
                        color = StatusAlertText,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "WRONG ROOM",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextInkSecondary
                    )
                }
            }
        }
    }
}