package com.example.iiuiexamattendance.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.iiuiexamattendance.data.ExamSessionConfig
import com.example.iiuiexamattendance.data.FacultyAuthManager
import com.example.iiuiexamattendance.data.RoomAllocationPlan
import com.example.iiuiexamattendance.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionSetupScreen(
    defaultInvigilatorName: String = "",
    isCommitteeMember: Boolean = false,
    savedPlans: List<RoomAllocationPlan> = emptyList(),
    onOpenRoomDesigner: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onStartSession: (ExamSessionConfig) -> Unit
) {
    val departments = FacultyAuthManager.FOC_DEPARTMENTS

    var selectedPlan by remember(savedPlans) { mutableStateOf(savedPlans.firstOrNull()) }
    var planDropdownExpanded by remember { mutableStateOf(false) }

    var selectedDept by remember {
        mutableStateOf(
            selectedPlan?.department?.takeIf { it in departments } ?: departments[1] // Default: FOC - Computer Science
        )
    }
    var deptExpanded by remember { mutableStateOf(false) }

    var courseCode by remember {
        mutableStateOf(
            selectedPlan?.let { p ->
                listOfNotNull(p.courseA.courseCode, p.courseB?.courseCode)
                    .filter { it.isNotBlank() }
                    .joinToString(" / ")
            } ?: ""
        )
    }
    var examType by remember { mutableStateOf(selectedPlan?.examType ?: "Midterm") }
    var roomNumber by remember { mutableStateOf(selectedPlan?.roomNumber ?: "") }
    var invigilatorName by remember(defaultInvigilatorName) { mutableStateOf(defaultInvigilatorName) }
    var rollStart by remember { mutableStateOf("") }
    var rollEnd by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun applyPlan(plan: RoomAllocationPlan?) {
        selectedPlan = plan
        if (plan != null) {
            if (plan.department in departments) {
                selectedDept = plan.department
            }
            courseCode = listOfNotNull(plan.courseA.courseCode, plan.courseB?.courseCode)
                .filter { it.isNotBlank() }
                .joinToString(" / ")
            examType = plan.examType
            roomNumber = plan.roomNumber
            errorMessage = null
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
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IIUIExamCrestLogo(size = 38.dp, lightOnDark = true)
                        Column {
                            Text(
                                text = if (isCommitteeMember) "FOC EXAM COMMITTEE" else "FOC INVIGILATION DUTY",
                                color = IiuiGold,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "Session & Hall Assignment",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    TextButton(onClick = onSignOut) {
                        Text(
                            text = "Sign Out",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelMedium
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = StatusAlertText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Button(
                        onClick = {
                            val startInt = rollStart.toIntOrNull()
                            val endInt = rollEnd.toIntOrNull()

                            when {
                                courseCode.isBlank() -> errorMessage = "Enter the Course Code (e.g., CS-301)."
                                roomNumber.isBlank() -> errorMessage = "Enter the Assigned Room or Hall."
                                invigilatorName.isBlank() -> errorMessage = "Enter the Invigilator Name."
                                startInt != null && endInt != null && startInt > endInt -> {
                                    errorMessage = "'From' roll number cannot exceed 'To'."
                                }
                                else -> {
                                    errorMessage = null
                                    onStartSession(
                                        ExamSessionConfig(
                                            department = selectedDept,
                                            courseCode = courseCode.trim().uppercase(),
                                            examType = examType,
                                            roomNumber = roomNumber.trim(),
                                            invigilatorName = invigilatorName.trim(),
                                            rollRangeStart = startInt,
                                            rollRangeEnd = endInt,
                                            allocationPlan = selectedPlan
                                        )
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IiuiEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = "START EXAM SESSION",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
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
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 0: Committee Room & Seating Plan (Committee Designs; Invigilators Select Only)
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, IiuiEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COMMITTEE ROOM ALLOCATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = IiuiEmerald
                        )

                        // Strictly restricted to Exam Committee Members
                        if (isCommitteeMember) {
                            Surface(
                                color = IiuiEmerald,
                                shape = RoundedCornerShape(6.dp),
                                onClick = onOpenRoomDesigner
                            ) {
                                Text(
                                    text = "+ Design Room Grid",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            Surface(
                                color = IiuiGoldSoft,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Committee Managed",
                                    color = Color(0xFF5C4308),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (savedPlans.isEmpty()) {
                        Text(
                            text = if (isCommitteeMember) {
                                "No FOC exam halls configured yet. Tap '+ Design Room Grid' to set column layouts, assign courses, and generate the Hall Door seating list."
                            } else {
                                "No pre-configured room layouts published by the Exam Committee yet. You can still start an invigilation session manually below."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextInkSecondary
                        )
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = planDropdownExpanded,
                            onExpandedChange = { planDropdownExpanded = !planDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedPlan?.let {
                                    "${it.roomNumber} — ${it.courseA.courseCode}${it.courseB?.let { b -> " & ${b.courseCode}" } ?: ""} (${it.orderedSeats.size} seats)"
                                } ?: "Manual Entry (No Committee Plan)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Assigned Hall (Published by Committee)") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = planDropdownExpanded) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = planDropdownExpanded,
                                onDismissRequest = { planDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Manual Entry (No Committee Plan)") },
                                    onClick = {
                                        applyPlan(null)
                                        planDropdownExpanded = false
                                    }
                                )
                                savedPlans.forEach { plan ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${plan.roomNumber} • ${plan.courseA.courseCode}${plan.courseB?.let { b -> " + ${b.courseCode}" } ?: ""} (${plan.orderedSeats.size} seats)"
                                            )
                                        },
                                        onClick = {
                                            applyPlan(plan)
                                            planDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (selectedPlan != null) {
                            Text(
                                text = "✓ Committee Plan Locked: ${selectedPlan!!.numColumns} Columns × ${selectedPlan!!.rowsPerColumn} Rows. Seats auto-fill on QR scan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusVerifiedText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Card 1: FOC Department & Hall Details
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "1. FACULTY OF COMPUTING — DEPARTMENT & HALL",
                        style = MaterialTheme.typography.labelSmall,
                        color = IiuiEmerald
                    )

                    ExposedDropdownMenuBox(
                        expanded = deptExpanded,
                        onExpandedChange = { deptExpanded = !deptExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedDept,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("FOC Department") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = deptExpanded,
                            onDismissRequest = { deptExpanded = false }
                        ) {
                            departments.forEach { dept ->
                                DropdownMenuItem(
                                    text = { Text(dept) },
                                    onClick = {
                                        selectedDept = dept
                                        deptExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = courseCode,
                        onValueChange = {
                            courseCode = it
                            errorMessage = null
                        },
                        label = { Text("Course Code (e.g., CS-301)") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Segmented Selector for Exam Type
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Examination Type",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextInkSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceCanvas)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Midterm" to "Seat Only",
                                "Final" to "Sheet Serials"
                            ).forEach { (type, ruleHint) ->
                                val selected = examType == type
                                Surface(
                                    color = if (selected) IiuiEmerald else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { examType = type }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = type,
                                            color = if (selected) Color.White else TextInkPrimary,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = ruleHint,
                                            color = if (selected) Color.White.copy(alpha = 0.8f) else TextInkSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = roomNumber,
                        onValueChange = {
                            roomNumber = it
                            errorMessage = null
                        },
                        label = { Text("Assigned Room / Hall (e.g., C-Block 204)") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = invigilatorName,
                        onValueChange = {
                            invigilatorName = it
                            errorMessage = null
                        },
                        label = { Text("Invigilator Full Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Card 2: Fallback Roll Range (Only if no Committee Room Plan is selected)
            if (selectedPlan == null) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "2. FALLBACK ROLL RANGE (OPTIONAL)",
                            style = MaterialTheme.typography.labelSmall,
                            color = IiuiEmerald
                        )
                        Text(
                            text = "Used only when no committee room plan is selected above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextInkSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = rollStart,
                                onValueChange = { rollStart = it.filter { ch -> ch.isDigit() } },
                                label = { Text("From (e.g., 4950)") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rollEnd,
                                onValueChange = { rollEnd = it.filter { ch -> ch.isDigit() } },
                                label = { Text("To (e.g., 5010)") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}