package com.kisanswap.kisanswap14.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.kisanswap.kisanswap14.R

data class CropNutrientRequirement(
    val name: String,
    val ureaPerAcre: Float, // kg
    val dapPerAcre: Float,  // kg
    val mopPerAcre: Float   // kg
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(navController: NavController) {
    var landSize by remember { mutableStateOf("") }
    var selectedCropIndex by remember { mutableStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }

    val crops = listOf(
        CropNutrientRequirement("Paddy (ಭತ್ತ)", 100f, 50f, 40f),
        CropNutrientRequirement("Maize (ಮೆಕ್ಕೆಜೋಳ)", 120f, 60f, 50f),
        CropNutrientRequirement("Cotton (ಹತ್ತಿ)", 80f, 40f, 30f),
        CropNutrientRequirement("Sugarcane (ಕಬ್ಬು)", 250f, 100f, 100f),
        CropNutrientRequirement("Ragi (ರಾಗಿ)", 60f, 30f, 20f)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calc_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2E7D32),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFF5F5F5))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        stringResource(R.string.calc_crop_type),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32)
                    )
                    
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = crops[selectedCropIndex].name,
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { expanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            }
                        )
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            crops.forEachIndexed { index, crop ->
                                DropdownMenuItem(
                                    text = { Text(crop.name) },
                                    onClick = {
                                        selectedCropIndex = index
                                        expanded = false
                                        result = null // Reset result on change
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        stringResource(R.string.calc_land_size),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2E7D32)
                    )
                    OutlinedTextField(
                        value = landSize,
                        onValueChange = { 
                            landSize = it
                            result = null // Reset result on change
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Ex: 2.5") }
                    )

                    Button(
                        onClick = {
                            val size = landSize.toFloatOrNull()
                            if (size != null) {
                                val crop = crops[selectedCropIndex]
                                result = CalculationResult(
                                    urea = crop.ureaPerAcre * size,
                                    dap = crop.dapPerAcre * size,
                                    mop = crop.mopPerAcre * size
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(stringResource(R.string.calc_calculate), fontWeight = FontWeight.Bold)
                    }
                }
            }

            result?.let { res ->
                ResultCard(res)
            }
        }
    }
}

data class CalculationResult(val urea: Float, val dap: Float, val mop: Float)

@Composable
fun ResultCard(result: CalculationResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(R.string.calc_result_title),
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = Color(0xFF1B5E20)
            )

            HorizontalDivider(color = Color(0xFF1B5E20).copy(alpha = 0.2f))

            ResultItem(stringResource(R.string.calc_urea), result.urea)
            ResultItem(stringResource(R.string.calc_dap), result.dap)
            ResultItem(stringResource(R.string.calc_mop), result.mop)

            Spacer(modifier = Modifier.height(8.dp))
            
            Surface(
                color = Color(0xFFFFF9C4),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFFBC02D), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.calc_instruction),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.DarkGray
                    )
                }
            }
        }
    }
}

@Composable
fun ResultItem(label: String, amount: Float) {
    val bags = amount / 50f
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, fontWeight = FontWeight.Bold)
            Text(
                "${String.format("%.1f", bags)} ${stringResource(R.string.calc_bags)}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray
            )
        }
        Text(
            "${String.format("%.1f", amount)} ${stringResource(R.string.calc_kg)}",
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            color = Color(0xFF2E7D32)
        )
    }
}
