package com.kisanswap.kisanswap14.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.kisanswap.kisanswap14.R
import com.kisanswap.kisanswap14.ui.components.KarnatakaMap
import com.kisanswap.kisanswap14.ui.components.MandiShimmer
import com.kisanswap.kisanswap14.ui.components.WeatherShimmer
import com.kisanswap.kisanswap14.ui.viewmodel.HomeViewModel

private data class QuickActionItem(val title: String, val imageUrl: String, val route: String?)

private data class SchemeItem(val title: String, val subtitle: String, val link: String, val imageUrl: String)

private val quickActionItems = listOf(
    QuickActionItem("ಗೊಬ್ಬರ ಕ್ಯಾಲ್ಕುಲೇಟರ್", "https://images.squarespace-cdn.com/content/v1/61c08aef960d317d3e090802/22763eab-f859-4801-bb8b-3fc5e46f2d65/farm_expense_tracking_2.jpg", "calculator"),
    QuickActionItem("ಬೆಳೆ ಮುನ್ಸೂಚನೆ", "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTDcJNbVgef1_GU_7ozvgwfRiaCy1pTiLD13w&s", "prediction")
)

private val schemeItems = listOf(
    SchemeItem("ಫ್ರೂಟ್ಸ್ (FRUITS)", "ರೈತರ ನೊಂದಣಿ ಮಾಹಿತಿ", "https://fruits.karnataka.gov.in/", "https://currentaffairs.adda247.com/wp-content/uploads/multisite/sites/5/2022/06/14073649/dragon-fruit-tree.jpeg"),
    SchemeItem("ಸಂರಕ್ಷಣೆ (Insurance)", "ಬೆಳೆ ವಿಮೆ ಅರ್ಜಿ ಸಲ್ಲಿಸಿ", "https://samrakshane.karnataka.gov.in/", "https://d3jde0c4xcko0v.cloudfront.net/production/22-11-25/news/60g4r8mi9t4m47fasal.webp"),
    SchemeItem("ಪರಿಹಾರ (Parihara)", "ಹಾನಿಗೆ ಪರಿಹಾರದ ಮಾಹಿತಿ", "https://parihara.karnataka.gov.in/", "https://apoliticaldigitalconsulting.com/wp-content/uploads/2025/06/Bele-Parihara-Karnataka-1024x512.webp")
)

@Composable
fun HomeScreen(viewModel: HomeViewModel, navController: NavController) {
    val balance by viewModel.balance.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchWeather()
        viewModel.fetchMandiPrices()
        viewModel.fetchAiSuggestions()
        // No simulation triggers here - only real requests from the Spend screen will appear
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAF8))
            .padding(bottom = 16.dp)
    ) {
        item { HomeHeader(viewModel) }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { WeatherSection(viewModel) }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            SectionHeader(stringResource(R.string.home_quick_services))
            QuickActionsGrid(navController, viewModel)
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { AISuggestionSection(viewModel) }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { AIScanPreview { navController.navigate("scan") } }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { SchemesSection() }
    }
}

