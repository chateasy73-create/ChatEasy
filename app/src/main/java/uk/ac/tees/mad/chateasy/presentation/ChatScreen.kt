package uk.ac.tees.mad.chateasy.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.google.firebase.auth.FirebaseAuth
import uk.ac.tees.mad.chateasy.ViewModel.AppViewModel
import uk.ac.tees.mad.chateasy.ViewModel.ChatScreenState
import uk.ac.tees.mad.chateasy.model.ChatMessage
import uk.ac.tees.mad.chateasy.model.ChatUser
import uk.ac.tees.mad.chateasy.ui.theme.ChatEasyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: AppViewModel, userId: String, navController: NavController) {
    val state by viewModel.chatScreenState
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    var messageText by remember { mutableStateOf("") }

    LaunchedEffect(userId) {
        viewModel.getMessages(userId)
    }

    val homeState by viewModel.homeScreenState
    val receiver = homeState.contacts.find { it.uid == userId }

    ChatScreenContent(
        state = state,
        receiver = receiver,
        currentUid = currentUid,
        messageText = messageText,
        onMessageChange = { messageText = it },
        onBack = { navController.popBackStack() },
        onSend = {
            if (messageText.isNotBlank()) {
                viewModel.sendMessage(userId, messageText)
                messageText = ""
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreenContent(
    state: ChatScreenState,
    receiver: ChatUser?,
    currentUid: String,
    messageText: String,
    onMessageChange: (String) -> Unit,
    onBack: () -> Unit,
    onSend: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Profile Picture with Status Dot
                        Box(modifier = Modifier.size(44.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(getRandomColor(receiver?.name ?: "")),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (receiver?.name ?: "E").take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            // Status Dot
//                            Box(
//                                modifier = Modifier
//                                    .size(12.dp)
//                                    .clip(CircleShape)
//                                    .background(Color.White)
//                                    .align(Alignment.BottomEnd)
//                                    .padding(1.dp)
//                            ) {
//                                Box(
//                                    modifier = Modifier
//                                        .fillMaxSize()
//                                        .clip(CircleShape)
//                                        .background(Color(0xFF00C853))
//                                )
//                            }
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        Column {
                            Text(
                                receiver?.name ?: "Elena Vance", 
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )

                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        bottomBar = {
            ChatInput(
                messageText = messageText,
                onMessageChange = onMessageChange,
                onSend = onSend
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.isLoading && state.messages.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (state.error != null) {
                Text(
                    text = state.error ?: "Error loading messages",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = false,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                color = Color(0xFFF0F0F0),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "TODAY",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    items(state.messages) { message ->
                        MessageBubble(
                            message = message,
                            isCurrentUser = message.senderId == currentUid
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: ChatMessage, isCurrentUser: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isCurrentUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isCurrentUser) 16.dp else 4.dp,
                bottomEnd = if (isCurrentUser) 4.dp else 16.dp
            ),
            color = if (isCurrentUser) Color(0xFF0066CC) else Color(0xFFE8E8E8)
        ) {
            Text(
                text = message.message,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .widthIn(max = 280.dp),
                color = if (isCurrentUser) Color.White else Color(0xFF1A1A1A),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = if (isCurrentUser) "${formatTimestamp(message.timestamp)} • Read" else formatTimestamp(message.timestamp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun ChatInput(
    messageText: String,
    onMessageChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Surface(
        color = Color(0xFFF5F7FA),
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = null
            ) {
                BasicTextField(
                    value = messageText,
                    onValueChange = onMessageChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    decorationBox = { innerTextField ->
                        if (messageText.isEmpty()) {
                            Text("Type a message...", color = Color.Gray)
                        }
                        innerTextField()
                    }
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0066CC))
                    .clickable(onClick = onSend, enabled = messageText.isNotBlank()),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ChatScreenPreview() {
    ChatEasyTheme {
        val currentTime = System.currentTimeMillis()
        val mockMessages = listOf(
            ChatMessage(senderId = "2", receiverId = "1", message = "The draft for the new editorial layout is ready. I've focused on the \"Ethereal Dialogue\" theme we discussed.", timestamp = currentTime - 3600000),
            ChatMessage(senderId = "2", receiverId = "1", message = "Did you have a chance to look at the typography scales?", timestamp = currentTime - 3500000),
            ChatMessage(senderId = "1", receiverId = "2", message = "Just opened it! The 2.75rem display headers look incredible. It really gives it that premium feel.", timestamp = currentTime - 3400000),
            ChatMessage(senderId = "2", receiverId = "1", message = "Exactly. Space is the luxury here. I'm thinking of adding a subtle glassmorphism effect to the navigation bars to reinforce the depth. What do you think?", timestamp = currentTime - 3300000)
        )
        ChatScreenContent(
            state = ChatScreenState(messages = mockMessages),
            receiver = ChatUser(name = "Elena Vance"),
            currentUid = "1",
            messageText = "",
            onMessageChange = {},
            onBack = {},
            onSend = {}
        )
    }
}

private fun getRandomColor(seed: String): Color {
    val colors = listOf(
        Color(0xFFEF5350), Color(0xFFEC407A), Color(0xFFAB47BC),
        Color(0xFF7E57C2), Color(0xFF5C6BC0), Color(0xFF42A5F5),
        Color(0xFF26A69A), Color(0xFF66BB6A), Color(0xFFFFA726)
    )
    return colors[seed.hashCode().coerceAtLeast(0) % colors.size]
}

fun formatTimestamp(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val date = Date(timestamp)
    val now = Calendar.getInstance()
    val messageTime = Calendar.getInstance().apply { time = date }

    return when {
        now.get(Calendar.DATE) == messageTime.get(Calendar.DATE) && 
        now.get(Calendar.MONTH) == messageTime.get(Calendar.MONTH) && 
        now.get(Calendar.YEAR) == messageTime.get(Calendar.YEAR) -> {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
        }
        now.get(Calendar.DATE) - messageTime.get(Calendar.DATE) == 1 &&
        now.get(Calendar.MONTH) == messageTime.get(Calendar.MONTH) && 
        now.get(Calendar.YEAR) == messageTime.get(Calendar.YEAR) -> {
            "YESTERDAY"
        }
        else -> {
            SimpleDateFormat("MMM d", Locale.getDefault()).format(date).uppercase()
        }
    }
}
