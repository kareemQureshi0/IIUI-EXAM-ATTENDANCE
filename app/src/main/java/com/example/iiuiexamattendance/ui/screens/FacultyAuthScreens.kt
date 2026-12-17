package com.example.iiuiexamattendance.ui.screens

import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.iiuiexamattendance.data.FacultyAccount
import com.example.iiuiexamattendance.data.FacultyAuthManager
import com.example.iiuiexamattendance.data.FacultyRole
import com.example.iiuiexamattendance.data.SignInResult
import com.example.iiuiexamattendance.ui.theme.*

@Composable
fun FacultyAuthScreen(
    authManager: FacultyAuthManager,
    onAuthenticated: (FacultyAccount) -> Unit,
    onNavigateToOtp: (email: String, devOtp: String) -> Unit
) {
    val context = LocalContext.current
    var isSignUpMode by remember { mutableStateOf(false) }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(FacultyRole.INVIGILATOR) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IIUIExamCrestLogo(size = 38.dp, lightOnDark = true)
                    Column {
                        Text(
                            text = "FACULTY OF COMPUTING • IIUI",
                            color = IiuiGold,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = if (isSignUpMode) "Create Faculty Account" else "Faculty Exam Portal",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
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
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode Switcher (Sign In / Sign Up)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(false to "Sign In", true to "Sign Up").forEach { (mode, label) ->
                    val active = isSignUpMode == mode
                    Surface(
                        color = if (active) IiuiEmerald else Color.Transparent,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                isSignUpMode = mode
                                errorMessage = null
                            }
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else TextInkPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }

            // Form Card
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
                        text = if (isSignUpMode) "FOC FACULTY REGISTRATION" else "VERIFIED FACULTY LOGIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = IiuiEmerald
                    )

                    if (isSignUpMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = {
                                    firstName = it
                                    errorMessage = null
                                },
                                label = { Text("First Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = lastName,
                                onValueChange = {
                                    lastName = it
                                    errorMessage = null
                                },
                                label = { Text("Last Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Role Selector: Invigilator vs. Exam Committee
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Examination Role",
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
                                    FacultyRole.INVIGILATOR to ("Invigilator" to "Hall Duty Only"),
                                    FacultyRole.COMMITTEE to ("Exam Committee" to "Designs Rooms")
                                ).forEach { (role, labels) ->
                                    val selected = selectedRole == role
                                    Surface(
                                        color = if (selected) IiuiEmerald else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedRole = role }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = labels.first,
                                                color = if (selected) Color.White else TextInkPrimary,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = labels.second,
                                                color = if (selected) Color.White.copy(alpha = 0.8f) else TextInkSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            errorMessage = null
                        },
                        label = { Text("Faculty Email (name@iiu.edu.pk)") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        label = { Text("Password") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            TextButton(onClick = { passwordVisible = !passwordVisible }) {
                                Text(
                                    text = if (passwordVisible) "Hide" else "Show",
                                    color = IiuiEmerald,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isSignUpMode) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                errorMessage = null
                            },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = StatusAlertText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (isSignUpMode) {
                                when {
                                    firstName.isBlank() -> errorMessage = "Enter your First Name."
                                    lastName.isBlank() -> errorMessage = "Enter your Last Name."
                                    password.length < 6 -> errorMessage = "Password must be at least 6 characters."
                                    password != confirmPassword -> errorMessage = "Passwords do not match."
                                    else -> {
                                        val result = authManager.registerAccount(
                                            firstName = firstName,
                                            lastName = lastName,
                                            email = email,
                                            password = password,
                                            role = selectedRole
                                        )
                                        result.onSuccess { otp ->
                                            Toast.makeText(context, "OTP sent to ${email.trim()}", Toast.LENGTH_SHORT).show()
                                            onNavigateToOtp(email.trim().lowercase(), otp)
                                        }.onFailure { err ->
                                            errorMessage = err.message
                                        }
                                    }
                                }
                            } else {
                                when {
                                    email.isBlank() -> errorMessage = "Enter your faculty email."
                                    password.isBlank() -> errorMessage = "Enter your password."
                                    else -> {
                                        when (val res = authManager.signIn(email, password)) {
                                            is SignInResult.Success -> onAuthenticated(res.account)
                                            is SignInResult.NeedsOtpVerification -> {
                                                Toast.makeText(context, "Please verify your email OTP first.", Toast.LENGTH_SHORT).show()
                                                onNavigateToOtp(res.email, res.generatedOtp)
                                            }
                                            is SignInResult.Error -> errorMessage = res.message
                                        }
                                    }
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
                            text = if (isSignUpMode) "SEND VERIFICATION OTP" else "SIGN IN",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Domain & Role Policy Notice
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
                    Text(
                        text = "PHASE 1 — FACULTY OF COMPUTING POLICY",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextInkSecondary
                    )
                    Text(
                        text = "Restricted to verified IIUI faculty (@iiu.edu.pk) across Bioinformatics, Computer Science, Computer Science & IT, and Software Engineering. Only Exam Committee members can create or modify room seating layouts; Invigilators select assigned rooms for hall duty.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextInkSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun OtpVerificationScreen(
    email: String,
    initialDevOtp: String,
    authManager: FacultyAuthManager,
    onVerified: (FacultyAccount) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var otpInput by remember { mutableStateOf("") }
    var activeDevOtp by remember { mutableStateOf(initialDevOtp) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                        Text("← Back", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = "Verify Faculty Email",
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                        text = "ONE-TIME EMAIL VERIFICATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = IiuiEmerald
                    )
                    Text(
                        text = "Enter the 6-digit verification code sent to:\n$email",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextInkPrimary
                    )

                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = {
                            if (it.length <= 6) {
                                otpInput = it.filter { ch -> ch.isDigit() }
                                errorMessage = null
                            }
                        },
                        label = { Text("6-Digit OTP Code") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 6.sp,
                            textAlign = TextAlign.Center
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = StatusAlertText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            if (otpInput.length != 6) {
                                errorMessage = "Enter the 6-digit OTP code."
                            } else if (authManager.verifyOtp(email, otpInput)) {
                                val account = authManager.getLoggedInAccount()
                                if (account != null) {
                                    Toast.makeText(context, "Account verified successfully!", Toast.LENGTH_SHORT).show()
                                    onVerified(account)
                                }
                            } else {
                                errorMessage = "Invalid or expired OTP code."
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IiuiEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = "VERIFY & CONTINUE",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    TextButton(
                        onClick = {
                            activeDevOtp = authManager.resendOtp(email)
                            otpInput = ""
                            errorMessage = null
                            Toast.makeText(context, "New OTP generated.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Resend OTP Code", color = IiuiEmerald)
                    }
                }
            }

            if (activeDevOtp.isNotBlank()) {
                Surface(
                    color = StatusPendingBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StatusPendingText.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "VERIFICATION CODE PREVIEW (OFFLINE TEST MODE)",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusPendingText
                        )
                        Text(
                            text = "Generated OTP: $activeDevOtp",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = TextInkPrimary
                        )
                    }
                }
            }
        }
    }
}