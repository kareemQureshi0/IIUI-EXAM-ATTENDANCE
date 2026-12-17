package com.example.iiuiexamattendance

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.AttendanceReportRepository
import com.example.iiuiexamattendance.data.ExamSessionConfig
import com.example.iiuiexamattendance.data.FacultyAuthManager
import com.example.iiuiexamattendance.data.RoomAllocationPlan
import com.example.iiuiexamattendance.data.RoomAllocationRepository
import com.example.iiuiexamattendance.ui.screens.*
import com.example.iiuiexamattendance.ui.theme.IIUIExamTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            IIUIExamTheme {
                Surface {
                    val context = LocalContext.current
                    val authManager = remember { FacultyAuthManager(context) }
                    val roomRepo = remember { RoomAllocationRepository(context) }
                    val reportRepo = remember { AttendanceReportRepository(context) }

                    var currentFaculty by remember { mutableStateOf(authManager.getLoggedInAccount()) }
                    var savedRoomPlans by remember { mutableStateOf(roomRepo.getAllPlans()) }
                    var syncedReports by remember { mutableStateOf(reportRepo.getAllReports()) }
                    var editingPlan by remember { mutableStateOf<RoomAllocationPlan?>(null) }

                    val navController = rememberNavController()
                    var activeSession by remember { mutableStateOf<ExamSessionConfig?>(null) }
                    val attendanceRecords = remember { mutableStateListOf<AttendanceRecord>() }
                    val isAllSynced = attendanceRecords.isNotEmpty() && attendanceRecords.all { it.isSynced }

                    NavHost(
                        navController = navController,
                        startDestination = "splash"
                    ) {
                        composable("splash") {
                            SplashScreen(
                                onSplashFinished = {
                                    val nextRoute = when {
                                        currentFaculty == null -> "auth"
                                        currentFaculty?.isCommittee == true -> "committee_dashboard"
                                        else -> "setup"
                                    }
                                    navController.navigate(nextRoute) {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("auth") {
                            FacultyAuthScreen(
                                authManager = authManager,
                                onAuthenticated = { account ->
                                    currentFaculty = account
                                    val nextRoute = if (account.isCommittee) "committee_dashboard" else "setup"
                                    navController.navigate(nextRoute) {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                },
                                onNavigateToOtp = { email, devOtp ->
                                    navController.navigate("otp/${Uri.encode(email)}/${Uri.encode(devOtp)}")
                                }
                            )
                        }

                        composable("otp/{email}/{devOtp}") { backStackEntry ->
                            val email = backStackEntry.arguments?.getString("email") ?: ""
                            val devOtp = backStackEntry.arguments?.getString("devOtp") ?: ""
                            OtpVerificationScreen(
                                email = email,
                                initialDevOtp = devOtp,
                                authManager = authManager,
                                onVerified = { account ->
                                    currentFaculty = account
                                    val nextRoute = if (account.isCommittee) "committee_dashboard" else "setup"
                                    navController.navigate(nextRoute) {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                },
                                onBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        // EXAM COMMITTEE ONLY: In-App Department Portal (Rooms, Reports, Alerts)
                        composable("committee_dashboard") {
                            CommitteeDashboardScreen(
                                committeeName = currentFaculty?.fullName ?: "",
                                savedPlans = savedRoomPlans,
                                syncedReports = syncedReports,
                                onCreateRoom = {
                                    editingPlan = null
                                    navController.navigate("room_designer")
                                },
                                onEditRoom = { plan ->
                                    editingPlan = plan
                                    navController.navigate("room_designer")
                                },
                                onDeleteRoom = { plan ->
                                    roomRepo.deletePlan(plan.id)
                                    savedRoomPlans = roomRepo.getAllPlans()
                                },
                                onSignOut = {
                                    authManager.signOut()
                                    currentFaculty = null
                                    editingPlan = null
                                    navController.navigate("auth") {
                                        popUpTo("committee_dashboard") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("room_designer") {
                            RoomAllocationScreen(
                                repository = roomRepo,
                                existingPlan = editingPlan,
                                onPlanSaved = {
                                    editingPlan = null
                                    savedRoomPlans = roomRepo.getAllPlans()
                                    navController.popBackStack()
                                },
                                onPlanDeleted = {
                                    editingPlan = null
                                    savedRoomPlans = roomRepo.getAllPlans()
                                    navController.popBackStack()
                                },
                                onBack = {
                                    editingPlan = null
                                    navController.popBackStack()
                                }
                            )
                        }

                        // INVIGILATOR ONLY: Sees ONLY rooms assigned to their email
                        composable("setup") {
                            val assignedToMe = remember(savedRoomPlans, currentFaculty) {
                                val email = currentFaculty?.email ?: ""
                                savedRoomPlans.filter { plan ->
                                    plan.assignedInvigilatorEmails.any { it.equals(email, ignoreCase = true) }
                                }
                            }
                            SessionSetupScreen(
                                defaultInvigilatorName = currentFaculty?.fullName ?: "",
                                isCommitteeMember = false,
                                savedPlans = assignedToMe,
                                onOpenRoomDesigner = {},
                                onSignOut = {
                                    authManager.signOut()
                                    currentFaculty = null
                                    navController.navigate("auth") {
                                        popUpTo("setup") { inclusive = true }
                                    }
                                },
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
                                    reportRepo.saveSyncedReport(session, attendanceRecords.toList())
                                    syncedReports = reportRepo.getAllReports()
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