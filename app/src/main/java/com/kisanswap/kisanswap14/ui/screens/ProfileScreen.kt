package com.kisanswap.kisanswap14.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.kisanswap.kisanswap14.R
import com.kisanswap.kisanswap14.ui.viewmodel.HomeViewModel
import java.io.File
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: HomeViewModel, onLogout: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val prefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }
    val balance by viewModel.balance.collectAsState()
    val joinedGroups by viewModel.joinedGroups.collectAsState()
    val profileImageUri by viewModel.profileImageUri.collectAsState()

    var isEditing by remember { mutableStateOf(false) }
    var showWorkHistory by remember { mutableStateOf(false) }

    if (showWorkHistory) {
        WorkHistoryScreen(onBack = { showWorkHistory = false })
        return
    }
    
    // Load persisted data or defaults
    var name by remember { mutableStateOf(prefs.getString("name", "ಬಸವರಾಜಪ್ಪ (Basavarajappa)") ?: "") }
    var village by remember { mutableStateOf(prefs.getString("village", "ಶಿಗ್ಗಾಂವಿ (Shiggaon)") ?: "") }
    var district by remember { mutableStateOf(prefs.getString("district", "ಹಾವೇರಿ (Haveri)") ?: "") }
    var phoneNumber by remember { mutableStateOf(prefs.getString("phone", "+91 98765 43210") ?: "") }
    var cropType by remember { mutableStateOf(prefs.getString("crops", "ಭತ್ತ, ಹತ್ತಿ (Paddy, Cotton)") ?: "") }
    var experience by remember { mutableStateOf(prefs.getString("exp", "15 Years") ?: "") }
    var landSize by remember { mutableStateOf(prefs.getString("land", "5 Acres") ?: "") }
    
    var tempUri by remember { mutableStateOf<Uri?>(null) }
    var showPhotoOptions by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && tempUri != null) {
            viewModel.updateProfileImage(tempUri.toString())
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            viewModel.updateProfileImage(it.toString())
        }
    }

    var isVerified by remember { mutableStateOf(prefs.getBoolean("is_verified", false)) }
    var showAadhaarDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ನನ್ನ ಪ್ರೊಫೈಲ್ (Profile)", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { 
                        if (isEditing) {
                            // Save to SharedPreferences
                            prefs.edit().apply {
                                putString("name", name)
                                putString("village", village)
                                putString("district", district)
                                putString("phone", phoneNumber)
                                putString("crops", cropType)
                                putString("exp", experience)
                                putString("land", landSize)
                                putString("profile_image", profileImageUri)
                                apply()
                            }
                        }
                        isEditing = !isEditing 
                    }) {
                        Icon(if (isEditing) Icons.Default.Save else Icons.Default.Edit, contentDescription = null, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2E7D32),
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Profile Image & Verification Badge
            Box(contentAlignment = Alignment.BottomEnd) {
                AsyncImage(
                    model = profileImageUri ?: "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&h=300&fit=crop",
                    contentDescription = "Profile",
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color.LightGray),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
                if (isVerified) {
                    Icon(
                        Icons.Default.Verified,
                        contentDescription = "Verified",
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(32.dp).background(Color.White, CircleShape).padding(2.dp)
                    )
                }
                if (isEditing) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2E7D32))
                            .clickable { showPhotoOptions = true }
                            .padding(8.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (isEditing) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("ಹೆಸರು (Name)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = village, onValueChange = { village = it }, label = { Text("ಗ್ರಾಮ (Village)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("ಜಿಲ್ಲೆ (District)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = phoneNumber, onValueChange = { phoneNumber = it }, label = { Text("ಫೋನ್ ಸಂಖ್ಯೆ") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = cropType, onValueChange = { cropType = it }, label = { Text(stringResource(R.string.profile_crops_label)) }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = landSize, onValueChange = { landSize = it }, label = { Text("Land Size (Acres)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = experience, onValueChange = { experience = it }, label = { Text("Experience (Years)") }, modifier = Modifier.fillMaxWidth())
            } else {
                Text(text = name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                    Text(text = " $village | $district District", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Stats
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ProfileStat("ಶ್ರೇಣಿ (Rank)", "Gold")
                        VerticalDivider(modifier = Modifier.height(40.dp), color = Color(0xFF2E7D32).copy(alpha = 0.2f))
                        ProfileStat("ಗುಂಪುಗಳು (Groups)", "${joinedGroups.size}")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Farmer Information Sections
                InfoSectionHeader("ಕೃಷಿ ಮಾಹಿತಿ (Farming Details)")
                InfoCard(stringResource(R.string.profile_phone_label), phoneNumber, Icons.Default.Phone)
                InfoCard(stringResource(R.string.profile_crops_label), cropType, Icons.Default.Grass)
                InfoCard("ಭೂಮಿ ಗಾತ್ರ (Land Size)", landSize, Icons.Default.Landscape)
                InfoCard("ಕೃಷಿ ಅನುಭವ (Experience)", experience, Icons.Default.Timeline)
                
                Spacer(modifier = Modifier.height(24.dp))

                // Info & Settings
                InfoSectionHeader("ಸೆಟ್ಟಿಂಗ್‌ಗಳು")
                ProfileMenuItem(Icons.Default.VerifiedUser, "ಆಧಾರ್ ಪರಿಶೀಲನೆ ಸ್ಥಿತಿ (Aadhaar Status)", if(isVerified) Color(0xFF2E7D32) else Color.Red) {
                    if (!isVerified) showAadhaarDialog = true
                }
                ProfileMenuItem(Icons.Default.Help, stringResource(R.string.profile_help)) {
                    uriHandler.openUri("https://kisanswap.com/help")
                }
                ProfileMenuItem(Icons.AutoMirrored.Filled.Logout, stringResource(R.string.profile_logout), Color.Red) {
                    onLogout()
                }
            }
        }

        // Photo Source Selection Dialog
        if (showPhotoOptions) {
            AlertDialog(
                onDismissRequest = { showPhotoOptions = false },
                title = { Text("ಪ್ರೊಫೈಲ್ ಚಿತ್ರವನ್ನು ಆಯ್ಕೆಮಾಡಿ (Profile Photo)") },
                text = {
                    Column {
                        ListItem(
                            headlineContent = { Text("ಕ್ಯಾಮೆರಾ (Camera)") },
                            leadingContent = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                            modifier = Modifier.clickable {
                                val file = File(context.getExternalFilesDir(null), "profile_${Date().time}.jpg")
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                                tempUri = uri
                                cameraLauncher.launch(uri)
                                showPhotoOptions = false
                            }
                        )
                        ListItem(
                            headlineContent = { Text("ಗ್ಯಾಲರಿ (Gallery)") },
                            leadingContent = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
                            modifier = Modifier.clickable {
                                galleryLauncher.launch("image/*")
                                showPhotoOptions = false
                            }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPhotoOptions = false }) { Text("ರದ್ದು (Cancel)") }
                }
            )
        }

        // Aadhaar Verification Mock Flow
        if (showAadhaarDialog) {
            var step by remember { mutableIntStateOf(1) } // 1: Info, 2: Camera Mock, 3: Success

            AlertDialog(
                onDismissRequest = { showAadhaarDialog = false },
                title = { 
                    Text(
                        when(step) {
                            1 -> "ಆಧಾರ್ ಪರಿಶೀಲನೆ (Aadhaar Verification)"
                            2 -> "ಫೋಟೋ ತೆಗೆಯಿರಿ (Take Photo)"
                            else -> "ಪರಿಶೀಲನೆ ಯಶಸ್ವಿಯಾಗಿದೆ! (Success)"
                        }
                    )
                },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        when(step) {
                            1 -> {
                                Text("ನಿಮ್ಮ ಆಧಾರ್ ಕಾರ್ಡ್ ಪರಿಶೀಲಿಸಿ. ಇದು ಸುರಕ್ಷಿತ ಮತ್ತು ಕಡ್ಡಾಯವಾಗಿದೆ.")
                                Spacer(modifier = Modifier.height(16.dp))
                                Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color(0xFF1B5E20))
                            }
                            2 -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .background(Color.Black, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                                        Text("ನಿಮ್ಮ ಆಧಾರ್ ಕಾರ್ಡ್ ಅನ್ನು ಚೌಕಟ್ಟಿನಲ್ಲಿ ಇರಿಸಿ", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            3 -> {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(80.dp))
                                Text("ನಿಮ್ಮ ಆಧಾರ್ ಯಶಸ್ವಿಯಾಗಿ ಪರಿಶೀಲಿಸಲ್ಪಟ್ಟಿದೆ!", fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20))
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (step < 3) {
                                step++
                            } else {
                                isVerified = true
                                prefs.edit().putBoolean("is_verified", true).apply()
                                showAadhaarDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
                    ) {
                        Text(
                            when(step) {
                                1 -> "ಪ್ರಾರಂಭಿಸಿ (Start)"
                                2 -> "ಫೋಟೋ ತೆಗೆಯಿರಿ (Capture)"
                                else -> "ಮುಗಿಸಿ (Finish)"
                            }
                        )
                    }
                },
                dismissButton = {
                    if (step < 3) {
                        TextButton(onClick = { showAadhaarDialog = false }) { Text("ರದ್ದು") }
                    }
                }
            )
        }
    }
}

@Composable
fun InfoSectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF1B5E20)
    )
}

@Composable
fun InfoCard(label: String, value: String, icon: ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ProfileStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D32))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF1B5E20))
    }
}

@Composable
fun ProfileMenuItem(icon: ImageVector, label: String, color: Color = Color.Unspecified, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        shape = RoundedCornerShape(8.dp),
        color = Color.White
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = if(color != Color.Unspecified) color else Color(0xFF2E7D32), modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = if(color == Color.Red) Color.Red else Color.Black)
            Spacer(modifier = Modifier.weight(1f))
            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(20.dp))
        }
    }
}
