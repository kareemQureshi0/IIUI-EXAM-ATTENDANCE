package com.example.iiuiexamattendance.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig
import com.example.iiuiexamattendance.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyncExportScreen(
    sessionConfig: ExamSessionConfig,
    records: List<AttendanceRecord>,
    onMarkAllSynced: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isSyncing by remember { mutableStateOf(false) }

    val totalPresent = records.size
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

                    Text(
                        text = "Sync & Export Report",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.width(64.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Official Hall Summary Card
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IIUIExamCrestLogo(size = 32.dp, lightOnDark = false)
                        Column {
                            Text(
                                text = "OFFICIAL HALL SUMMARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = IiuiEmerald
                            )
                            Text(
                                text = sessionConfig.department,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextInkSecondary
                            )
                        }
                    }

                    HorizontalDivider(color = BorderHairline, modifier = Modifier.padding(vertical = 4.dp))

                    SummaryLine("Course", "${sessionConfig.courseCode} (${sessionConfig.examType})")
                    SummaryLine("Room / Hall", sessionConfig.roomNumber)
                    SummaryLine("Invigilator", sessionConfig.invigilatorName)
                    SummaryLine("Total Present", "$totalPresent Students", boldValue = true)
                    SummaryLine(
                        label = "Wrong-Room Flags",
                        value = wrongRoomCount.toString(),
                        valueColor = if (wrongRoomCount > 0) StatusAlertText else StatusVerifiedText,
                        boldValue = true
                    )
                    SummaryLine(
                        label = "Sync Status",
                        value = if (unsyncedCount == 0 && totalPresent > 0) "All Synced" else "$unsyncedCount Pending",
                        valueColor = if (unsyncedCount == 0 && totalPresent > 0) StatusVerifiedText else StatusPendingText
                    )
                }
            }

            // 2. Sync Action
            Button(
                onClick = {
                    if (records.isEmpty()) {
                        Toast.makeText(context, "No records to sync.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSyncing = true
                    coroutineScope.launch {
                        delay(900)
                        onMarkAllSynced()
                        isSyncing = false
                        Toast.makeText(context, "All $totalPresent records synced.", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = !isSyncing && unsyncedCount > 0,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IiuiEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("SYNCING RECORDS...")
                } else {
                    Text(
                        text = if (unsyncedCount == 0 && totalPresent > 0) {
                            "ALL RECORDS SYNCED"
                        } else {
                            "SYNC TO DEPARTMENT PORTAL ($unsyncedCount)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 3. Export & Share CSV
            OutlinedButton(
                onClick = {
                    if (records.isEmpty()) {
                        Toast.makeText(context, "Scan at least one student first.", Toast.LENGTH_SHORT).show()
                    } else {
                        exportAndShareCsv(context, sessionConfig, records)
                    }
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, IiuiEmeraldDark),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = IiuiEmeraldDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "EXPORT & SHARE CSV SHEET",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // 4. CSV Preview Box
            if (records.isNotEmpty()) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "CSV OUTPUT PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextInkSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = buildCsvContent(sessionConfig, records).lines().take(5).joinToString("\n"),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = TextInkPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    valueColor: Color = TextInkPrimary,
    boldValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextInkSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = if (boldValue) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

private fun buildCsvContent(
    config: ExamSessionConfig,
    records: List<AttendanceRecord>
): String {
    val timeFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val sb = StringBuilder()
    sb.appendLine("Course,ExamType,Room,Invigilator,RegNo,Seat,MainSheetSerial,ExtraSheetSerial,WrongRoomFlag,ScanTime,SisVerificationUrl")
    for (r in records) {
        sb.appendLine(
            listOf(
                config.courseCode,
                config.examType,
                config.roomNumber,
                config.invigilatorName,
                r.regNo,
                r.seatLocation,
                r.mainSheetSerial ?: "N/A",
                r.extraSheetSerial ?: "N/A",
                if (r.isWrongRoom) "WRONG_ROOM" else "OK",
                timeFormatter.format(Date(r.timestamp)),
                r.verificationUrl ?: "MANUAL"
            ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
        )
    }
    return sb.toString()
}

private fun exportAndShareCsv(
    context: Context,
    config: ExamSessionConfig,
    records: List<AttendanceRecord>
) {
    try {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeCourse = config.courseCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val safeRoom = config.roomNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val csvFile = File(exportDir, "${safeCourse}_${safeRoom}_Attendance.csv")
        csvFile.writeText(buildCsvContent(config, records))

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "IIUI Exam Attendance - ${config.courseCode} (${config.roomNumber})")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Exam Attendance CSV"))
    } catch (e: Exception) {
        Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
    }
}