@Composable
fun HomeHeader(viewModel: HomeViewModel) {
    val context = LocalContext.current
    var showSosDialog by remember { mutableStateOf(false) }
    var showMandiDialog by remember { mutableStateOf(false) }
    
    val mandiPrices by viewModel.mandiPrices.collectAsState()
    val isMandiLoading by viewModel.isMandiLoading.collectAsState()
    val mandiError by viewModel.error.collectAsState()
    val lastUpdated by viewModel.lastUpdated.collectAsState()
    val profileImageUri by viewModel.profileImageUri.collectAsState()

    val prefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }
    
    // Initial load of profile image
    LaunchedEffect(Unit) {
        val savedUri = prefs.getString("profile_image", null)
        viewModel.updateProfileImage(savedUri)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = profileImageUri ?: "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=100&h=100&fit=crop",
                contentDescription = "Profile",
                modifier = Modifier
                    .size(45.dp)
                    .clip(CircleShape)
                    .background(Color.LightGray),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("ನಮಸ್ಕಾರ, ರೈತ ಮಿತ್ರರೇ!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20))
                Text("ತುಮಕೂರು, ಕರ್ನಾಟಕ", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
        }
        Row {
            IconButton(
                onClick = { 
                    showMandiDialog = true
                    viewModel.fetchMandiPrices()
                },
                modifier = Modifier.size(40.dp).background(Color(0xFFE8F5E9), CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = "Mandi Prices", tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { showSosDialog = true },
                modifier = Modifier.size(40.dp).background(Color(0xFFFFEBEE), CircleShape)
            ) {
                Icon(Icons.Default.Emergency, contentDescription = "SOS", tint = Color.Red, modifier = Modifier.size(22.dp))
            }
        }
    }

    if (showMandiDialog) {
        AlertDialog(
            onDismissRequest = { showMandiDialog = false },
            title = { 
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = Color(0xFF2E7D32))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ಮಾರುಕಟ್ಟೆ ಧಾರಣೆ (Mandi Prices)", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Box(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    if (isMandiLoading) {
                        MandiShimmer()
                    } else if (mandiError != null && mandiError!!.contains("Mandi")) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.Center)) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color.Red, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(mandiError!!, color = Color.Red, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                        }
                    } else if (mandiPrices.isEmpty()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.Center)) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("ಮಾಹಿತಿ ಲಭ್ಯವಿಲ್ಲ (No data available)\nಸರ್ವರ್‌ನಲ್ಲಿ ಇತ್ತೀಚಿನ ಮಾಹಿತಿ ಇಲ್ಲದಿರಬಹುದು.", textAlign = TextAlign.Center)
                        }
                    } else {
                        Column {
                            if (lastUpdated != null) {
                                Text(
                                    "ಕೊನೆಯದಾಗಿ ನವೀಕರಿಸಲಾಗಿದೆ: $lastUpdated",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            LazyColumn {
                                items(mandiPrices) { record ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9))
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(record.commodity, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20), modifier = Modifier.weight(1f))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = when(record.trend) {
                                                            "UP" -> Icons.AutoMirrored.Filled.TrendingUp
                                                            "DOWN" -> Icons.AutoMirrored.Filled.TrendingDown
                                                            else -> Icons.Default.Remove
                                                        },
                                                        contentDescription = null,
                                                        tint = when(record.trend) {
                                                            "UP" -> Color(0xFF2E7D32)
                                                            "DOWN" -> Color.Red
                                                            else -> Color.Gray
                                                        },
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(record.modalPrice, fontWeight = FontWeight.Black, color = Color(0xFF2E7D32))
                                                }
                                            }
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("${record.market}, ${record.district}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                                Text("₹ / Quintal", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMandiDialog = false }) { Text("ಮುಚ್ಚಿ (Close)") }
            }
        )
    }

    if (showSosDialog) {
        AlertDialog(
            onDismissRequest = { showSosDialog = false },
            icon = { Icon(Icons.Default.MedicalServices, contentDescription = null, tint = Color.Red, modifier = Modifier.size(40.dp)) },
            title = { Text("ತುರ್ತು ವೈದ್ಯಕೀಯ ಸೇವೆ (Medical SOS)", fontWeight = FontWeight.Bold) },
            text = { Text("ನೀವು ವೈದ್ಯಕೀಯ ತುರ್ತು ಪರಿಸ್ಥಿತಿಯಲ್ಲಿದ್ದೀರಾ? ಹತ್ತಿರದ ಆಸ್ಪತ್ರೆ ಅಥವಾ ಅಂಬ್ಯುಲೆನ್ಸ್ (108) ಗೆ ಕರೆ ಮಾಡಬೇಕೆ?\n\n(Are you in a medical emergency? Call 108 or nearby hospital?)") },
            confirmButton = {
                Button(
                    onClick = { 
                        showSosDialog = false
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:108")
                        }
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) { Text("ಕರೆ ಮಾಡಿ (Call 108)", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showSosDialog = false }) { Text("ರದ್ದುಮಾಡಿ (Cancel)") }
            }
        )
    }
}

@Composable
fun CreditHeroSection(balance: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(170.dp),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF1B5E20), Color(0xFF388E3C), Color(0xFF4CAF50)),
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(1000f, 1000f)
                    )
                )
        ) {
            Box(modifier = Modifier.size(150.dp).offset(x = 220.dp, y = (-50).dp).alpha(0.1f).background(Color.White, CircleShape))
            Box(modifier = Modifier.size(100.dp).offset(x = 180.dp, y = 100.dp).alpha(0.05f).background(Color.White, CircleShape))

            KarnatakaMap(
                modifier = Modifier
                    .size(150.dp)
                    .align(Alignment.CenterEnd)
                    .alpha(0.15f)
                    .offset(x = 20.dp),
                color = Color.White
            )

            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ಒಟ್ಟು ಕ್ರೆಡಿಟ್ ಬ್ಯಾಲೆನ್ಸ್", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("$balance Cr", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "ಸುರಕ್ಷಿತ ಕಿಸಾನ್ ವ್ಯಾಲೆಟ್ • ಡಿಜಿಟಲ್ ಅರ್ಥವ್ಯವಸ್ಥೆ", 
                        color = Color.White, 
                        fontSize = 11.sp, 
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherSection(viewModel: HomeViewModel) {
    val weather by viewModel.weatherState.collectAsState()

    val isWeatherLoading by viewModel.isWeatherLoading.collectAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        if (isWeatherLoading && weather == null) {
            WeatherShimmer()
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Color(0xFFE3F2FD), Color.White)))
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (weather != null) "${stringResource(R.string.home_weather)} (${weather?.name})" else "${stringResource(R.string.home_weather)}: Tumkur",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1976D2),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (weather != null) "${weather?.main?.temp?.toInt()}°C" else "28°C",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF455A64)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = weather?.weather?.firstOrNull()?.description ?: "Sunny",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (weather != null) "${stringResource(R.string.home_humidity)}: ${weather?.main?.humidity}%" else "${stringResource(R.string.home_humidity)}: 65%",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
                Icon(
                    imageVector = Icons.Default.WbCloudy,
                    contentDescription = null,
                    tint = Color(0xFF1976D2),
                    modifier = Modifier.size(56.dp)
                )
            }
        }
    }
}

