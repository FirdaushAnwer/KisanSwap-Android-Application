package com.kisanswap.kisanswap14.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.kisanswap.kisanswap14.R
import coil.compose.AsyncImage
import com.kisanswap.kisanswap14.data.model.GroupMessage
import com.kisanswap.kisanswap14.data.model.VillageGroup
import com.kisanswap.kisanswap14.ui.components.KarnatakaMap
import com.kisanswap.kisanswap14.ui.viewmodel.HomeViewModel
import com.kisanswap.kisanswap14.utils.ImageUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(viewModel: HomeViewModel) {
    val joinedGroups by viewModel.joinedGroups.collectAsState()
    val availableGroups by viewModel.availableGroups.collectAsState()
    val groupSearchQuery by viewModel.groupSearchQuery.collectAsState()
    
    // Pre-populate if empty
    LaunchedEffect(availableGroups) {
        if (availableGroups.isEmpty()) {
            val seedGroups = listOf(
                VillageGroup("Shiggaon", "ಶಿಗ್ಗಾಂವಿ ರೈತ ಸಂಘ", 24, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQSHG1DeaUhmf2d_NngvOJiJlhMG8IdvJRBcw&s"),
                VillageGroup("Byadgi", "ಬ್ಯಾಡಗಿ ಮೆಣಸಿನಕಾಯಿ ಗುಂಪು", 89, "https://images.themapscompany.com/tehsil-images/byadgi-haveri-karnataka.webp"),
                VillageGroup("Ranebennur", "ರಾಣೆಬೆನ್ನೂರು ಬೀಜ ಸಂಘ", 42, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ2NiOVaULrdB6WubzP6FHYP3c1XBjXxFR5Pg&s"),
                VillageGroup("Savanur", "ಸವಣೂರು ಪ್ರಗತಿಪರ ರೈತರು", 33, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR-APFhg4zDsRBhR4jIme3PXD2ZEeLYr31WVA&s"),
                VillageGroup("Haveri", "ಹಾವೇರಿ ಕೃಷಿ ಮಿತ್ರ", 156, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0aZ71iWMh--pqepjqZC8MCRIH9GP0bNaoeA&s"),
                VillageGroup("Hirekerur", "ಹಿರೇಕೆರೂರು ರೈತ ಕೂಟ", 51, "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRVqt8-TRSUDwaEjuuqdgzS1k4nqcrDmNJGkg&s"),
                VillageGroup("Kyathsandra", "ಕ್ಯಾತ್ಸಂದ್ರ", 20, "https://th-i.thgim.com/public/news/national/karnataka/ktkhcn/article53484038.ece/alternates/LANDSCAPE_1200/15BGSIDDAGANGAMUTT"),
                VillageGroup("Dobbspet", "ದಾಬಸ್ಪೇಟ", 16, "https://images.news18.com/kannada/uploads/2024/08/dobbspete-6-2024-08-d8b484e8f3116a2609f3dada244d0693.jpeg?impolicy=website&width=827&height=620"),
            )
            seedGroups.forEach { viewModel.updateVillageGroup(it) }
        }
    }

    var showJoinDialog by remember { mutableStateOf<VillageGroup?>(null) }
    var activeChatGroup by remember { mutableStateOf<VillageGroup?>(null) }

    Scaffold(
        topBar = {
            GroupsTopAppBar(
                activeChatGroup = activeChatGroup,
                onBack = {
                    activeChatGroup = null
                    viewModel.setActiveGroup(null)
                }
            )
        }
    ) { padding ->
        if (activeChatGroup == null) {
            GroupListSection(
                availableGroups = availableGroups,
                joinedGroups = joinedGroups,
                searchQuery = groupSearchQuery,
                onSearchQueryChange = { viewModel.setGroupSearchQuery(it) },
                onJoinClick = { showJoinDialog = it },
                onChatClick = {
                    activeChatGroup = it
                    viewModel.setActiveGroup(it.villageName)
                },
                modifier = Modifier.padding(padding)
            )
        } else {
            val messages by viewModel.activeGroupMessages.collectAsState()
            ChatInterface(
                messages = messages,
                onSendMessage = { text, imageUrl -> viewModel.sendGroupMessage(activeChatGroup!!.villageName, text, imageUrl) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
                    .imePadding()
            )
        }

        // Join Terms Dialog
        showJoinDialog?.let { group ->
            var agreed by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { showJoinDialog = null },
                title = { Text("${group.displayName} - ${stringResource(R.string.group_rules)}") },
                text = {
                    Column {
                        Text(if(stringResource(R.string.nav_home) == "Home") 
                            "1. Respect all farmers.\n2. Share only agri-related info.\n3. Do not spread fake news.\n4. Maintain group privacy."
                            else "1. ರೈತರಿಗೆ ಗೌರವ ನೀಡಿ.\n2. ಕೃಷಿ ಸಂಬಂಧಿತ ಮಾಹಿತಿ ಮಾತ್ರ ಹಂಚಿಕೊಳ್ಳಿ.\n3. ಯಾವುದೇ ತಪ್ಪು ಮಾಹಿತಿ ಹರಡಬೇಡಿ.\n4. ಗುಂಪಿನ ಗೌಪ್ಯತೆಯನ್ನು ಕಾಪಾಡಿ.")
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                            Text(stringResource(R.string.group_agree), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.joinGroup(group.villageName, group.displayName)
                            showJoinDialog = null
                            activeChatGroup = group
                            viewModel.setActiveGroup(group.villageName)
                        },
                        enabled = agreed,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
                    ) { Text(stringResource(R.string.group_join_now)) }
                },
                dismissButton = {
                    TextButton(onClick = { showJoinDialog = null }) { Text(stringResource(R.string.common_cancel)) }
                }
            )
        }
    }
}

@Composable
fun GroupListItem(group: VillageGroup, isJoined: Boolean, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(50.dp),
                shape = CircleShape,
                color = if(isJoined) Color(0xFFE8F5E9) else Color(0xFFF5F5F5)
            ) {
                if (group.imageUrl != null) {
                    AsyncImage(
                        model = group.imageUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = if(isJoined) Icons.AutoMirrored.Filled.Chat else Icons.Default.Groups,
                        contentDescription = null,
                        modifier = Modifier.padding(12.dp),
                        tint = if(isJoined) Color(0xFF2E7D32) else Color.Gray
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(group.displayName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                val membersLabel = if(stringResource(R.string.nav_home) == "Home") "members" else "ಸದಸ್ಯರು"
                Text("${group.memberCount} $membersLabel • ${group.villageName}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isJoined) Color(0xFF2E7D32) else Color(0xFF1B5E20)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(if (isJoined) stringResource(R.string.group_chat_now) else stringResource(R.string.group_join))
            }
        }
    }
}

@Composable
fun ChatInterface(
    messages: List<GroupMessage>,
    onSendMessage: (String, String?) -> Unit,
    modifier: Modifier
) {
    val listState = rememberLazyListState()

    // Scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.size - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize().background(Color(0xFFECE5DD))) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(
                items = messages,
                key = { it.id.toString() + "_" + it.timestamp }
            ) { msg ->
                ChatBubble(msg)
            }
        }

        MessageInput(onSendMessage = onSendMessage)
    }
}

@Composable
fun MessageInput(onSendMessage: (String, String?) -> Unit) {
    var messageText by remember { mutableStateOf("") }
    val context = LocalContext.current
    var tempUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempUri != null) {
            val compressedUri = ImageUtils.compressImage(context, tempUri!!)
            onSendMessage("", compressedUri.toString())
        }
    }

    Surface(
        tonalElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
        color = Color.White
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                val file = File(context.cacheDir, "temp_image_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    file
                )
                tempUri = uri
                cameraLauncher.launch(uri)
            }) {
                Icon(Icons.Default.CameraAlt, contentDescription = "Camera", tint = Color.Gray)
            }
            
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                placeholder = { Text(stringResource(R.string.group_type_message)) },
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            FloatingActionButton(
                onClick = {
                    if (messageText.isNotBlank()) {
                        onSendMessage(messageText, null)
                        messageText = ""
                    }
                },
                containerColor = Color(0xFF075E54),
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsTopAppBar(activeChatGroup: VillageGroup?, onBack: () -> Unit) {
    TopAppBar(
        title = { 
            Text(
                activeChatGroup?.displayName ?: stringResource(R.string.group_title), 
                fontWeight = FontWeight.Black
            ) 
        },
        navigationIcon = {
            if (activeChatGroup != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color(0xFF1B5E20),
            titleContentColor = Color.White
        )
    )
}

@Composable
fun GroupListSection(
    availableGroups: List<VillageGroup>,
    joinedGroups: Set<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onJoinClick: (VillageGroup) -> Unit,
    onChatClick: (VillageGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item { KarnatakaMapHero() }
        
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.common_search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF1B5E20)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1B5E20),
                    focusedLabelColor = Color(0xFF1B5E20)
                )
            )
        }

        item {
            Text(
                text = stringResource(R.string.group_local_groups),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B5E20)
            )
        }

        items(availableGroups, key = { it.villageName }) { group ->
            val isJoined = joinedGroups.contains(group.villageName)
            GroupListItem(
                group = group,
                isJoined = isJoined,
                onAction = {
                    if (isJoined) {
                        onChatClick(group)
                    } else {
                        onJoinClick(group)
                    }
                }
            )
        }
    }
}

