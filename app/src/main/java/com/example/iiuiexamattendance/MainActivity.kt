package com.example.iiuiexamattendance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig
import com.example.iiuiexamattendance.ui.screens.DashboardScreen
import com.example.iiuiexamattendance.ui.screens.FullAttendanceScreen
import com.example.iiuiexamattendance.ui.screens.ScannerEntryScreen
import com.example.iiuiexamattendance.ui.screens.SessionSetupScreen
import com.example.iiuiexamattendance.ui.screens.SyncExportScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface {
                    val navController = rememberNavController()
                    var activeSession by remember { mutableStateOf<ExamSessionConfig?>(null) }
                    val attendanceRecords = remember { mutableStateListOf<AttendanceRecord>() }
                    val isAllSynced = attendanceRecords.isNotEmpty() && attendanceRecords.all { it.isSynced }

                    NavHost(
                        navController = navController,
                        startDestination = "setup"
                    ) {
                        composable("setup") {
                            SessionSetupScreen(
                                onStartSession = { config ->
                                    activeSession = config
                                    navController.navigate("dashboard") {
                                        popUpTo("setup") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("dashboard") {
                            val session = activeSession ?: return@composable
                            DashboardScreen(
                                sessionConfig = session,
                                records = attendanceRecords,
                                isOnline = isAllSynced,
                                onNavigateToScanner = {
                                    navController.navigate("scanner/false")
                                },
                                onNavigateToManualEntry = {
                                    navController.navigate("scanner/true")
                                },
                                onNavigateToFullList = {
                                    navController.navigate("full_list")
                                },
                                onNavigateToSyncExport = {
                                    navController.navigate("sync_export")
                                }
                            )
                        }

                        composable("scanner/{manualMode}") { backStackEntry ->
                            val session = activeSession ?: return@composable
                            val manualMode = backStackEntry.arguments?.getString("manualMode")?.toBoolean() ?: false
                            ScannerEntryScreen(
                                sessionConfig = session,
                                existingRegNos = attendanceRecords.map { it.regNo }.toSet(),
                                initialManualMode = manualMode,
                                onSaveRecord = { newRecord ->
                                    attendanceRecords.add(0, newRecord)
                                },
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("full_list") {
                            val session = activeSession ?: return@composable
                            FullAttendanceScreen(
                                sessionConfig = session,
                                records = attendanceRecords,
                                onDeleteRecord = { target ->
                                    attendanceRecords.remove(target)
                                },
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("sync_export") {
                            val session = activeSession ?: return@composable
                            SyncExportScreen(
                                sessionConfig = session,
                                records = attendanceRecords,
                                onMarkAllSynced = {
                                    for (i in attendanceRecords.indices) {
                                        attendanceRecords[i] = attendanceRecords[i].copy(isSynced = true)
                                    }
                                },
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}