package uk.ac.tees.mad.chateasy.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import uk.ac.tees.mad.chateasy.ViewModel.AppViewModel
import uk.ac.tees.mad.chateasy.ViewModel.HomeScreenState
import uk.ac.tees.mad.chateasy.model.ChatUser
import uk.ac.tees.mad.chateasy.navigation.Routes
import uk.ac.tees.mad.chateasy.ui.theme.ChatEasyTheme

import com.google.firebase.messaging.FirebaseMessaging

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: AppViewModel, navController: NavController) {
    val state by viewModel.homeScreenState
    val context = LocalContext.current
    
    val permissions = remember {
        mutableStateListOf(
            Manifest.permission.READ_CONTACTS,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.POST_NOTIFICATIONS
            } else {
                null
            }
        ).filterNotNull()
    }

    var permissionsGranted by remember {
        mutableStateOf(
            permissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { result ->
            permissionsGranted = result.values.all { it }
            if (permissionsGranted) {
                viewModel.getContacts(context.contentResolver)
            }
        }
    )

    LaunchedEffect(Unit) {
        if (!permissionsGranted) {
            launcher.launch(permissions.toTypedArray())
        } else {
            viewModel.getContacts(context.contentResolver)
        }
        
        // Update FCM Token
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                task.result?.let { token ->
                    viewModel.updateFcmToken(token)
                }
            }
        }
    }

    HomeScreenContent(
        state = state,
        hasPermission = permissionsGranted,
        onGrantPermission = { launcher.launch(permissions.toTypedArray()) },
        onContactClick = { contact ->
            navController.navigate("${Routes.chat}/${contact.uid}")
        },
        onSettingsClick = {
            navController.navigate(Routes.Setting)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenContent(
    state: HomeScreenState,
    hasPermission: Boolean,
    onGrantPermission: () -> Unit,
    onContactClick: (ChatUser) -> Unit,
    onSettingsClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "ChatEasy",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                    }
                },
                 actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
//        floatingActionButton = {
//            FloatingActionButton(
//                onClick = { /* TODO: Implement New Chat */ },
//                containerColor = Color(0xFF0066CC),
//                contentColor = Color.White,
//                shape = RoundedCornerShape(16.dp),
//                modifier = Modifier.padding(bottom = 16.dp, end = 8.dp)
//            ) {
//                Icon(Icons.Default.Edit, contentDescription = "New Message")
//            }
//        },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = true,
                    onClick = { },
                    icon = { Icon(Icons.Default.ChatBubble, contentDescription = null) },
                    label = { Text("MESSAGES", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF0066CC),
                        selectedTextColor = Color(0xFF0066CC),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color.Transparent
                    )
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                !hasPermission -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Contacts permission is required to find friends.")
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onGrantPermission) {
                            Text("Grant Permission")
                        }
                    }
                }
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                state.error != null -> {
                    Text(
                        text = state.error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header Section
                        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                            Text(
                                "Messages",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1A1A1A)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Catch up with your recent ethereal dialogues.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(state.contacts) { contact ->
                                ContactItem(contact = contact) {
                                    onContactClick(contact)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactItem(contact: ChatUser, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Profile Picture with Status Indicator
        Box(modifier = Modifier.size(60.dp)) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(getRandomColor(contact.name)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.name.take(1).uppercase(),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Status Dot
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF0066CC))
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                )
                
                Text(
                    text = formatTimestamp(contact.lastMessageTimestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (contact.uid == "1") Color(0xFF0066CC) else Color.Gray,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contact.lastMessage.ifEmpty { 
                        when(contact.uid) {
                            "1" -> "The editorial draft look..."
                            "2" -> "Let's connect on the new fl..."
                            "3" -> "The presentation was very ..."
                            else -> "Tap to start a conversation"
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                
                // Unread Dot
                if (contact.uid == "1") {
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0066CC))
                    )
                }
            }
        }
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

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    ChatEasyTheme {
        val currentTime = System.currentTimeMillis()
        val mockContacts = listOf(
            ChatUser(uid = "1", name = "Elena Thorne", lastMessage = "The editorial draft look...", lastMessageTimestamp = currentTime),
            ChatUser(uid = "2", name = "Marcus Chen", lastMessage = "Let's connect on the new fl...", lastMessageTimestamp = currentTime - 86400000),
            ChatUser(uid = "3", name = "Sophia Aris", lastMessage = "The presentation was very ...", lastMessageTimestamp = currentTime - 86400000 * 3),
            ChatUser(uid = "4", name = "Julian Vane", lastMessage = "Did you get a chance to re...", lastMessageTimestamp = currentTime - 86400000 * 5),
            ChatUser(uid = "5", name = "Sarah Jenkins", lastMessage = "Thanks for the feedback o...", lastMessageTimestamp = currentTime - 86400000 * 7)
        )
        HomeScreenContent(
            state = HomeScreenState(contacts = mockContacts),
            hasPermission = true,
            onGrantPermission = {},
            onContactClick = {},
            onSettingsClick = {}
        )
    }
}