@Composable
fun ChatBubble(msg: GroupMessage) {
    val systemMessage = msg.sender.contains("System") || msg.sender.contains("ಕಿಸಾನ್‌ಸ್ವಾಪ್")
    
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = if (systemMessage) Alignment.CenterHorizontally 
                             else if (msg.isMe) Alignment.End 
                             else Alignment.Start
    ) {
        if (systemMessage) {
            Surface(
                color = Color(0xFFFFF9C4),
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = msg.message,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Card(
                shape = RoundedCornerShape(
                    topStart = 12.dp,
                    topEnd = 12.dp,
                    bottomStart = if (msg.isMe) 12.dp else 0.dp,
                    bottomEnd = if (msg.isMe) 0.dp else 12.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (msg.isMe) Color(0xFFDCF8C6) else Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    if (!msg.isMe) {
                        Text(msg.sender, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32), fontSize = 12.sp)
                    }
                    if (!msg.imageUrl.isNullOrEmpty()) {
                        AsyncImage(
                            model = msg.imageUrl,
                            contentDescription = "Image message",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                        if (msg.message.isNotBlank()) Spacer(modifier = Modifier.height(4.dp))
                    }
                    if (msg.message.isNotBlank()) {
                        Text(msg.message, fontSize = 15.sp)
                    }
                    Text(
                        msg.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

@Composable
fun KarnatakaMapHero() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp).height(150.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            AsyncImage(
                model = "https://images.unsplash.com/photo-1500382017468-9049fed747ef?w=800&h=400&fit=crop",
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)
                        )
                    )
            )
            KarnatakaMap(
                modifier = Modifier.size(120.dp).align(Alignment.CenterEnd).alpha(0.3f).offset(x = 10.dp),
                color = Color.White
            )
            Column(modifier = Modifier.padding(24.dp).align(Alignment.CenterStart)) {
                Text("ಗ್ರಾಮ ಸಮುದಾಯ", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text("ಶಿಗ್ಗಾಂವಿ, ಹಾವೇರಿ ಜಿಲ್ಲೆಯ ರೈತರ ಒಕ್ಕೂಟ", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(12.dp))
                Surface(color = Color(0xFF1B5E20), shape = RoundedCornerShape(8.dp)) {
                    Text("1,200+ ರೈತರು ಸಕ್ರಿಯರಾಗಿದ್ದಾರೆ", color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 10.sp)
                }
            }
        }
    }
}
