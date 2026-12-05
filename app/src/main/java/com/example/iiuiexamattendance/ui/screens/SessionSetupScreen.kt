package com.example.iiuiexamattendance.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.iiuiexamattendance.data.ExamSessionConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionSetupScreen(
    onStartSession: (ExamSessionConfig) -> Unit
) {
    val departments = listOf(
        "FOC - Computer Science & SE",
        "FET - Electrical & Mechanical Eng.",
        "FMS - Management Sciences",
        "FBAS - Basic & Applied Sciences",
        "FSL - Shariah & Law",
        "FLL - Languages & Literature",
        "FSS - Social Sciences"
    )

    var selectedDept by remember { mutableStateOf(departments[0]) }
    var deptExpanded by remember { mutableStateOf(false) }

    var courseCode by remember { mutableStateOf("") }
    var examType by remember { mutableStateOf("Midterm") }
    var roomNumber by remember { mutableStateOf("") }
    var invigilatorName by remember { mutableStateOf("") }
    var rollStart by remember { mutableStateOf("") }
    var rollEnd by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "IIUI Exam Hall Attendance",
                        fontWeight = FontWeight.Bold
                    )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Exam Hall Configuration",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            // 1. Faculty / Department Dropdown
            ExposedDropdownMenuBox(
                expanded = deptExpanded,
                onExpandedChange = { deptExpanded = !deptExpanded }
            ) {
                OutlinedTextField(
                    value = selectedDept,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Faculty / Department") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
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

            // 2. Course Code
            OutlinedTextField(
                value = courseCode,
                onValueChange = { courseCode = it },
                label = { Text("Course Code (e.g., CS-301)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )

            // 3. Exam Type (Midterm / Final)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Exam Type:", style = MaterialTheme.typography.bodyLarge)
                listOf("Midterm", "Final").forEach { type ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = (examType == type),
                            onClick = { examType = type }
                        )
                        Text(text = type)
                    }
                }
            }

            // 4. Assigned Room / Hall
            OutlinedTextField(
                value = roomNumber,
                onValueChange = { roomNumber = it },
                label = { Text("Assigned Room / Hall (e.g., C-Block 204)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            // 5. Invigilator Name
            OutlinedTextField(
                value = invigilatorName,
                onValueChange = { invigilatorName = it },
                label = { Text("Invigilator Name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // 6. Optional Expected Roll Range (Offline Wrong-Room Detection)
            Text(
                text = "Expected Roll Number Range (Optional)",
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                text = "Used offline to alert if a student sits in the wrong exam room.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rollEnd,
                    onValueChange = { rollEnd = it.filter { ch -> ch.isDigit() } },
                    label = { Text("To (e.g., 5010)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 7. Start Session Button
            Button(
                onClick = {
                    val startInt = rollStart.toIntOrNull()
                    val endInt = rollEnd.toIntOrNull()

                    when {
                        courseCode.isBlank() -> errorMessage = "Please enter the Course Code."
                        roomNumber.isBlank() -> errorMessage = "Please enter the Assigned Room."
                        invigilatorName.isBlank() -> errorMessage = "Please enter the Invigilator Name."
                        startInt != null && endInt != null && startInt > endInt -> {
                            errorMessage = "'From' roll number cannot be greater than 'To'."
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
                                    rollRangeEnd = endInt
                                )
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "START EXAM SESSION",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}