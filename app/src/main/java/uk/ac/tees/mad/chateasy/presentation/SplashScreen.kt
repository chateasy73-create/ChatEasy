package uk.ac.tees.mad.chateasy.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import uk.ac.tees.mad.chateasy.R
import uk.ac.tees.mad.chateasy.navigation.Routes
import uk.ac.tees.mad.chateasy.ui.theme.ChatEasyTheme

@Composable
fun SplashScreen(navController: NavController) {
    val auth = FirebaseAuth.getInstance()

    LaunchedEffect(Unit) {
        delay(2000)
        if (auth.currentUser == null) {
            navController.navigate(Routes.auth) {
                popUpTo(Routes.splash) { inclusive = true }
            }
        } else {
            navController.navigate(Routes.home) {
                popUpTo(Routes.splash) { inclusive = true }
            }
        }
    }

    SplashScreenContent()
}

@Composable
fun SplashScreenContent() {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0F172A) else Color.White)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(if (isDark) Color(0xFF6366F1) else Color(0xFF0066CC)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.mipmap.chat_easy_icon),
                contentDescription = "App Icon",
                modifier = Modifier.size(120.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "ChatEasy",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color.White else Color.Black
        )

        Text(
            text = "THE ETHEREAL DIALOGUE",
            fontSize = 12.sp,
            fontWeight = FontWeight.Light,
            color = if (isDark) Color.White.copy(alpha = 0.6f) else Color.Gray,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(48.dp))

        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp,
            color = if (isDark) Color(0xFF6366F1) else MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Securing connection",
            fontSize = 12.sp,
            color = if (isDark) Color.White.copy(alpha = 0.4f) else Color.Gray
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "POWERED BY SECURE FORWARD\nINFRASTRUCTURE",
            fontSize = 10.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color.White.copy(alpha = 0.3f) else Color.LightGray,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Preview(showBackground = true, name = "Light Mode")
@Composable
fun SplashScreenPreview() {
    ChatEasyTheme(darkTheme = false) {
        SplashScreenContent()
    }
}

@Preview(showBackground = true, name = "Dark Mode", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
fun SplashScreenDarkPreview() {
    ChatEasyTheme(darkTheme = true) {
        SplashScreenContent()
    }
}