@Composable
fun AISuggestionSection(viewModel: HomeViewModel) {
    val suggestion by viewModel.aiSuggestion.collectAsState()
    val isLoading by viewModel.isAiLoading.collectAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFFBC02D),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "AI ಬೆಳೆ ಸಲಹೆ (AI Farming Tip)",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color(0xFF1B5E20)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(40.dp),
                        color = Color(0xFF1B5E20),
                        strokeWidth = 3.dp
                    )
                } else {
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 24.sp,
                            textAlign = TextAlign.Center
                        ),
                        color = Color.DarkGray,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { viewModel.fetchAiSuggestions() },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(0.7f)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("ಹೊಸ ಸಲಹೆ (Get New Tip)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun QuickActionsGrid(navController: NavController, viewModel: HomeViewModel) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickActionCard(quickActionItems[0].title, quickActionItems[0].imageUrl, Modifier.weight(1f)) {
                navController.navigate(quickActionItems[0].route ?: "home")
            }
            QuickActionCard(quickActionItems[1].title, quickActionItems[1].imageUrl, Modifier.weight(1f)) {
                navController.navigate(quickActionItems[1].route ?: "home")
            }
        }
    }
}

@Composable
fun QuickActionCard(title: String, imageUrl: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.height(90.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
            )
            Text(
                text = title,
                modifier = Modifier.align(Alignment.Center),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun AIScanPreview(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(180.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = "https://images.unsplash.com/photo-1523348837708-15d4a09cfac2?w=800&h=400&fit=crop",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.3f)
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "AI ಬೆಳೆ ತಪಾಸಣೆ (Scan Crop)",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    "ರೋಗ ಪತ್ತೆ ಹಚ್ಚಿ (Identify Diseases)",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun VillageGroupsPreview(viewModel: HomeViewModel, onClick: () -> Unit) {
    val groups by viewModel.availableGroups.collectAsState()
    
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader("ಗ್ರಾಮ ಸಮುದಾಯ (Community)")
            TextButton(onClick = onClick) {
                Text("View All", color = Color(0xFF2E7D32))
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(groups.take(5)) { group ->
                Card(
                    modifier = Modifier.width(160.dp).clickable(onClick = onClick),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column {
                        AsyncImage(
                            model = group.imageUrl ?: "https://images.unsplash.com/photo-1542838132-92c53300491e?w=300&h=200&fit=crop",
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().height(80.dp),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(group.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${group.memberCount} ಸದಸ್ಯರು", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SchemesSection() {
    val uriHandler = LocalUriHandler.current
    Column {
        SectionHeader("ಸರ್ಕಾರಿ ಯೋಜನೆಗಳು (Govt Schemes)")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(schemeItems) { scheme ->
                Card(
                    modifier = Modifier.width(280.dp).height(100.dp).clickable { uriHandler.openUri(scheme.link) },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = scheme.imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent)))
                        )
                        Row(modifier = Modifier.padding(16.dp).align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
                            Surface(modifier = Modifier.size(36.dp), shape = CircleShape, color = Color.White.copy(alpha = 0.9f)) {
                                Icon(Icons.Default.Gavel, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.padding(8.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(scheme.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                                Text(scheme.subtitle, fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentActivityList(viewModel: HomeViewModel) {
    val transactions by viewModel.transactions.collectAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (transactions.isEmpty()) {
                Text("ಯಾವುದೇ ಇತ್ತೀಚಿನ ಚಟುವಟಿಕೆ ಇಲ್ಲ", color = Color.Gray, fontSize = 12.sp)
            } else {
                transactions.take(3).forEach { tx ->
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(8.dp).background(if (tx.type == "EARN") Color(0xFF2E7D32) else Color.Red, CircleShape))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(tx.description, modifier = Modifier.weight(1f), fontSize = 14.sp)
                        Text(
                            if (tx.type == "EARN") "+${tx.amount}" else "-${tx.amount}",
                            fontWeight = FontWeight.Bold,
                            color = if (tx.type == "EARN") Color(0xFF2E7D32) else Color.Red
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF37474F)
    )
}
