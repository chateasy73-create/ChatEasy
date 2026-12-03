package uk.ac.tees.mad.chateasy.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import uk.ac.tees.mad.chateasy.ViewModel.AppViewModel
import uk.ac.tees.mad.chateasy.ViewModel.SettingsScreenState
import uk.ac.tees.mad.chateasy.navigation.Routes
import uk.ac.tees.mad.chateasy.ui.theme.ChatEasyTheme
import uk.ac.tees.mad.chateasy.utils.BackgroundUtils
import androidx.compose.foundation.isSystemInDarkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: AppViewModel, navController: NavController) {
    val state by viewModel.settingsScreenState

    LaunchedEffect(state.logoutSuccess) {
        if (state.logoutSuccess) {
            viewModel.resetSettingsState()
            viewModel.resetLoginState()
            navController.navigate(Routes.auth) {
                popUpTo(0)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().then(BackgroundUtils.brandBackground())) {
        SettingsScreenContent(
            state = state,
            onBack = { navController.popBackStack() },
            onClearCache = { viewModel.clearCache() },
            onLogout = { viewModel.logout() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    state: SettingsScreenState,
    onBack: () -> Unit,
    onClearCache: () -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Settings", 
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSystemInDarkTheme()) Color.White else Color(0xFF1E293B)
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, 
                            contentDescription = "Back",
                            tint = if (isSystemInDarkTheme()) Color.White else Color(0xFF1E293B)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White.copy(alpha = 0.5f)
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFF6366F1))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Account",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isSystemInDarkTheme()) Color.White else Color(0xFF1E293B)
                )
                
                SettingsItem(
                    icon = Icons.Default.Delete,
                    title = "Clear chat cache",
                    subtitle = "Release local storage space.",
                    showSuccess = state.cacheCleared,
                    onClick = onClearCache
                )

                SettingsItem(
                    icon = Icons.Default.ExitToApp,
                    title = "Logout",
                    subtitle = "Sign out of ChatEasy.",
                    titleColor = Color(0xFFEF4444),
                    iconColor = Color(0xFFEF4444),
                    onClick = onLogout
                )
            }
        }
    }
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    titleColor: Color = Color.Unspecified,
    iconColor: Color = Color(0xFF6366F1),
    showSuccess: Boolean = false,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = if (isDark) 0.1f else 0.7f),
        border = null
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (titleColor == Color.Unspecified) (if (isDark) Color.White else Color(0xFF1E293B)) else titleColor,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (showSuccess) "Done! Cache cleared." else subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (showSuccess) Color(0xFF10B981) else (if (isDark) Color.White.copy(alpha = 0.6f) else Color.Gray)
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Light Mode")
@Composable
fun SettingsScreenPreview() {
    ChatEasyTheme(darkTheme = false) {
        SettingsScreenContent(
            state = SettingsScreenState(),
            onBack = {},
            onClearCache = {},
            onLogout = {}
        )
    }
}

@Preview(showBackground = true, name = "Dark Mode", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
fun SettingsScreenDarkPreview() {
    ChatEasyTheme(darkTheme = true) {
        SettingsScreenContent(
            state = SettingsScreenState(),
            onBack = {},
            onClearCache = {},
            onLogout = {}
        )
    }
}
