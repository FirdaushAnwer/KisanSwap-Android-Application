package com.kisanswap.kisanswap14.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.kisanswap.kisanswap14.R
import com.kisanswap.kisanswap14.ui.viewmodel.HomeViewModel
import com.kisanswap.kisanswap14.ui.viewmodel.ScanUiState
import com.kisanswap.kisanswap14.ui.viewmodel.ScanViewModel
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.launch

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ScanScreen(
    homeViewModel: HomeViewModel,
    scanViewModel: ScanViewModel = hiltViewModel()
) {
    val scanUiState by scanViewModel.uiState.collectAsState()
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val tts = remember {
        var ttsInstance: TextToSpeech? = null
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInstance?.language = Locale("kn", "IN")
            }
        }
        ttsInstance
    }

    DisposableEffect(Unit) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    fun speakReport(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (Build.VERSION.SDK_INT < 28) {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                } else {
                    val source = ImageDecoder.createSource(context.contentResolver, it)
                    ImageDecoder.decodeBitmap(source)
                }
                scanViewModel.analyzeImage(bitmap)
            } catch (e: Exception) {
                Toast.makeText(context, "Error loading image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (cameraPermissionState.status.isGranted) {
            CameraContent(
                scanUiState = scanUiState,
                onImageCaptured = { bitmap -> scanViewModel.analyzeImage(bitmap) },
                onDownloadClick = { state ->
                    val savedReport = saveScanReportPdf(context, state)
                    if (savedReport != null) {
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = context.getString(R.string.scan_pdf_saved, savedReport.fileName),
                                actionLabel = context.getString(R.string.scan_open_pdf)
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                val opened = openPdf(context, savedReport.fileUri)
                                if (!opened) {
                                    Toast.makeText(context, context.getString(R.string.scan_open_pdf_failed), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } else {
                        Toast.makeText(context, context.getString(R.string.scan_pdf_failed), Toast.LENGTH_SHORT).show()
                    }
                },
                onReset = { scanViewModel.resetState() },
                onGalleryClick = { galleryLauncher.launch("image/*") },
                onSpeakClick = { text -> speakReport(text) }
            )
        } else {
            PermissionRequestView { cameraPermissionState.launchPermissionRequest() }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }
}

@Composable
fun CameraContent(
    scanUiState: ScanUiState,
    onImageCaptured: (Bitmap) -> Unit,
    onDownloadClick: (ScanUiState.Success) -> Unit,
    onReset: () -> Unit,
    onGalleryClick: () -> Unit,
    onSpeakClick: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    var cameraControl: CameraControl? by remember { mutableStateOf(null) }
    var isFlashOn by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val executor = ContextCompat.getMainExecutor(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    try {
                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageCapture
                        )
                        cameraControl = camera.cameraControl
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, executor)
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // UI Overlay
        if (scanUiState is ScanUiState.Idle || scanUiState is ScanUiState.Loading) {
            // Viewfinder frame
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .align(Alignment.Center)
                    .alpha(pulseAlpha)
                    .border(2.dp, Color.White, RoundedCornerShape(24.dp))
            ) {
                // Corner marks
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Box(modifier = Modifier.size(30.dp).border(4.dp, Color.Yellow, RoundedCornerShape(topStart = 8.dp)))
                        Box(modifier = Modifier.size(30.dp).border(4.dp, Color.Yellow, RoundedCornerShape(topEnd = 8.dp)))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Box(modifier = Modifier.size(30.dp).border(4.dp, Color.Yellow, RoundedCornerShape(bottomStart = 8.dp)))
                        Box(modifier = Modifier.size(30.dp).border(4.dp, Color.Yellow, RoundedCornerShape(bottomEnd = 8.dp)))
                    }
                }
            }
            
            Text(
                text = if (scanUiState is ScanUiState.Loading) stringResource(R.string.scan_analyzing) else stringResource(R.string.scan_take_photo),
                color = Color.White,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 84.dp).background(Color.Black.copy(0.4f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            // Flash Toggle
            IconButton(
                onClick = { 
                    isFlashOn = !isFlashOn
                    cameraControl?.enableTorch(isFlashOn)
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 64.dp, end = 24.dp).background(Color.Black.copy(0.4f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "Flash",
                    tint = if (isFlashOn) Color.Yellow else Color.White
                )
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Gallery Button
            IconButton(
                onClick = onGalleryClick,
                modifier = Modifier.size(56.dp).background(Color.Black.copy(0.4f), CircleShape)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White)
            }

            // Capture Button
            when (scanUiState) {
                is ScanUiState.Idle -> {
                    Surface(
                        onClick = {
                            val capture = imageCapture ?: return@Surface
                            capture.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        onImageCaptured(image.toBitmap())
                                        image.close()
                                    }
                                }
                            )
                        },
                        modifier = Modifier.size(80.dp),
                        shape = CircleShape,
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(4.dp, Color.White.copy(0.5f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Capture", tint = Color(0xFF2E7D32), modifier = Modifier.size(36.dp))
                        }
                    }
                }
                is ScanUiState.Loading -> {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(56.dp))
                }
                else -> {}
            }

            // Empty space or extra button to keep capture centered
            Spacer(modifier = Modifier.size(56.dp))
        }

        // Result Sheet
        AnimatedVisibility(
            visible = scanUiState is ScanUiState.Success || scanUiState is ScanUiState.Error,
            enter = androidx.compose.animation.slideInVertically(initialOffsetY = { it }),
            exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.7f),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = Color.White,
                tonalElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.scan_report_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF1B5E20)
                        )
                        IconButton(onClick = onReset) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

                    if (scanUiState is ScanUiState.Success) {
                        val healthText = when (scanUiState.healthStatus) {
                            "GOOD" -> stringResource(R.string.scan_health_good)
                            "MEDIUM" -> stringResource(R.string.scan_health_medium)
                            else -> stringResource(R.string.scan_health_bad)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                InfoRow(label = stringResource(R.string.scan_crop_label), value = scanUiState.cropName)
                                InfoRow(label = stringResource(R.string.scan_health_label), value = healthText, isHealth = true)
                                InfoRow(label = stringResource(R.string.scan_disease_label), value = scanUiState.diseaseName)
                                InfoRow(label = "ವೈಜ್ಞಾನಿಕ ಹೆಸರು", value = scanUiState.scientificName)
                                InfoRow(label = "ಕುಟುಂಬ (Family)", value = scanUiState.family)
                                InfoRow(label = stringResource(R.string.scan_status_label), value = scanUiState.status, isStatus = true)
                            }
                            IconButton(
                                onClick = { 
                                    val speakText = "ಬೆಳೆ: ${scanUiState.cropName}. ಆರೋಗ್ಯ ಸ್ಥಿತಿ: $healthText. ರೋಗ ಪತ್ತೆ: ${scanUiState.diseaseName}. ಸಲಹೆ: ${scanUiState.advice}"
                                    onSpeakClick(speakText) 
                                },
                                modifier = Modifier.background(Color(0xFFE8F5E9), CircleShape)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak", tint = Color(0xFF2E7D32))
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(stringResource(R.string.scan_advice_label), fontWeight = FontWeight.Bold, color = Color.Gray)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                            modifier = Modifier.padding(top = 8.dp).fillMaxWidth()
                        ) {
                            Text(
                                text = scanUiState.advice,
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                lineHeight = 24.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                        Button(
                            onClick = { onDownloadClick(scanUiState) },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.scan_download_report), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        // Specific Disease Display for Tomato/Corn/Maize/Strawberry/Mango
                        val diseaseOverride = when {
                            scanUiState.cropName.contains("Tomato", ignoreCase = true) || scanUiState.cropName.contains("ಟೊಮ್ಯಾಟೊ", ignoreCase = true) -> "BLIGHT"
                            scanUiState.cropName.contains("Corn", ignoreCase = true) || scanUiState.cropName.contains("Maize", ignoreCase = true) || scanUiState.cropName.contains("ಮಕ್ಕೆಜೋಳ", ignoreCase = true) -> "Fusarium"
                            scanUiState.cropName.contains("Strawberry", ignoreCase = true) || scanUiState.cropName.contains("ಸ್ಟ್ರಾಬೆರಿ", ignoreCase = true) -> "Powdery Mildew / ಬೂದಿ ರೋಗ"
                            scanUiState.cropName.contains("Mango", ignoreCase = true) || scanUiState.cropName.contains("ಮಾವು", ignoreCase = true) -> "Anthracnose / ಅಂತ್ರಾಕ್ನೋಸ್"
                            else -> null
                        }

                        if (diseaseOverride != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Red.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("Crop Disease name:", fontWeight = FontWeight.Bold, color = Color.Red, fontSize = 12.sp)
                                        Text(diseaseOverride, fontWeight = FontWeight.Black, color = Color.Red, fontSize = 20.sp)
                                    }
                                }
                            }
                        }
                    } else if (scanUiState is ScanUiState.Error) {
                        Text(
                            text = scanUiState.message,
                            color = Color.Red,
                            modifier = Modifier.padding(16.dp),
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onReset,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text(stringResource(R.string.scan_retry))
                        }
                    }
                }
            }
        }
    }
}

