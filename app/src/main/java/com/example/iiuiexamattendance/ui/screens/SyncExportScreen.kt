package com.example.iiuiexamattendance.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Sync & Export Report",
                        fontWeight = FontWeight.Bold
                    )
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Official Exam Hall Summary Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "EXAM SESSION SUMMARY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Department: ${sessionConfig.department}", style = MaterialTheme.typography.bodyMedium)
                    Text("Course: ${sessionConfig.courseCode} (${sessionConfig.examType})", style = MaterialTheme.typography.bodyMedium)
                    Text("Room / Hall: ${sessionConfig.roomNumber}", style = MaterialTheme.typography.bodyMedium)
                    Text("Invigilator: ${sessionConfig.invigilatorName}", style = MaterialTheme.typography.bodyMedium)

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Text(
                        text = "Total Present: $totalPresent Students",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Wrong-Room Alerts: $wrongRoomCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (wrongRoomCount > 0) MaterialTheme.colorScheme.error else Color(0xFF2E7D32),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Pending Sync: $unsyncedCount records",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // 2. Sync to Department Server Button
            Button(
                onClick = {
                    if (records.isEmpty()) {
                        Toast.makeText(context, "No records to sync.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSyncing = true
                    coroutineScope.launch {
                        delay(1000) // Simulates batch upload to IIUI Exam Portal
                        onMarkAllSynced()
                        isSyncing = false
                        Toast.makeText(context, "All $totalPresent records synced!", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = !isSyncing && unsyncedCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("SYNCING RECORDS...")
                } else {
                    Text(
                        text = if (unsyncedCount == 0 && totalPresent > 0) "ALL RECORDS SYNCED ✓" else "SYNC TO DEPARTMENT PORTAL ($unsyncedCount)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 3. Export & Share Official CSV Sheet
            OutlinedButton(
                onClick = {
                    if (records.isEmpty()) {
                        Toast.makeText(context, "Scan at least one student before exporting.", Toast.LENGTH_SHORT).show()
                    } else {
                        exportAndShareCsv(context, sessionConfig, records)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "EXPORT & SHARE CSV SHEET",
                    fontWeight = FontWeight.Bold
                )
            }

            // 4. Live CSV Preview Box
            if (records.isNotEmpty()) {
                Text(
                    text = "CSV Output Preview",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildCsvContent(sessionConfig, records).lines().take(6).joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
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