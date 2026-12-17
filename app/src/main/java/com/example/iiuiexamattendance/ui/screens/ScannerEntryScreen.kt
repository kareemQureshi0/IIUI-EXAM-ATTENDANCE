package com.example.iiuiexamattendance.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig
import com.example.iiuiexamattendance.data.SeatingEngine
import com.example.iiuiexamattendance.ui.theme.*
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.Executors
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

private val IIUI_REG_REGEX = Regex(
    """\b\d{3,6}-[A-Za-z]+/[A-Za-z]+/[FS]\d{2}\b""",
    RegexOption.IGNORE_CASE
)

@Composable
fun ScannerEntryScreen(
    sessionConfig: ExamSessionConfig,
    existingRegNos: Set<String>,
    initialManualMode: Boolean = false,
    onSaveRecord: (AttendanceRecord) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var isCameraMode by remember { mutableStateOf(!initialManualMode) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            isCameraMode = false
            Toast.makeText(context, "Camera permission denied. Switched to manual entry.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isCameraMode) {
        if (isCameraMode && !hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
        if (!isCameraMode) {
            torchEnabled = false
        }
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
            boundCamera?.cameraControl?.enableTorch(torchEnabled)
        }
    }

    var regNo by remember { mutableStateOf("") }
    var scannedSisUrl by remember { mutableStateOf<String?>(null) }
    var isFetchingSis by remember { mutableStateOf(false) }
    var sisFetchFailedOffline by remember { mutableStateOf(false) }

    var seatLocation by remember { mutableStateOf("") }
    var mainSheetSerial by remember { mutableStateOf("") }
    var extraSheetSerial by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    val isFinalExam = sessionConfig.examType.equals("Final", ignoreCase = true)

    // Committee Seating Engine Lookup
    val hasAllocationPlan = sessionConfig.allocationPlan != null
    val assignedSeat = remember(regNo, sessionConfig.allocationPlan) {
        SeatingEngine.findSeatForStudent(sessionConfig.allocationPlan, regNo)
    }

    // Auto-fill seat location when student matches committee seating plan
    LaunchedEffect(assignedSeat) {
        if (assignedSeat != null) {
            seatLocation = assignedSeat.seatCode
        }
    }

    // Wrong-Room Evaluation (Uses Committee Plan if available, otherwise falls back to numeric range)
    val isWrongRoom = remember(regNo, sessionConfig, assignedSeat) {
        if (regNo.isBlank()) return@remember false
        if (hasAllocationPlan) {
            assignedSeat == null
        } else {
            val numericRoll = regNo.trim().takeWhile { it.isDigit() }.toIntOrNull()
            val start = sessionConfig.rollRangeStart
            val end = sessionConfig.rollRangeEnd
            if (numericRoll != null && start != null && end != null) {
                numericRoll < start || numericRoll > end
            } else {
                false
            }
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
                        text = if (isCameraMode) "Scan Roll Slip" else "Manual Entry",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                        onClick = { isCameraMode = !isCameraMode },
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(
                            text = if (isCameraMode) "Manual" else "Camera",
                            color = IiuiGold,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                    if (formError != null) {
                        Text(
                            text = formError!!,
                            color = StatusAlertText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Button(
                        onClick = {
                            val cleanReg = regNo.trim().uppercase()
                            when {
                                cleanReg.isBlank() -> formError = "Scan or enter Student Registration No."
                                existingRegNos.contains(cleanReg) -> formError = "$cleanReg is already marked present."
                                seatLocation.isBlank() -> formError = "Enter Seat / Row location (e.g., C1-R4)."
                                isFinalExam && mainSheetSerial.isBlank() -> formError = "Enter Main Answer Sheet Serial."
                                else -> {
                                    onSaveRecord(
                                        AttendanceRecord(
                                            regNo = cleanReg,
                                            verificationUrl = scannedSisUrl,
                                            seatLocation = seatLocation.trim().uppercase(),
                                            mainSheetSerial = if (isFinalExam) mainSheetSerial.trim() else null,
                                            extraSheetSerial = if (isFinalExam) extraSheetSerial.trim().ifBlank { null } else null,
                                            isWrongRoom = isWrongRoom,
                                            isSynced = false
                                        )
                                    )
                                    Toast.makeText(context, "Recorded $cleanReg (${seatLocation.trim().uppercase()})", Toast.LENGTH_SHORT).show()
                                    regNo = ""
                                    scannedSisUrl = null
                                    sisFetchFailedOffline = false
                                    seatLocation = ""
                                    mainSheetSerial = ""
                                    extraSheetSerial = ""
                                    formError = null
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
                            text = "SAVE & NEXT STUDENT",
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Viewfinder with Corner Brackets + Torch Control
            if (isCameraMode && hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    CameraQrPreview(
                        lifecycleOwner = lifecycleOwner,
                        onCameraReady = { boundCamera = it },
                        onQrDetected = { rawQr ->
                            val trimmed = rawQr.trim()
                            if (trimmed.isEmpty() || isFetchingSis) return@CameraQrPreview

                            val directMatch = IIUI_REG_REGEX.find(trimmed)?.value?.uppercase()
                            if (directMatch != null) {
                                regNo = directMatch
                                scannedSisUrl = if (trimmed.startsWith("http", ignoreCase = true)) trimmed else null
                                sisFetchFailedOffline = false
                                formError = null
                                return@CameraQrPreview
                            }

                            if (trimmed.contains("sis.iiu.edu.pk", ignoreCase = true) && trimmed != scannedSisUrl) {
                                scannedSisUrl = trimmed
                                sisFetchFailedOffline = false
                                formError = null
                                isFetchingSis = true

                                coroutineScope.launch {
                                    val fetchedReg = fetchRegNoFromSisWebpage(trimmed)
                                    isFetchingSis = false
                                    if (fetchedReg != null) {
                                        regNo = fetchedReg
                                        sisFetchFailedOffline = false
                                    } else {
                                        sisFetchFailedOffline = true
                                    }
                                }
                            }
                        }
                    )

                    // Precision Corner Brackets Overlay
                    Canvas(modifier = Modifier.size(150.dp)) {
                        val b = 26.dp.toPx()
                        val sw = 3.dp.toPx()
                        val c = IiuiGold
                        drawLine(c, Offset(0f, b), Offset(0f, 0f), sw, StrokeCap.Square)
                        drawLine(c, Offset(0f, 0f), Offset(b, 0f), sw, StrokeCap.Square)
                        drawLine(c, Offset(size.width - b, 0f), Offset(size.width, 0f), sw, StrokeCap.Square)
                        drawLine(c, Offset(size.width, 0f), Offset(size.width, b), sw, StrokeCap.Square)
                        drawLine(c, Offset(0f, size.height - b), Offset(0f, size.height), sw, StrokeCap.Square)
                        drawLine(c, Offset(0f, size.height), Offset(b, size.height), sw, StrokeCap.Square)
                        drawLine(c, Offset(size.width - b, size.height), Offset(size.width, size.height), sw, StrokeCap.Square)
                        drawLine(c, Offset(size.width, size.height - b), Offset(size.width, size.height), sw, StrokeCap.Square)
                    }

                    // Torch Button
                    Surface(
                        color = if (torchEnabled) IiuiGold else Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(6.dp),
                        onClick = { torchEnabled = !torchEnabled },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (torchEnabled) "TORCH ON" else "TORCH",
                            color = if (torchEnabled) Color.Black else Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 2. Scanned Student Card OR Manual Entry Input
            if (isCameraMode && !sisFetchFailedOffline) {
                Surface(
                    color = SurfaceCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (regNo.isNotBlank()) IiuiEmerald else BorderHairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "REGISTRATION NUMBER",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextInkSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when {
                                    isFetchingSis -> "Verifying via IIUI SIS..."
                                    regNo.isNotBlank() -> regNo
                                    else -> "Align Roll Slip QR in frame"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = if (regNo.isNotBlank()) FontFamily.Monospace else FontFamily.Default,
                                fontWeight = FontWeight.Bold,
                                color = if (regNo.isNotBlank()) IiuiEmeraldDark else TextInkSecondary
                            )
                        }
                        if (isFetchingSis) {
                            CircularProgressIndicator(
                                color = IiuiEmerald,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                        } else if (regNo.isNotBlank()) {
                            TextButton(onClick = {
                                regNo = ""
                                scannedSisUrl = null
                                seatLocation = ""
                            }) {
                                Text("Clear", color = StatusAlertText)
                            }
                        }
                    }
                }
            } else {
                if (sisFetchFailedOffline) {
                    Surface(
                        color = StatusPendingBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, StatusPendingText.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "SIS QR captured offline — enter printed Roll No. below.",
                            color = StatusPendingText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = regNo,
                    onValueChange = {
                        regNo = it.uppercase()
                        formError = null
                    },
                    label = { Text("Student Reg No. (e.g., 4971-FOC/BSCS/F23)") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Committee Auto-Seat & Room Verification Strip
            if (regNo.isNotBlank()) {
                Surface(
                    color = if (isWrongRoom) StatusAlertBg else StatusVerifiedBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isWrongRoom) StatusAlertText.copy(alpha = 0.4f) else StatusVerifiedText.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                isWrongRoom && hasAllocationPlan ->
                                    "NOT ALLOCATED: Student is not on ${sessionConfig.roomNumber} seating list"
                                isWrongRoom ->
                                    "WRONG ROOM: Outside range (${sessionConfig.rollRangeStart}–${sessionConfig.rollRangeEnd})"
                                assignedSeat != null ->
                                    "ASSIGNED SEAT: ${assignedSeat.seatCode} (Col ${assignedSeat.columnNumber}, Row ${assignedSeat.rowNumber}) • ${assignedSeat.courseCode}"
                                else ->
                                    "VERIFIED: Assigned to Room ${sessionConfig.roomNumber}"
                            },
                            color = if (isWrongRoom) StatusAlertText else StatusVerifiedText,
                            style = MaterialTheme.typography.labelMedium
                        )

                        if (assignedSeat?.isCrossBatchRepeater == true) {
                            Text(
                                text = "Note: Cross-Batch / Repeater student registered in ${assignedSeat.courseCode}",
                                color = StatusPendingText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 4. Seat & Answer Sheet Inputs Card
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = seatLocation,
                        onValueChange = {
                            seatLocation = it.uppercase()
                            formError = null
                        },
                        label = {
                            Text(
                                if (assignedSeat != null) "Auto-Assigned Seat (Column-Row)"
                                else "Seat / Row Location (e.g., C1-R4)"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isFinalExam) {
                        OutlinedTextField(
                            value = mainSheetSerial,
                            onValueChange = {
                                mainSheetSerial = it.filter { ch -> ch.isDigit() }
                                formError = null
                            },
                            label = { Text("Main Answer Sheet Serial *") },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = extraSheetSerial,
                            onValueChange = { extraSheetSerial = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Extra Sheet Serial (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private suspend fun fetchRegNoFromSisWebpage(sisUrl: String): String? = withContext(Dispatchers.IO) {
    try {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, trustAllCerts, SecureRandom())
        }

        val normalizedUrl = if (sisUrl.startsWith("http://", ignoreCase = true)) {
            "https://" + sisUrl.substring(7)
        } else {
            sisUrl
        }

        val connection = (URL(normalizedUrl).openConnection() as HttpURLConnection).apply {
            if (this is HttpsURLConnection) {
                sslSocketFactory = sslContext.socketFactory
            }
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android) IIUIExamAttendance/1.0")
        }

        if (connection.responseCode in 200..299) {
            val html = connection.inputStream.bufferedReader().use { it.readText() }
            val plainText = html.replace(Regex("<[^>]*>"), " ")
            IIUI_REG_REGEX.find(plainText)?.value?.uppercase()
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun CameraQrPreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onCameraReady: (Camera) -> Unit,
    onQrDetected: (String) -> Unit
) {
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val scannerOptions = BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                    .build()
                val barcodeScanner = BarcodeScanning.getClient(scannerOptions)

                val imageAnalysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(1280, 720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    @androidx.camera.core.ExperimentalGetImage
                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        barcodeScanner.process(image)
                            .addOnSuccessListener { barcodes ->
                                barcodes.firstOrNull()?.rawValue?.let { value ->
                                    onQrDetected(value)
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        imageProxy.close()
                    }
                }

                try {
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    onCameraReady(camera)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}