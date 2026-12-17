package com.example.iiuiexamattendance.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.iiuiexamattendance.data.*
import com.example.iiuiexamattendance.ui.theme.*
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomAllocationScreen(
    repository: RoomAllocationRepository,
    existingPlan: RoomAllocationPlan? = null,
    onPlanSaved: (RoomAllocationPlan) -> Unit,
    onPlanDeleted: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val departments = FacultyAuthManager.FOC_DEPARTMENTS
    val isEditing = existingPlan != null
    val planId = remember(existingPlan) { existingPlan?.id ?: UUID.randomUUID().toString() }

    var selectedDept by remember(existingPlan) {
        mutableStateOf(
            existingPlan?.department?.takeIf { it in departments } ?: departments[1]
        )
    }
    var deptExpanded by remember { mutableStateOf(false) }
    var roomNumber by remember(existingPlan) { mutableStateOf(existingPlan?.roomNumber ?: "") }
    var examType by remember(existingPlan) { mutableStateOf(existingPlan?.examType ?: "Midterm") }

    var numColumnsText by remember(existingPlan) { mutableStateOf((existingPlan?.numColumns ?: 10).toString()) }
    var rowsPerColText by remember(existingPlan) { mutableStateOf((existingPlan?.rowsPerColumn ?: 6).toString()) }
    val numColumns = (numColumnsText.toIntOrNull() ?: 10).coerceIn(2, 16)
    val rowsPerCol = (rowsPerColText.toIntOrNull() ?: 6).coerceIn(2, 15)

    var columnSlots by remember(existingPlan) {
        mutableStateOf(
            existingPlan?.columnAssignments ?: List(10) { idx ->
                if (idx % 2 == 0) ColumnSlotType.COURSE_A else ColumnSlotType.FREE
            }
        )
    }

    LaunchedEffect(numColumns) {
        if (columnSlots.size != numColumns) {
            columnSlots = List(numColumns) { idx ->
                columnSlots.getOrElse(idx) {
                    if (idx % 2 == 0) ColumnSlotType.COURSE_A else ColumnSlotType.FREE
                }
            }
        }
    }

    var courseACode by remember(existingPlan) { mutableStateOf(existingPlan?.courseA?.courseCode ?: "") }
    var courseABatch by remember(existingPlan) { mutableStateOf(existingPlan?.courseA?.batchLabel ?: "BSCS F23") }
    var courseARolls by remember(existingPlan) { mutableStateOf(existingPlan?.courseA?.rawRollInput ?: "") }

    var enableSecondCourse by remember(existingPlan) { mutableStateOf(existingPlan?.courseB != null) }
    var courseBCode by remember(existingPlan) { mutableStateOf(existingPlan?.courseB?.courseCode ?: "") }
    var courseBBatch by remember(existingPlan) { mutableStateOf(existingPlan?.courseB?.batchLabel ?: "BSIT F24") }
    var courseBRolls by remember(existingPlan) { mutableStateOf(existingPlan?.courseB?.rawRollInput ?: "") }

    // 1-to-Many Invigilator Assignment
    var teacherEmailInput by remember { mutableStateOf("") }
    var assignedEmails by remember(existingPlan) {
        mutableStateOf(existingPlan?.assignedInvigilatorEmails ?: emptyList())
    }

    var showDoorPreview by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val livePlan = remember(
        planId, selectedDept, roomNumber, examType, numColumns, rowsPerCol,
        columnSlots, courseACode, courseABatch, courseARolls,
        enableSecondCourse, courseBCode, courseBBatch, courseBRolls,
        assignedEmails
    ) {
        SeatingEngine.generatePlan(
            id = planId,
            department = selectedDept,
            roomNumber = roomNumber.ifBlank { "Hall" },
            examType = examType,
            numColumns = numColumns,
            rowsPerColumn = rowsPerCol,
            columnAssignments = columnSlots,
            courseA = CourseSlotConfig(courseACode.ifBlank { "COURSE-A" }, courseABatch, courseARolls),
            courseB = if (enableSecondCourse) CourseSlotConfig(courseBCode.ifBlank { "COURSE-B" }, courseBBatch, courseBRolls) else null,
            assignedInvigilatorEmails = assignedEmails
        )
    }

    if (showDeleteConfirm && existingPlan != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Room Plan?") },
            text = { Text("Are you sure you want to permanently delete \"${existingPlan.roomNumber}\"? Invigilators assigned to it will no longer see it.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        repository.deletePlan(existingPlan.id)
                        Toast.makeText(context, "Deleted ${existingPlan.roomNumber}", Toast.LENGTH_SHORT).show()
                        onPlanDeleted()
                    }
                ) {
                    Text("Delete", color = StatusAlertText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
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
                        Text("← Rooms", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isEditing) "Edit Room Plan" else "Committee Room Designer",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${livePlan.orderedSeats.size} Seats • ${assignedEmails.size} Teachers",
                            color = IiuiGold,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Row {
                        if (isEditing) {
                            TextButton(onClick = { showDeleteConfirm = true }) {
                                Text("Delete", color = Color(0xFFFFB4AB), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        TextButton(onClick = { showDoorPreview = !showDoorPreview }) {
                            Text(
                                text = if (showDoorPreview) "Edit" else "Door List",
                                color = IiuiGold,
                                style = MaterialTheme.typography.labelLarge
                            )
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
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (livePlan.orderedSeats.isEmpty()) {
                                    Toast.makeText(context, "Add student roll numbers first.", Toast.LENGTH_SHORT).show()
                                } else {
                                    shareHallDoorList(context, livePlan)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, IiuiEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("SHARE DOOR LIST", color = IiuiEmerald, style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = {
                                when {
                                    roomNumber.isBlank() -> errorMessage = "Enter Room / Hall number."
                                    courseACode.isBlank() -> errorMessage = "Enter Primary Course Code."
                                    enableSecondCourse && courseBCode.isBlank() -> errorMessage = "Enter Course B code or turn off Second Course."
                                    enableSecondCourse && courseBRolls.isBlank() -> errorMessage = "Enter Course B roll numbers or turn off Second Course."
                                    livePlan.orderedSeats.isEmpty() -> errorMessage = "Enter at least one valid roll range or roll number."
                                    else -> {
                                        repository.savePlan(livePlan)
                                        Toast.makeText(
                                            context,
                                            if (isEditing) "Updated ${livePlan.roomNumber}!" else "Room ${livePlan.roomNumber} saved & assigned!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onPlanSaved(livePlan)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IiuiEmerald),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(50.dp)
                        ) {
                            Text(
                                text = if (isEditing) "UPDATE ROOM PLAN" else "SAVE ROOM PLAN",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (showDoorPreview) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "HALL DOOR SEATING PLAN — ${roomNumber.ifBlank { "ROOM" }.uppercase()}",
                            style = MaterialTheme.typography.titleSmall,
                            color = IiuiEmeraldDark,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Students locate their Roll Number below and sit in their assigned Column & Row.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextInkSecondary
                        )
                    }
                }

                if (livePlan.orderedSeats.isEmpty()) {
                    Text(
                        text = "No students allocated yet. Switch to 'Edit' and enter roll numbers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextInkSecondary
                    )
                } else {
                    livePlan.orderedSeats.forEach { seat ->
                        Surface(
                            color = SurfaceCard,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = seat.displayRoll,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = buildString {
                                            append(seat.courseCode)
                                            if (seat.isCrossBatchRepeater) append("  •  Cross-Batch / Repeater")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (seat.isCrossBatchRepeater) StatusPendingText else TextInkSecondary
                                    )
                                }

                                Surface(
                                    color = IiuiEmeraldSoft,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Col ${seat.columnNumber} • Row ${seat.rowNumber} (${seat.seatCode})",
                                        color = IiuiEmeraldDark,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 1: Hall Dimensions & Column Layout
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. HALL DIMENSIONS & COLUMN LAYOUT",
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

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = roomNumber,
                                onValueChange = { roomNumber = it },
                                label = { Text("Room / Hall") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = numColumnsText,
                                onValueChange = { numColumnsText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Cols") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.8f)
                            )
                            OutlinedTextField(
                                value = rowsPerColText,
                                onValueChange = { rowsPerColText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Rows") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.8f)
                            )
                        }

                        Text(
                            text = "Quick Layout Presets (Tap columns below to customize):",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextInkSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    enableSecondCourse = false
                                    columnSlots = List(numColumns) { idx ->
                                        if (idx % 2 == 0) ColumnSlotType.COURSE_A else ColumnSlotType.FREE
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("1 Course + 1 Free", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    enableSecondCourse = true
                                    columnSlots = List(numColumns) { idx ->
                                        if (idx % 2 == 0) ColumnSlotType.COURSE_A else ColumnSlotType.COURSE_B
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("2 Courses / Batches", fontSize = 11.sp)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            columnSlots.forEachIndexed { index, slot ->
                                val bgColor = when (slot) {
                                    ColumnSlotType.COURSE_A -> IiuiEmerald
                                    ColumnSlotType.COURSE_B -> IiuiGold
                                    ColumnSlotType.FREE -> SurfaceCanvas
                                }
                                val textColor = when (slot) {
                                    ColumnSlotType.COURSE_A -> Color.White
                                    ColumnSlotType.COURSE_B -> Color.White
                                    ColumnSlotType.FREE -> TextInkSecondary
                                }
                                val shortTag = when (slot) {
                                    ColumnSlotType.COURSE_A -> courseACode.ifBlank { "CRS-A" }
                                    ColumnSlotType.COURSE_B -> courseBCode.ifBlank { "CRS-B" }
                                    ColumnSlotType.FREE -> "FREE"
                                }

                                Surface(
                                    color = bgColor,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BorderHairline),
                                    modifier = Modifier
                                        .width(68.dp)
                                        .clickable {
                                            val next = when (slot) {
                                                ColumnSlotType.COURSE_A -> if (enableSecondCourse) ColumnSlotType.COURSE_B else ColumnSlotType.FREE
                                                ColumnSlotType.COURSE_B -> ColumnSlotType.FREE
                                                ColumnSlotType.FREE -> ColumnSlotType.COURSE_A
                                            }
                                            columnSlots = columnSlots.toMutableList().also { it[index] = next }
                                        }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = "COL ${index + 1}",
                                            color = textColor.copy(alpha = 0.85f),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = shortTag,
                                            color = textColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 2: Course A Roster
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
                            text = "2. COURSE A ROSTER (INCLUDES REPEATERS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = IiuiEmerald
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = courseACode,
                                onValueChange = { courseACode = it.uppercase() },
                                label = { Text("Course Code (e.g., CS-301)") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = courseABatch,
                                onValueChange = { courseABatch = it.uppercase() },
                                label = { Text("Primary Batch (e.g., F23)") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = courseARolls,
                            onValueChange = { courseARolls = it },
                            label = { Text("Roll Numbers / Ranges (e.g., 4971-4985, 4512-FOC/BSCS/F21)") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Card 3: Optional Second Course / Batch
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3. SECOND COURSE / BATCH IN HALL",
                                style = MaterialTheme.typography.labelSmall,
                                color = IiuiGold
                            )
                            Switch(
                                checked = enableSecondCourse,
                                onCheckedChange = { checked ->
                                    enableSecondCourse = checked
                                    if (checked && columnSlots.none { it == ColumnSlotType.COURSE_B }) {
                                        columnSlots = List(numColumns) { idx ->
                                            if (idx % 2 == 0) ColumnSlotType.COURSE_A else ColumnSlotType.COURSE_B
                                        }
                                    }
                                }
                            )
                        }

                        if (enableSecondCourse) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = courseBCode,
                                    onValueChange = { courseBCode = it.uppercase() },
                                    label = { Text("Course B (e.g., IT-205)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1.2f)
                                )
                                OutlinedTextField(
                                    value = courseBBatch,
                                    onValueChange = { courseBBatch = it.uppercase() },
                                    label = { Text("Batch (e.g., F24)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = courseBRolls,
                                onValueChange = { courseBRolls = it },
                                label = { Text("Course B Roll Numbers / Ranges") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Card 4: Assign Teachers / Invigilators (1-to-Many)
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
                            text = "4. ASSIGN INVIGILATORS (MULTIPLE ALLOWED)",
                            style = MaterialTheme.typography.labelSmall,
                            color = IiuiEmerald
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = teacherEmailInput,
                                onValueChange = { teacherEmailInput = it },
                                label = { Text("Teacher Email (@iiu.edu.pk)") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val clean = teacherEmailInput.trim().lowercase()
                                    when {
                                        !clean.endsWith("@iiu.edu.pk") || clean.substringBefore("@").isBlank() ->
                                            errorMessage = "Only valid @iiu.edu.pk teacher emails allowed."
                                        assignedEmails.contains(clean) ->
                                            errorMessage = "Teacher already assigned to this room."
                                        else -> {
                                            assignedEmails = assignedEmails + clean
                                            teacherEmailInput = ""
                                            errorMessage = null
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IiuiEmerald)
                            ) {
                                Text("+ Add")
                            }
                        }

                        if (assignedEmails.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                assignedEmails.forEach { email ->
                                    Surface(
                                        color = IiuiEmeraldSoft,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = email,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IiuiEmeraldDark
                                            )
                                            Text(
                                                text = "Remove",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusAlertText,
                                                modifier = Modifier.clickable {
                                                    assignedEmails = assignedEmails - email
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shareHallDoorList(context: Context, plan: RoomAllocationPlan) {
    val sb = StringBuilder()
    sb.appendLine("IIUI EXAMINATION HALL SEATING PLAN")
    sb.appendLine("Department: ${plan.department}")
    sb.appendLine("Room / Hall: ${plan.roomNumber} (${plan.numColumns} Cols x ${plan.rowsPerColumn} Rows)")
    if (plan.assignedInvigilatorEmails.isNotEmpty()) {
        sb.appendLine("Assigned Invigilators: ${plan.assignedInvigilatorEmails.joinToString(", ")}")
    }
    sb.appendLine("----------------------------------------")
    for (seat in plan.orderedSeats) {
        val tag = if (seat.isCrossBatchRepeater) " [Repeater]" else ""
        sb.appendLine("${seat.displayRoll}  ->  Col ${seat.columnNumber}, Row ${seat.rowNumber} (${seat.seatCode}) [${seat.courseCode}]$tag")
    }

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "IIUI Hall Door Seating Plan - ${plan.roomNumber}")
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Hall Door Seating List"))
}