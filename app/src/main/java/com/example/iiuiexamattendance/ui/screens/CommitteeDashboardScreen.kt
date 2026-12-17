package com.example.iiuiexamattendance.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.RoomAllocationPlan
import com.example.iiuiexamattendance.data.SyncedHallReport
import com.example.iiuiexamattendance.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CommitteeDashboardScreen(
    committeeName: String,
    savedPlans: List<RoomAllocationPlan>,
    syncedReports: List<SyncedHallReport>,
    onCreateRoom: () -> Unit,
    onEditRoom: (RoomAllocationPlan) -> Unit,
    onDeleteRoom: (RoomAllocationPlan) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Rooms, 1=Reports, 2=Alerts
    var planPendingDelete by remember { mutableStateOf<RoomAllocationPlan?>(null) }

    val totalPresent = syncedReports.sumOf { it.presentCount }
    val allWrongRoomAlerts = remember(syncedReports) {
        syncedReports.flatMap { report ->
            report.records.filter { it.isWrongRoom }.map { rec -> report to rec }
        }
    }

    // Confirmation Dialog before deleting a room
    planPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { planPendingDelete = null },
            title = { Text("Delete Room Plan?") },
            text = {
                Text("Remove \"${target.roomNumber}\" (${target.courseA.courseCode}) permanently? Assigned invigilators will no longer see this room.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRoom(target)
                        Toast.makeText(context, "Deleted ${target.roomNumber}", Toast.LENGTH_SHORT).show()
                        planPendingDelete = null
                    }
                ) {
                    Text("Delete", color = StatusAlertText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { planPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            Surface(color = IiuiEmeraldDark) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IIUIExamCrestLogo(size = 38.dp, lightOnDark = true)
                            Column {
                                Text(
                                    text = "FOC DEPARTMENT PORTAL",
                                    color = IiuiGold,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = committeeName.ifBlank { "Exam Committee" },
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        TextButton(onClick = onSignOut) {
                            Text("Sign Out", color = Color.White.copy(alpha = 0.85f))
                        }
                    }

                    // 3-Tab Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            "Rooms (${savedPlans.size})",
                            "Reports (${syncedReports.size})",
                            "Alerts (${allWrongRoomAlerts.size})"
                        )
                        tabs.forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Surface(
                                color = if (active) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedTab = idx }
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) IiuiEmeraldDark else Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderHairline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    if (selectedTab == 0) {
                        Button(
                            onClick = onCreateRoom,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IiuiEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = "+ DESIGN ROOM & ASSIGN TEACHERS",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (syncedReports.isEmpty()) {
                                    Toast.makeText(context, "No synced hall reports to export yet.", Toast.LENGTH_SHORT).show()
                                } else {
                                    shareConsolidatedCsv(context, syncedReports)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IiuiEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = "EXPORT CONSOLIDATED CSV REPORT",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PortalStatCard("ROOMS", "${savedPlans.size}", IiuiEmeraldDark, Modifier.weight(1f))
                PortalStatCard("PRESENT", "$totalPresent", StatusVerifiedText, Modifier.weight(1f))
                PortalStatCard("ALERTS", "${allWrongRoomAlerts.size}", StatusAlertText, Modifier.weight(1f))
            }

            when (selectedTab) {
                0 -> RoomsTabContent(
                    savedPlans = savedPlans,
                    onEditRoom = onEditRoom,
                    onRequestDelete = { planPendingDelete = it }
                )
                1 -> ReportsTabContent(syncedReports)
                2 -> AlertsTabContent(allWrongRoomAlerts)
            }
        }
    }
}

@Composable
private fun PortalStatCard(label: String, value: String, valueColor: Color, modifier: Modifier) {
    Surface(
        color = SurfaceCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextInkSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}

@Composable
private fun RoomsTabContent(
    savedPlans: List<RoomAllocationPlan>,
    onEditRoom: (RoomAllocationPlan) -> Unit,
    onRequestDelete: (RoomAllocationPlan) -> Unit
) {
    if (savedPlans.isEmpty()) {
        EmptyPortalCard("No rooms configured yet. Tap '+ Design Room & Assign Teachers' below to build a seating grid and assign invigilators.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(savedPlans, key = { it.id }) { plan ->
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${plan.roomNumber} • ${plan.courseA.courseCode}${plan.courseB?.let { " & ${it.courseCode}" } ?: ""}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IiuiEmeraldDark,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { onEditRoom(plan) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Edit", color = IiuiEmerald, style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(
                                    onClick = { onRequestDelete(plan) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Delete", color = StatusAlertText, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Text(
                            text = "${plan.numColumns} Cols × ${plan.rowsPerColumn} Rows • ${plan.orderedSeats.size} seats • ${plan.examType}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextInkSecondary
                        )
                        Text(
                            text = if (plan.assignedInvigilatorEmails.isEmpty()) {
                                "Assigned Teachers: None yet"
                            } else {
                                "Assigned (${plan.assignedInvigilatorEmails.size}): ${plan.assignedInvigilatorEmails.joinToString(", ")}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IiuiEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsTabContent(syncedReports: List<SyncedHallReport>) {
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    if (syncedReports.isEmpty()) {
        EmptyPortalCard("No attendance reports synced yet. Once invigilators tap 'Sync to Department Portal' after an exam, their hall summaries appear here automatically.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(syncedReports, key = { it.id }) { report ->
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${report.roomNumber} • ${report.courseCode}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IiuiEmeraldDark
                            )
                            Text(
                                text = timeFmt.format(Date(report.syncedAtMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextInkSecondary
                            )
                        }
                        Text(
                            text = "${report.department} • ${report.examType} • By ${report.invigilatorName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextInkSecondary
                        )
                        Text(
                            text = if (report.totalAllocated > 0) {
                                "Present: ${report.presentCount}  •  Absent: ${report.absentCount}  •  Wrong Room: ${report.wrongRoomCount}"
                            } else {
                                "Present: ${report.presentCount}  •  Wrong Room: ${report.wrongRoomCount}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusVerifiedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertsTabContent(alerts: List<Pair<SyncedHallReport, AttendanceRecord>>) {
    if (alerts.isEmpty()) {
        EmptyPortalCard("No wrong-room or unallocated student alerts across synced halls.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(alerts.size) { index ->
                val (report, rec) = alerts[index]
                Surface(
                    color = StatusAlertBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StatusAlertText.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = rec.regNo,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = StatusAlertText
                        )
                        Text(
                            text = "Found in ${report.roomNumber} (${report.courseCode}) • Seat ${rec.seatLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextInkPrimary
                        )
                        Text(
                            text = "Reported by: ${report.invigilatorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextInkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPortalCard(message: String) {
    Surface(
        color = SurfaceCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextInkSecondary,
            modifier = Modifier.padding(20.dp)
        )
    }
}

private fun shareConsolidatedCsv(context: Context, reports: List<SyncedHallReport>) {
    val sb = StringBuilder()
    sb.appendLine("Department,Room,Course,ExamType,Invigilator,RegNo,Seat,MainSheet,ExtraSheet,WrongRoom")
    for (rep in reports) {
        for (r in rep.records) {
            sb.appendLine(
                "\"${rep.department}\",\"${rep.roomNumber}\",\"${rep.courseCode}\",\"${rep.examType}\"," +
                        "\"${rep.invigilatorName}\",\"${r.regNo}\",\"${r.seatLocation}\"," +
                        "\"${r.mainSheetSerial ?: ""}\",\"${r.extraSheetSerial ?: ""}\",\"${if (r.isWrongRoom) "YES" else "NO"}\""
            )
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "IIUI FOC Consolidated Exam Attendance Report")
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Share Consolidated CSV Report"))
}