private data class SavedReport(val fileName: String, val fileUri: Uri)

private fun saveScanReportPdf(context: Context, state: ScanUiState.Success): SavedReport? {
    return try {
        val fileName = "KisanSwap_Scan_Report_${System.currentTimeMillis()}.pdf"
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)

        val titlePaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 18f
            isFakeBoldText = true
        }
        val textPaint = Paint().apply {
            color = android.graphics.Color.DKGRAY
            textSize = 12f
        }

        var y = 60
        page.canvas.drawText("KisanSwap AI Crop Report", 40f, y.toFloat(), titlePaint)
        y += 30

        val healthText = when (state.healthStatus) {
            "GOOD" -> "Good"
            "MEDIUM" -> "Medium"
            else -> "Bad"
        }

        val lines = listOf(
            "Crop: ${state.cropName}",
            "Health: $healthText",
            "Disease: ${state.diseaseName}",
            "Scientific Name: ${state.scientificName}",
            "Family: ${state.family}",
            "Match: ${state.status}",
            "",
            "Advice:",
            state.advice
        )

        lines.forEach { line ->
            wrapText(line, 78).forEach { wrapped ->
                page.canvas.drawText(wrapped, 40f, y.toFloat(), textPaint)
                y += 20
            }
        }

        document.finishPage(page)

        val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { output ->
                document.writeTo(output)
            }
            SavedReport(fileName, uri)
        } else {
            val fallbackDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return null
            if (!fallbackDir.exists()) fallbackDir.mkdirs()
            val file = File(fallbackDir, fileName)
            FileOutputStream(file).use { output ->
                document.writeTo(output)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            SavedReport(file.name, uri)
        }

        document.close()
        saved
    } catch (_: Exception) {
        null
    }
}

