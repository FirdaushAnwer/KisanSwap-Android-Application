package com.kisanswap.kisanswap14.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kisanswap.kisanswap14.R
import coil.compose.AsyncImage
import com.kisanswap.kisanswap14.ui.components.MarketShimmer
import com.kisanswap.kisanswap14.data.model.MarketItem
import com.kisanswap.kisanswap14.ui.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendScreen(viewModel: HomeViewModel) {
    val selectedTab by viewModel.selectedTabIndex.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val tabs = listOf(
        stringResource(R.string.spend_machines),
        stringResource(R.string.spend_cattle),
        stringResource(R.string.spend_fertilizer),
        stringResource(R.string.spend_experts),
        stringResource(R.string.spend_farmers)
    )
    val context = LocalContext.current
    val balance by viewModel.balance.collectAsState()

    val currentItems by viewModel.marketItems.collectAsState()

    // Trigger seeding based on tab
    LaunchedEffect(selectedTab) {
        viewModel.seedIfEmpty(selectedTab)
    }

    var selectedItemForDetail by remember { mutableStateOf<MarketItem?>(null) }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(Color(0xFF1B5E20))) {
                TopAppBar(
                    title = { 
                        Column {
                            Text(stringResource(R.string.nav_spend), fontWeight = FontWeight.Black)
                            Text("${stringResource(R.string.home_credits_label)}: $balance Cr", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF1B5E20),
                        titleContentColor = Color.White
                    )
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF1B5E20),
                    contentColor = Color.White,
                    edgePadding = 16.dp,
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
                            onClick = { viewModel.setTabIndex(index) },
                            text = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
                
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(R.string.common_search), color = Color.White.copy(alpha = 0.7f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.White) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                        focusedContainerColor = Color.White.copy(alpha = 0.1f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = currentItems,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "MarketItemsTransition"
        ) { items ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFFF5F5F5)),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (items.isEmpty()) {
                    item {
                        MarketShimmer()
                    }
                } else {
                    items(items, key = { it.id }) { item ->
                        SpendItemCard(item) { selectedItemForDetail = item }
                    }
                }
            }
        }

        // Detail Dialog
        selectedItemForDetail?.let { item ->
            AlertDialog(
                onDismissRequest = { selectedItemForDetail = null },
                title = { Text(item.title, fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(140.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE8F5E9)
                        ) {
                            if (item.imageUrl != null) {
                                AsyncImage(
                                    model = item.imageUrl,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = when(item.category) {
                                        "MACHINES" -> Icons.Default.Agriculture
                                        "CATTLE" -> Icons.Default.Pets
                                        "FERTILIZER" -> Icons.Default.Science
                                        "EXPERTS" -> Icons.Default.Psychology
                                        else -> Icons.Default.Person
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.padding(30.dp),
                                    tint = Color(0xFF2E7D32)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("ಸ್ಥಳ (Location):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text(item.location, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF2E7D32))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("ಅನುಭವ/ಮಾಹಿತಿ (Info):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text(item.experience, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("ರೇಟಿಂಗ್ (Rating):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(item.rating, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("ವಿವರ (Details):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text(item.details, style = MaterialTheme.typography.bodyMedium)
                        
                        if (item.category == "MACHINES") {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(stringResource(R.string.spend_contact_details), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF1B5E20), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(item.details, fontWeight = FontWeight.Medium)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        val priceText = when(item.category) {
                            "CATTLE" -> "₹${item.cost}"
                            "FARMERS" -> "${item.cost} Cr/${stringResource(R.string.spend_per_hour)}"
                            else -> "${item.cost} Cr"
                        }
                        Text("${stringResource(R.string.spend_buy_hire)}: $priceText", fontWeight = FontWeight.Black, color = Color(0xFFC62828), fontSize = 20.sp)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (item.category == "MACHINES") {
                                // Extract digits from the contact details provided in the listing
                                val phoneNumber = item.details.filter { it.isDigit() }.let {
                                    if (it.length == 10) "+91$it" else it
                                }.ifEmpty { "+919876543210" } // Fallback if no digits found
                                
                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                    data = Uri.parse("tel:$phoneNumber")
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not open dialer", Toast.LENGTH_SHORT).show()
                                }
                            } else if (item.category == "FARMERS") {
                                // Logic for hire request: Use the item title as sender so it appears on Home Screen
                                viewModel.addSpendTransaction(
                                    amount = item.cost,
                                    description = "ವಿನಂತಿ ಕಳುಹಿಸಲಾಗಿದೆ: ${item.title} (Hire Request Sent)",
                                    onSuccess = {
                                        viewModel.createHireRequest(item.title, "ಕೃಷಿ ಕೆಲಸ (Agri Work)", item.cost)
                                        Toast.makeText(context, context.getString(R.string.spend_request_sent), Toast.LENGTH_SHORT).show()
                                        selectedItemForDetail = null
                                    },
                                    onFailure = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                            } else {
                                viewModel.addSpendTransaction(
                                    amount = item.cost,
                                    description = item.title,
                                    onSuccess = {
                                        viewModel.recordPurchase(item.title, item.category, item.cost)
                                        Toast.makeText(context, context.getString(R.string.spend_booking_success), Toast.LENGTH_SHORT).show()
                                        selectedItemForDetail = null
                                    },
                                    onFailure = { err ->
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
                    ) { 
                        Text(
                            when(item.category) {
                                "MACHINES" -> stringResource(R.string.spend_call_now)
                                else -> stringResource(R.string.spend_buy_hire)
                            }
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedItemForDetail = null }) { Text(stringResource(R.string.common_cancel)) }
                }
            )
        }
    }
}

@Composable
fun SpendItemCard(item: MarketItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF1F8E9)
            ) {
                if (item.imageUrl != null) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = when(item.category) {
                            "MACHINES" -> Icons.Default.Agriculture
                            "CATTLE" -> Icons.Default.Pets
                            "FERTILIZER" -> Icons.Default.Science
                            "EXPERTS" -> Icons.Default.Psychology
                            else -> Icons.Default.Person
                        },
                        contentDescription = null,
                        modifier = Modifier.padding(14.dp),
                        tint = Color(0xFF2E7D32)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color(0xFFFFB300))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(item.rating, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("•", color = Color.LightGray)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(item.location, style = MaterialTheme.typography.labelSmall, color = Color(0xFF2E7D32))
                }
                Text(item.description, style = MaterialTheme.typography.bodySmall, color = Color.Gray, maxLines = 1)
                if (item.category == "FARMERS") {
                    Text("ಪೋಸ್ಟ್ ಮಾಡಿದವರು: ನೀವು (By: You)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1B5E20), fontWeight = FontWeight.Medium)
                }
                Spacer(modifier = Modifier.height(4.dp))
                val priceText = when(item.category) {
                    "CATTLE" -> "₹${item.cost}"
                    "FARMERS" -> "${item.cost} Cr/${stringResource(R.string.spend_per_hour)}"
                    else -> "${item.cost} Cr"
                }
                Text(priceText, fontWeight = FontWeight.Black, color = Color(0xFFC62828))
            }
            IconButton(onClick = onClick) {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.LightGray)
            }
        }
    }
}
