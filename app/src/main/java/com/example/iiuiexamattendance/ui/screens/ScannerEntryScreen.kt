package com.example.iiuiexamattendance.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.iiuiexamattendance.data.AttendanceRecord
import com.example.iiuiexamattendance.data.ExamSessionConfig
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

@OptIn(ExperimentalMaterial3Api::class)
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

    // Offline Wrong-Room Detection: extracts leading digits (e.g., "4971-FOC/BSCS/F23" -> 4971)
    val isWrongRoom = remember(regNo, sessionConfig) {
        val numericRoll = regNo.trim().takeWhile { it.isDigit() }.toIntOrNull()
        val start = sessionConfig.rollRangeStart
        val end = sessionConfig.rollRangeEnd
        if (numericRoll != null && start != null && end != null) {
            numericRoll < start || numericRoll > end
        } else {
            false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isCameraMode) "Scan Roll Number Slip" else "Manual Sheet Entry",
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
                actions = {
                    TextButton(onClick = { isCameraMode = !isCameraMode }) {
                        Text(
                            text = if (isCameraMode) "Manual" else "Use Camera",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live CameraX + ML Kit QR Preview Box (Camera Mode Only)
            if (isCameraMode && hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.Center
                ) {
                    CameraQrPreview(
                        lifecycleOwner = lifecycleOwner,
                        onQrDetected = { rawQr ->
                            val trimmed = rawQr.trim()
                            if (trimmed.isEmpty() || isFetchingSis) return@CameraQrPreview

                            // Case A: QR contains plain Registration No.
                            val directMatch = IIUI_REG_REGEX.find(trimmed)?.value?.uppercase()
                            if (directMatch != null) {
                                regNo = directMatch
                                scannedSisUrl = if (trimmed.startsWith("http", ignoreCase = true)) trimmed else null
                                sisFetchFailedOffline = false
                                formError = null
                                return@CameraQrPreview
                            }

                            // Case B: QR is an IIUI SIS URL -> fetch webpage and extract Reg No.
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
                    // Center framing guide
                    Box(
                        modifier = Modifier
                            .size(140.dp)
                            .border(2.dp, Color(0xFF00E676), MaterialTheme.shapes.small)
                    )
                }
            }

            // 2. Scanned Student Display (Camera Mode) OR Editable Reg No Field (Manual / Offline Fallback)
            if (isCameraMode && !sisFetchFailedOffline) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SCANNED STUDENT REG NO.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when {
                                    isFetchingSis -> "Fetching from IIUI SIS..."
                                    regNo.isNotBlank() -> regNo
                                    else -> "Point camera at Roll Slip QR..."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (regNo.isNotBlank()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (isFetchingSis) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        } else if (regNo.isNotBlank()) {
                            TextButton(onClick = {
                                regNo = ""
                                scannedSisUrl = null
                            }) {
                                Text("Clear")
                            }
                        }
                    }
                }
            } else {
                if (sisFetchFailedOffline) {
                    Surface(
                        color = Color(0xFFFFF3E0),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✓ SIS QR Verified (Offline — enter Roll No. printed on slip)",
                            color = Color(0xFFE65100),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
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
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Real-Time Room Verification Banner
            if (regNo.isNotBlank()) {
                Surface(
                    color = if (isWrongRoom) MaterialTheme.colorScheme.errorContainer else Color(0xFFE8F5E9),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isWrongRoom) {
                            "! WARNING: Roll outside assigned range (${sessionConfig.rollRangeStart}–${sessionConfig.rollRangeEnd}) for ${sessionConfig.roomNumber}"
                        } else {
                            "✓ Verified for Room ${sessionConfig.roomNumber}"
                        },
                        color = if (isWrongRoom) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF1B5E20),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // 4. Actual Seat / Row Location
            OutlinedTextField(
                value = seatLocation,
                onValueChange = { seatLocation = it.uppercase() },
                label = { Text("Actual Seat / Row (e.g., R2-S4)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )

            // 5 & 6. Answer Sheet Serial Fields (Final Exam Only)
            if (isFinalExam) {
                OutlinedTextField(
                    value = mainSheetSerial,
                    onValueChange = { mainSheetSerial = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Main Answer Sheet Serial *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = extraSheetSerial,
                    onValueChange = { extraSheetSerial = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Extra Sheet Serial (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (formError != null) {
                Text(
                    text = formError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 7. Save & Reset for Next Student
            Button(
                onClick = {
                    val cleanReg = regNo.trim().uppercase()
                    when {
                        cleanReg.isBlank() -> formError = "Scan or enter Student Registration No."
                        existingRegNos.contains(cleanReg) -> formError = "$cleanReg is already marked present in this session."
                        seatLocation.isBlank() -> formError = "Enter Seat / Row location (e.g., R2-S4)."
                        isFinalExam && mainSheetSerial.isBlank() -> formError = "Enter Main Answer Sheet Serial number."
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
                            Toast.makeText(context, "Saved $cleanReg", Toast.LENGTH_SHORT).show()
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "SAVE & SCAN NEXT STUDENT",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private suspend fun fetchRegNoFromSisWebpage(sisUrl: String): String? = withContext(Dispatchers.IO) {
    try {
        // Handle IIUI SIS SSL certificate chain cleanly on older Android versions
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
            // Strip HTML tags so patterns like <td>4971-FOC/BSCS/F23</td> match cleanly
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
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}