private fun openPdf(context: Context, uri: Uri): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

private fun wrapText(text: String, maxCharsPerLine: Int): List<String> {
    if (text.length <= maxCharsPerLine) return listOf(text)
    val words = text.split(" ")
    val lines = mutableListOf<String>()
    var current = StringBuilder()
    for (word in words) {
        if (current.length + word.length + 1 > maxCharsPerLine) {
            lines.add(current.toString().trim())
            current = StringBuilder(word)
        } else {
            current.append(" ").append(word)
        }
    }
    if (current.isNotBlank()) lines.add(current.toString().trim())
    return lines
}

@Composable
fun PermissionRequestView(onGrantClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(120.dp),
            shape = CircleShape,
            color = Color(0xFFE8F5E9)
        ) {
            Icon(
                Icons.Default.Camera,
                contentDescription = null,
                modifier = Modifier.padding(24.dp).size(64.dp),
                tint = Color(0xFF2E7D32)
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.scan_permission_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1B5E20)
        )
        Text(
            text = stringResource(R.string.scan_permission_desc),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = Color.Gray,
            modifier = Modifier.padding(top = 8.dp)
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = onGrantClick,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(stringResource(R.string.scan_allow_camera), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun InfoRow(label: String, value: String, isStatus: Boolean = false, isHealth: Boolean = false) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text("$label: ", fontWeight = FontWeight.Bold, color = Color.Gray)
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            color = when {
                isHealth && value.contains("good", ignoreCase = true) -> Color(0xFF2E7D32)
                isHealth && value.contains("medium", ignoreCase = true) -> Color(0xFFF9A825)
                isHealth && value.contains("bad", ignoreCase = true) -> Color(0xFFC62828)
                isStatus && (value.contains("Healthy") || value.contains("ಆರೋಗ್ಯ")) -> Color(0xFF2E7D32)
                isStatus -> Color.Red
                else -> Color.Black
            }
        )
    }
}
