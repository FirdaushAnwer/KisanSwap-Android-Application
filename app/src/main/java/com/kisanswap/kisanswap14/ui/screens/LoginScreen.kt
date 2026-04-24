package com.kisanswap.kisanswap14.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kisanswap.kisanswap14.updateLocale
import coil.compose.SubcomposeAsyncImage
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Terminal

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit, onLanguageChange: () -> Unit) {
    var mobileNumber by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    
    // Registration Fields
    var name by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var aadhaar by remember { mutableStateOf("") }

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val currentLanguage = configuration.locales[0].language
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(40.dp))
        
        Text(
            text = "KisanSwap",
            style = MaterialTheme.typography.displaySmall,
            color = Color(0xFF2E7D32),
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (currentLanguage == "kn") "ರೈತರ ನಂಬಿಕೆಯ ವೇದಿಕೆ" else "Farmers' Trusted Platform",
            style = MaterialTheme.typography.titleMedium,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Language Selection
        Text(text = "ಭಾಷೆಯನ್ನು ಆರಿಸಿ / Choose Language", style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FilterChip(
                selected = currentLanguage == "kn",
                onClick = {
                    if (currentLanguage != "kn") {
                        context.updateLocale("kn")
                        onLanguageChange()
                    }
                },
                label = { Text("ಕನ್ನಡ") }
            )
            FilterChip(
                selected = currentLanguage == "en",
                onClick = {
                    if (currentLanguage != "en") {
                        context.updateLocale("en")
                        onLanguageChange()
                    }
                },
                label = { Text("English") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(targetState = isRegistering, label = "login_registration_toggle") { registering ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (registering) {
                    Text(
                        text = "ಹೊಸ ರೈತರ ನೋಂದಣಿ (New Farmer Registration)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B5E20)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ಪೂರ್ಣ ಹೆಸರು (Full Name)") }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ಜಿಲ್ಲೆ (District)") }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = village,
                        onValueChange = { village = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ಗ್ರಾಮ (Village)") }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = aadhaar,
                        onValueChange = { if (it.length <= 12) aadhaar = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ಆಧಾರ್ ಸಂಖ್ಯೆ (Aadhaar Number)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else {
                    Text(
                        text = "ಪ್ರವೇಶಿಸಿ (Login)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B5E20)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { if (it.length <= 10) mobileNumber = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ಮೊಬೈಲ್ ಸಂಖ್ಯೆ (Mobile Number)") },
                    placeholder = { Text("9876543210") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { 
                        if (registering) {
                            if (name.isNotEmpty() && mobileNumber.length == 10 && aadhaar.length == 12) {
                                // Save simple profile data to SharedPreferences (Mocking Registration)
                                val prefs = context.getSharedPreferences("user_profile", 0)
                                prefs.edit()
                                    .putString("name", name)
                                    .putString("district", district)
                                    .putString("village", village)
                                    .putString("aadhaar", aadhaar)
                                    .putBoolean("is_verified", true)
                                    .apply()
                                onLoginSuccess()
                            }
                        } else {
                            if (mobileNumber.length == 10) onLoginSuccess() 
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        if (registering) "ನೋಂದಾಯಿಸಿ (Register & Verify)" else "ಪ್ರವೇಶಿಸಿ (Login)",
                        fontSize = 18.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(onClick = { isRegistering = !isRegistering }) {
                    Text(
                        if (registering) "ಈಗಾಗಲೇ ಖಾತೆ ಇದೆಯೇ? ಲಾಗಿನ್ ಮಾಡಿ (Have an account? Login)" 
                        else "ಹೊಸ ಖಾತೆ ತೆರೆಯಿರಿ (Create New Account)",
                        color = Color(0xFF2E7D32)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(32.dp))
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Terminal,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = Color(0xFF2E7D32)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Developed by QuantaKrypts with 💕",
                style = MaterialTheme.typography.labelMedium,
                color = Color.Gray
            )
        }
    }
}
