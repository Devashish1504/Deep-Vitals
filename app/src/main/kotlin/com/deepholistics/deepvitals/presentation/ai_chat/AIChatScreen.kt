package com.deepholistics.deepvitals.presentation.ai_chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deepholistics.deepvitals.domain.model.ChatMessage
import com.deepholistics.deepvitals.ui.theme.*
import kotlinx.coroutines.launch
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.lazy.LazyRow

@Composable
fun AIChatScreen(
    viewModel: AIChatViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.processUploadedReport(context, it)
        }
    }

    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraImageUri?.let { viewModel.attachImage(it) }
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.attachImage(it)
        }
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // Group messages by date
    val groupedMessages = remember(state.messages) {
        state.messages.groupBy { msg ->
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(msg.timestamp))
        }
    }

    // Map to keep track of first message index for each date for scrolling
    val dateToScrollIndex = remember(state.messages) {
        val mapping = mutableMapOf<String, Int>()
        var currentIndex = 0
        groupedMessages.forEach { (date, messages) ->
            mapping[date] = currentIndex
            currentIndex += 1 // For the date header item
            currentIndex += messages.size
        }
        mapping
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = DeepBlack,
                drawerContentColor = PureWhite
            ) {
                Spacer(Modifier.height(16.dp))
                Text("Chat History", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp), color = PureWhite)
                Divider(color = DividerColor)
                
                LazyColumn(modifier = Modifier.weight(1f)) {
                    groupedMessages.keys.forEach { dateHeader ->
                        item {
                            Surface(
                                onClick = {
                                    dateToScrollIndex[dateHeader]?.let { index ->
                                        scope.launch {
                                            listState.animateScrollToItem(index)
                                            drawerState.close()
                                        }
                                    }
                                },
                                color = java.lang.Object().let { DeepBlack }, // Using Surface for clickability
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(dateHeader, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    IconButton(onClick = {
                                        viewModel.deleteChatHistoryForDate(dateHeader)
                                    }) {
                                        Icon(Icons.Filled.DeleteOutline, "Delete", tint = VitalRed, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                
                Divider(color = DividerColor)
                TextButton(
                    onClick = { viewModel.clearAllChatHistory(); scope.launch { drawerState.close() } },
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Icon(Icons.Filled.DeleteForever, null, tint = VitalRed)
                    Spacer(Modifier.width(8.dp))
                    Text("Clear All History", color = VitalRed)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepBlack)
                .statusBarsPadding()
                .imePadding()
        ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = PureWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DeepVitals AI",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite
                )
                Text(
                    text = if (state.isTyping) "Typing..." else "Your wellness companion",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.isTyping) VitalGreen else SubtleGray
                )
            }
            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = "History",
                    tint = VitalBlue
                )
            }
        }

        Divider(color = DividerColor, thickness = 0.5.dp)

        // Upload Status Banner
        if (state.reportUploadStatus != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VitalBlueSoft)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.reportUploadStatus ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = VitalBlue
                )
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            groupedMessages.forEach { (date, messages) ->
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleGray,
                            modifier = Modifier.background(CardDark, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                items(messages, key = { it.id }) { message ->
                    ChatBubble(message = message)
                }
            }

            if (state.isTyping) {
                item { TypingIndicator() }
            }
        }

        // Quick suggestions
        if (state.messages.size <= 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("How's my health?", "Water tips", "Sleep advice").forEach { suggestion ->
                    SuggestionChip(
                        onClick = { viewModel.sendMessage(suggestion) },
                        label = {
                            Text(suggestion, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                        },
                        shape = ChipShape,
                        border = SuggestionChipDefaults.suggestionChipBorder(
                            borderColor = GlassBorder
                        ),
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = CardDark
                        )
                    )
                }
            }
        }

        // Input Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            // Pending Images Preview
            if (state.pendingImages.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.pendingImages) { uri ->
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardDark)
                                .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                        ) {
                            Text("Img", modifier = Modifier.align(Alignment.Center), color = SubtleGray)
                            IconButton(
                                onClick = { viewModel.removeImage(uri) },
                                modifier = Modifier.align(Alignment.TopEnd).size(20.dp).padding(2.dp).background(DeepBlack.copy(alpha=0.5f), CircleShape)
                            ) {
                                Icon(Icons.Filled.Close, "Remove", tint = PureWhite, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = {
                    val file = File(context.cacheDir, "camera_capture_${System.currentTimeMillis()}.jpg")
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.provider",
                        file
                    )
                    cameraImageUri = uri
                    cameraLauncher.launch(uri)
                }) {
                    Icon(Icons.Filled.PhotoCamera, "Take Photo", tint = VitalBlue)
                }
                IconButton(onClick = { imageLauncher.launch("image/*") }) {
                    Icon(Icons.Filled.AddPhotoAlternate, "Add Image", tint = VitalBlue)
                }
                IconButton(onClick = { pdfLauncher.launch("application/pdf") }) {
                    Icon(Icons.Filled.UploadFile, "Add Document", tint = VitalGreen)
                }
                
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text("Ask DeepVitals AI...", style = MaterialTheme.typography.bodyMedium, color = SubtleGray)
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedContainerColor = CardDark,
                        unfocusedContainerColor = CardDark,
                        focusedBorderColor = GlassBorder,
                        unfocusedBorderColor = DividerColor,
                        cursorColor = PureWhite
                    ),
                    maxLines = 4
                )
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() || state.pendingImages.isNotEmpty()) {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (inputText.isNotBlank() || state.pendingImages.isNotEmpty()) PureWhite else MediumGray)
                ) {
                    Icon(
                        Icons.Filled.Send,
                        "Send",
                        tint = DeepBlack,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.isFromUser
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isUser) {
                IconButton(
                    onClick = { 
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(message.content))
                    },
                    modifier = Modifier.size(32.dp).padding(bottom = 4.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, null, tint = SubtleGray, modifier = Modifier.size(16.dp))
                }
            }

            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        )
                    )
                    .background(if (isUser) PureWhite else CardDark)
                    .then(
                        if (!isUser) Modifier.border(0.5.dp, GlassBorder, RoundedCornerShape(
                            topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp
                        )) else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
                        lineHeight = 20.sp
                    )
                }
            }

            if (!isUser) {
                IconButton(
                    onClick = { 
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(message.content))
                    },
                    modifier = Modifier.size(32.dp).padding(bottom = 4.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, null, tint = SubtleGray, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TypingIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "typing")
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .border(0.5.dp, GlassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        repeat(3) { index ->
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, delayMillis = index * 200),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot$index"
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(SubtleGray.copy(alpha = alpha))
            )
        }
    }
}
