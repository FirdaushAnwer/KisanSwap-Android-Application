package com.kisanswap.kisanswap14.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import coil.compose.AsyncImage
import androidx.compose.ui.res.stringResource
import com.kisanswap.kisanswap14.R
import com.kisanswap.kisanswap14.ui.viewmodel.HomeViewModel

data class FarmerWork(
    val title: String,
    val description: String,
    val credits: Int,
    val icon: ImageVector,
    val category: String,
    val imageUrl: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EarnScreen(viewModel: HomeViewModel) {
    val workRequests by viewModel.workRequests.collectAsState()
    val hireRequests by viewModel.hireRequests.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(stringResource(R.string.earn_available_work), stringResource(R.string.earn_my_requests))
    val context = LocalContext.current
    
    val availableWorks = listOf(
        FarmerWork(
            "ಕಳೆ ಕೀಳುವುದು (Weeding Help)", 
            "ನನ್ನ 2 ಎಕರೆ ಹತ್ತಿ ಹೊಲದಲ್ಲಿ ಕಳೆ ಕೀಳಲು 2 ದಿನಗಳ ಸಹಾಯ ಬೇಕಾಗಿದೆ.", 
            80, Icons.Default.Grass, "ಕಾರ್ಮಿಕ",
            "https://images.unsplash.com/photo-1500673922987-e212871fec22?w=500&h=300&fit=crop"
        ),
        FarmerWork(
            "ಟ್ರಾಕ್ಟರ್ ಚಾಲನೆ (Tractor Driving)", 
            "ಸಂಜೆ 4 ರಿಂದ 7 ರವರೆಗೆ ಟ್ರಾಕ್ಟರ್ ಓಡಿಸಲು ಅನುಭವವಿರುವ ಚಾಲಕರು ಬೇಕು.", 
            100, Icons.Default.Agriculture, "ಯಂತ್ರ",
            "https://images.stockcake.com/public/5/c/7/5c7e3285-f3b2-4f09-b998-55d1b8be7b79_large/farmer-driving-tractor-stockcake.jpg"
        ),
        FarmerWork(
            "ಬೆಳೆ ಸಮೀಕ್ಷೆ ಡೇಟಾ (Crop Survey)", 
            "ನಿಮ್ಮ ಗ್ರಾಮದ 10 ರೈತರ ಬೆಳೆ ಮಾಹಿತಿಯನ್ನು ಆಪ್‌ನಲ್ಲಿ ದಾಖಲಿಸಿ.", 
            50, Icons.Default.EditNote, "ಡೇಟಾ",
            "https://i0.wp.com/apeejay.news/wp-content/uploads/2024/05/020524-agricultural-data-accuracy-01.jpg?resize=740%2C494&ssl=1"
        ),
        FarmerWork(
            "ನೀರಾವರಿ ಸಹಾಯ (Irrigation)", 
            "ರಾತ್ರಿ ಪಾಳಿಯಲ್ಲಿ ಅಡಿಕೆ ತೋಟಕ್ಕೆ ನೀರು ಹರಿಸಲು ಸಹಾಯ ಬೇಕು.", 
            60, Icons.Default.WaterDrop, "ಸೇವೆ",
            "https://civileblog.com/wp-content/uploads/2015/08/Irrigation-in-India.jpg?w=640&h=427&crop=1"
        )
    )

    var showRequestDialog by remember { mutableStateOf<FarmerWork?>(null) }
    var showWorkListingDialog by remember { mutableStateOf(false) }
    var showItemListingDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(Color(0xFF2E7D32))) {
                TopAppBar(
                    title = { Text(stringResource(R.string.earn_title), fontWeight = FontWeight.Black) },
                    actions = {
                        IconButton(onClick = { 
                            selectedTab = 1
                            showItemListingDialog = true 
                        }) {
                            Icon(Icons.Default.Storefront, contentDescription = "List Item", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF2E7D32),
                        titleContentColor = Color.White
                    )
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF2E7D32),
                    contentColor = Color.White,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = Color.White
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                Column(horizontalAlignment = Alignment.End) {
                    SmallFloatingActionButton(
                        onClick = { 
                            showWorkListingDialog = true 
                        },
                        containerColor = Color(0xFF1B5E20),
                        contentColor = Color.White,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                    }
                    ExtendedFloatingActionButton(
                        onClick = { 
                            showItemListingDialog = true 
                        },
                        icon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                        text = { Text(stringResource(R.string.earn_post_item)) },
                        containerColor = Color(0xFF1B5E20),
                        contentColor = Color.White
                    )
                }
            }
        }
    ) { padding ->
        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFFF5F5F5)),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(availableWorks, key = { it.title }) { work ->
                    WorkCard(work) { showRequestDialog = work }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFFF5F5F5)),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (workRequests.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Inbox, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.LightGray)
                                Text(stringResource(R.string.earn_no_requests), color = Color.Gray)
                            }
                        }
                    }
                }
                items(workRequests, key = { it.id }) { request ->
                    MyRequestItem(
                        title = request.title, 
                        credits = request.credits, 
                        status = request.status, 
                        imageUrl = request.imageUrl,
                        onCancel = { viewModel.cancelWorkRequest(request.id) }
                    )
                }

                val myHireRequests = hireRequests.filter { it.senderName == "ನೀವು (You)" }
                if (myHireRequests.isNotEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.spend_farmers), 
                            modifier = Modifier.padding(vertical = 8.dp),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(myHireRequests, key = { "hire_${it.id}" }) { hire ->
                        MyRequestItem(
                            title = hire.workTitle,
                            credits = hire.credits,
                            status = hire.status,
                            imageUrl = null,
                            onCancel = { viewModel.cancelHireRequest(hire.id) }
                        )
                    }
                }
            }
        }

        if (showWorkListingDialog) {
            CreateListingDialog(
                onDismiss = { showWorkListingDialog = false },
                onPost = { title, desc, credits, img ->
                    viewModel.submitWorkRequest(
                        title = title,
                        description = desc,
                        credits = credits,
                        imageUrl = img,
                        onSuccess = {
                            Toast.makeText(context, context.getString(R.string.earn_success_post), Toast.LENGTH_SHORT).show()
                            showWorkListingDialog = false
                        },
                        onFailure = { err ->
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    )
                }
            )
        }

        if (showItemListingDialog) {
            CreateItemListingDialog(
                onDismiss = { showItemListingDialog = false },
                onPost = { marketItem ->
                    viewModel.updateMarketItem(marketItem)
                    Toast.makeText(context, context.getString(R.string.earn_success_item), Toast.LENGTH_SHORT).show()
                    showItemListingDialog = false
                }
            )
        }

        showRequestDialog?.let { work ->
            AlertDialog(
                onDismissRequest = { showRequestDialog = null },
                title = { Text(stringResource(R.string.earn_work_request)) },
                text = {
                    Column {
                        Text(work.title, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(work.description)
                        Spacer(modifier = Modifier.height(16.dp))
                        val isKannada = LocalConfiguration.current.locales[0].language == "kn"
                        Text(
                            if (isKannada) "ಈ ಕೆಲಸ ಪೂರ್ಣಗೊಳಿಸಿದರೆ ನಿಮಗೆ ${work.credits} ಕ್ರೆಡಿಟ್‌ಗಳು ಸಿಗುತ್ತವೆ."
                            else "You will get ${work.credits} credits for completing this work.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.addEarnTransaction(work.credits, "Completed Work: ${work.title}")
                            Toast.makeText(context, context.getString(R.string.earn_success_credits), Toast.LENGTH_LONG).show()
                            showRequestDialog = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) { Text(stringResource(R.string.earn_complete_work)) }
                },
                dismissButton = {
                    TextButton(onClick = { showRequestDialog = null }) { Text(stringResource(R.string.common_cancel)) }
                }
            )
        }
    }
}

@Composable
fun CreateItemListingDialog(onDismiss: () -> Unit, onPost: (com.kisanswap.kisanswap14.data.model.MarketItem) -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("MACHINES") }
    var location by remember { mutableStateOf("Local") }
    var details by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }

    val categories = listOf("MACHINES", "CATTLE", "FERTILIZER")
    var expanded by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) imageUrl = uri.toString() }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.earn_post_item), fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.earn_item_name)) }, modifier = Modifier.fillMaxWidth())
                
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.earn_category)) },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                    )
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = { category = cat; expanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text(stringResource(R.string.earn_price_cr)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(stringResource(R.string.earn_short_description)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(stringResource(R.string.earn_contact_info)) }, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE8F5E9), contentColor = Color(0xFF1B5E20))
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.earn_pick_photo))
                }

                if (imageUrl.isNotEmpty()) {
                    AsyncImage(model = imageUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val costInt = cost.toIntOrNull()
                    if (title.isBlank() || cost.isBlank()) {
                        Toast.makeText(context, context.getString(R.string.earn_error_empty_fields), Toast.LENGTH_SHORT).show()
                    } else if (costInt == null) {
                        Toast.makeText(context, context.getString(R.string.earn_error_invalid_price), Toast.LENGTH_SHORT).show()
                    } else {
                        onPost(com.kisanswap.kisanswap14.data.model.MarketItem(
                            title = title,
                            description = desc,
                            cost = costInt,
                            category = category,
                            details = details,
                            location = location,
                            rating = "5.0",
                            experience = "New Listing",
                            imageUrl = imageUrl.ifBlank { null }
                        ))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
            ) { Text(stringResource(R.string.earn_post_now)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}

@Composable
fun CreateListingDialog(onDismiss: () -> Unit, onPost: (String, String, Int, String?) -> Unit) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var credits by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                imageUrl = uri.toString()
            }
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.earn_post_work), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.earn_work_title_label)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(stringResource(R.string.earn_work_desc_label)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = credits, onValueChange = { credits = it }, label = { Text(stringResource(R.string.earn_credits_label_field)) }, modifier = Modifier.fillMaxWidth())
                
                Button(
                    onClick = { 
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE8F5E9), contentColor = Color(0xFF1B5E20))
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.earn_pick_photo))
                }

                if (imageUrl.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { imageUrl = "" },
                            modifier = Modifier.align(Alignment.TopEnd).background(Color.Black.copy(alpha = 0.5f), CircleShape).size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { 
                    val creditsInt = credits.toIntOrNull()
                    if (title.isBlank() || credits.isBlank()) {
                        Toast.makeText(context, context.getString(R.string.earn_error_empty_fields), Toast.LENGTH_SHORT).show()
                    } else if (creditsInt == null) {
                        Toast.makeText(context, context.getString(R.string.earn_error_invalid_price), Toast.LENGTH_SHORT).show()
                    } else {
                        onPost(title, desc, creditsInt, imageUrl.ifBlank { null })
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
            ) { Text(stringResource(R.string.earn_post_now)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

@Composable
fun WorkCard(work: FarmerWork, onRequest: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            AsyncImage(
                model = work.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = Color(0xFFE8F5E9)
                    ) {
                        Icon(
                            work.icon,
                            contentDescription = null,
                            modifier = Modifier.padding(8.dp),
                            tint = Color(0xFF2E7D32)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(work.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(work.category, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    }
                    Text(
                        "${work.credits} Cr",
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF2E7D32),
                        fontSize = 18.sp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    work.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.DarkGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRequest,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(stringResource(R.string.earn_work_request))
                }
            }
        }
    }
}

@Composable
fun MyRequestItem(title: String, credits: Int, status: String, imageUrl: String?, onCancel: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    modifier = Modifier.size(50.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text("${stringResource(R.string.common_status)}: $status", style = MaterialTheme.typography.labelSmall, color = if(status == "PENDING") Color(0xFFFFA500) else if(status == "CANCELLED") Color.Red else Color.Green)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$credits Cr", fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                if (status == "PENDING") {
                    Text(
                        stringResource(R.string.common_cancel), 
                        color = Color.Red, 
                        fontSize = 10.sp, 
                        modifier = Modifier.clickable { onCancel() }
                    )
                }
            }
        }
    }
}
