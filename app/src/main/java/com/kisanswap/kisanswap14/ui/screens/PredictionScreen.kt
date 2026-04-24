package com.kisanswap.kisanswap14.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kisanswap.kisanswap14.R
import com.kisanswap.kisanswap14.ui.components.KarnatakaMap
import com.kisanswap.kisanswap14.ui.viewmodel.HomeViewModel
import com.kisanswap.kisanswap14.ui.viewmodel.SoilAnalysisResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PredictionScreen(viewModel: HomeViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val prediction by viewModel.predictionResult.collectAsState()
    val isLoading by viewModel.isPredictionLoading.collectAsState()
    val soilTestResult by viewModel.soilTestResult.collectAsState()
    val isSoilTestLoading by viewModel.isSoilTestLoading.collectAsState()
    val soilTestError by viewModel.soilTestError.collectAsState()
    val isSoilFallbackUsed by viewModel.isSoilFallbackUsed.collectAsState()
    val weather by viewModel.weatherState.collectAsState()
    val location = "Tumkur, Karnataka"

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                loadBitmapFromUri(context, uri)
            }
            if (bitmap == null) {
                Toast.makeText(context, context.getString(R.string.soil_test_image_error), Toast.LENGTH_SHORT).show()
            } else {
                viewModel.analyzeSoilTestImage(bitmap)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (weather == null) {
            viewModel.fetchWeather("Tumkur")
        }
        // Auto-trigger prediction if not already loaded
        if (prediction == null && !isLoading) {
            viewModel.fetchDiseasePrediction(location)
        }
    }

    LaunchedEffect(soilTestResult) {
        if (soilTestResult != null && !isLoading) {
            viewModel.fetchDiseasePrediction(location)
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            TopAppBar(
                title = { Text("ಬೆಳೆ ಮುನ್ಸೂಚನೆ (Crop Prediction)", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B5E20),
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFF5F5F5)),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                Button(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF33691E))
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.soil_test_result_button),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }

            if (isSoilTestLoading) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color(0xFF2E7D32))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(stringResource(R.string.soil_test_analyzing), color = Color(0xFF37474F))
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            if (soilTestResult != null) {
                item {
                    SoilAnalysisCard(
                        result = soilTestResult!!,
                        showFallbackNote = isSoilFallbackUsed,
                        onDownloadClick = {
                            val savedReport = saveSoilAnalysisPdf(context, soilTestResult!!, isSoilFallbackUsed)
                            if (savedReport != null) {
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = context.getString(R.string.soil_pdf_saved, savedReport.fileName),
                                        actionLabel = context.getString(R.string.soil_open_pdf)
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        val opened = openPdf(context, savedReport.fileUri)
                                        if (!opened) {
                                            Toast.makeText(context, context.getString(R.string.soil_open_pdf_failed), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            } else {
                                Toast.makeText(context, context.getString(R.string.soil_pdf_failed), Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            if (soilTestError != null && soilTestResult == null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                    ) {
                        Text(
                            text = soilTestError!!,
                            modifier = Modifier.padding(16.dp),
                            color = Color(0xFFB71C1C)
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            item {
                PredictionHeroSection(location)
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WeatherStatCard("Temperature", "${weather?.main?.temp ?: "28"}°C", Icons.Default.Thermostat, Modifier.weight(1f))
                    WeatherStatCard("Humidity", "${weather?.main?.humidity ?: "65"}%", Icons.Default.WaterDrop, Modifier.weight(1f))
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }

            item {
                SatelliteImageryCard()
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }

            item {
                Button(
                    onClick = { viewModel.fetchDiseasePrediction(location) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Icon(Icons.Default.Analytics, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ಮುನ್ಸೂಚನೆ ವಿಶ್ಲೇಷಿಸಿ (Analyze Prediction)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }

            when {
                isLoading && prediction == null -> {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = Color(0xFF1B5E20))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("ದತ್ತಾಂಶ ವಿಶ್ಲೇಷಿಸಲಾಗುತ್ತಿದೆ... (Analyzing data...)", color = Color.Gray)
                        }
                    }
                }
                prediction != null -> {
                    item {
                        PredictionResultCard(prediction!!)
                    }
                }
                else -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.QueryStats, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "ಹವಾಮಾನ ಮತ್ತು ಭೂಮಿಯ ದತ್ತಾಂಶವನ್ನು ಆಧರಿಸಿ ಬೆಳೆ ಮುನ್ಸೂಚನೆ ಪಡೆಯಲು ಮೇಲಿನ ಬಟನ್ ಒತ್ತಿರಿ.",
                                    textAlign = TextAlign.Center,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoilAnalysisCard(
    result: SoilAnalysisResult,
    showFallbackNote: Boolean,
    onDownloadClick: () -> Unit
) {
    val isFair = result.healthScore >= 60
    val statusColor = if (isFair) Color(0xFF2E7D32) else Color(0xFFC62828)
    val statusText = if (isFair) stringResource(R.string.soil_test_status_fair) else stringResource(R.string.soil_test_status_bad)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.soil_test_title),
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B5E20),
                fontSize = 18.sp
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.soil_test_health_score, result.healthScore),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF263238)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = stringResource(R.string.soil_test_report_label),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF37474F)
            )
            Text(text = result.reportKn, color = Color(0xFF455A64))

            SoilSection(
                title = stringResource(R.string.soil_section_purpose),
                content = result.purposeKn
            )

            SoilSection(
                title = stringResource(R.string.soil_section_executive_summary),
                content = result.executiveSummaryKn
            )

            SoilSection(
                title = stringResource(R.string.soil_section_results_objective),
                content = result.resultsObjectiveKn
            )

            Text(
                text = stringResource(R.string.soil_section_metrics),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF37474F)
            )
            result.metrics.forEach { metric ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${metric.name}: ${metric.value}",
                        color = Color(0xFF455A64),
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${metric.status} | ${metric.idealRange}",
                        color = if (metric.status.contains("LOW") || metric.status.contains("HIGH")) Color(0xFFC62828) else Color(0xFF2E7D32),
                        fontSize = 12.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SoilSection(
                title = stringResource(R.string.soil_section_analysis_subjective),
                content = result.analysisSubjectiveKn
            )

            SoilSection(
                title = stringResource(R.string.soil_section_recommendations),
                content = result.recommendationsKn
            )

            Text(
                text = stringResource(R.string.soil_test_suggestion_label),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF37474F)
            )
            Text(text = result.suggestionKn, color = Color(0xFF455A64))

            Text(
                text = stringResource(R.string.soil_test_next_crop_label),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF37474F)
            )
            Text(text = result.nextCropKn, color = Color(0xFF455A64))

            if (showFallbackNote) {
                Text(
                    text = stringResource(R.string.soil_test_fallback_note),
                    color = Color(0xFF6D4C41),
                    fontSize = 12.sp
                )
            }

            Button(
                onClick = onDownloadClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.soil_download_report),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SoilSection(title: String, content: String) {
    Text(
        text = title,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF37474F)
    )
    Text(text = content, color = Color(0xFF455A64))
}

private data class SavedSoilReport(val fileName: String, val fileUri: Uri)

private fun saveSoilAnalysisPdf(
    context: Context,
    result: SoilAnalysisResult,
    isFallback: Boolean
): SavedSoilReport? {
    return try {
        val fileName = "KisanSwap_Soil_Report_${System.currentTimeMillis()}.pdf"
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
        page.canvas.drawText("KisanSwap Soil Analysis Report", 40f, y.toFloat(), titlePaint)
        y += 30

        val lines = listOf(
            "Field Health Score: ${result.healthScore}/100",
            "Status: ${result.status}",
            if (isFallback) "Source: Fallback estimate" else "Source: AI analysis",
            "",
            "Purpose:",
            result.purposeKn,
            "",
            "Executive Summary (BLUF):",
            result.executiveSummaryKn,
            "",
            "Results - Objective:",
            result.resultsObjectiveKn,
            "",
            "Objective Metrics:",
            *result.metrics.flatMap { listOf("${it.name}: ${it.value} | Ideal: ${it.idealRange} | Status: ${it.status}") }.toTypedArray(),
            "",
            "Analysis - Subjective:",
            result.analysisSubjectiveKn,
            "",
            "Recommendations:",
            result.recommendationsKn,
            "",
            "Analysis Report:",
            result.reportKn,
            "",
            "Suggestions:",
            result.suggestionKn,
            "",
            "Next Crop Suggestion:",
            result.nextCropKn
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
            SavedSoilReport(fileName, uri)
        } else {
            val fallbackDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return null
            if (!fallbackDir.exists()) fallbackDir.mkdirs()
            val file = File(fallbackDir, fileName)
            FileOutputStream(file).use { output ->
                document.writeTo(output)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            SavedSoilReport(file.name, uri)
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

private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val width = info.size.width
                val height = info.size.height
                val maxDimension = maxOf(width, height)
                if (maxDimension > 1400) {
                    val scale = 1400f / maxDimension.toFloat()
                    decoder.setTargetSize(
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1)
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, bounds)
                val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1400, 1400)
                context.contentResolver.openInputStream(uri)?.use { decodeStream ->
                    BitmapFactory.decodeStream(
                        decodeStream,
                        null,
                        BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                    )
                }
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun calculateInSampleSize(
    width: Int,
    height: Int,
    reqWidth: Int,
    reqHeight: Int
): Int {
    var inSampleSize = 1
    if (width <= 0 || height <= 0) return inSampleSize
    if (height > reqHeight || width > reqWidth) {
        var halfHeight = height / 2
        var halfWidth = width / 2
        while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
            inSampleSize *= 2
        }
    }
    return inSampleSize.coerceAtLeast(1)
}

@Composable
fun WeatherStatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = Color(0xFF2E7D32))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, fontWeight = FontWeight.Black, fontSize = 20.sp)
            Text(label, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

@Composable
fun SatelliteImageryCard() {
    var triggerZoom by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { triggerZoom = true }

    val zoomScale by animateFloatAsState(
        targetValue = if (triggerZoom) 1.22f else 1f,
        animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
        label = "tumkurSatelliteZoom"
    )

    val markerPulseTransition = rememberInfiniteTransition(label = "tumkurMarkerPulse")
    val markerPulse by markerPulseTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tumkurMarkerPulseValue"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.tumkur_satellite),
                contentDescription = "Satellite Imagery",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(zoomScale)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.52f)
                            )
                        )
                    )
            )
            TumkurLocationTag(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 6.dp, y = 6.dp),
                pulseScale = markerPulse
            )
            Column(modifier = Modifier.padding(16.dp).align(Alignment.BottomStart)) {
                Text("ಉಪಗ್ರಹ ಚಿತ್ರಣ (Satellite Imagery)", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Tumkur, Karnataka • Auto Zoom", color = Color.White.copy(0.85f), fontSize = 12.sp)
            }
            Surface(
                modifier = Modifier.padding(16.dp).align(Alignment.TopEnd),
                color = Color.Red,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("LIVE", color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TumkurLocationTag(modifier: Modifier = Modifier, pulseScale: Float) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = Color(0xCC102027),
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color(0xFFFF6E6E),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Tumkur",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .scale(pulseScale)
                    .background(Color(0x66FF6E6E), CircleShape)
            )
            Icon(
                Icons.Default.Place,
                contentDescription = null,
                tint = Color(0xFFFF5252),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun PredictionHeroSection(location: String) {
    Card(
        modifier = Modifier.fillMaxWidth().height(180.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2E7D32), Color(0xFF1B5E20))
                        )
                    )
            )
            KarnatakaMap(
                modifier = Modifier
                    .size(140.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 20.dp)
                    .alpha(0.2f),
                color = Color.White
            )
            Column(
                modifier = Modifier.padding(24.dp).align(Alignment.CenterStart)
            ) {
                Text(
                    "ಪ್ರಸ್ತುತ ಸ್ಥಳ (Current Location)",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    location,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "AI ನಿಂದ ವಿಶ್ಲೇಷಿಸಲಾಗಿದೆ",
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PredictionResultCard(result: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Red.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "ಮುನ್ನೆಚ್ಚರಿಕೆ ಅಲರ್ಟ್ (Alert)",
                    fontWeight = FontWeight.Bold,
                    color = Color.Red,
                    fontSize = 18.sp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = result,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = Color.DarkGray
            )
        }
    }
}
