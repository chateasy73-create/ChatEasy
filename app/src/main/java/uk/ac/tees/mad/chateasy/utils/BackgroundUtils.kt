package uk.ac.tees.mad.chateasy.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object BackgroundUtils {
    
    // Premium Indigo to Slate/Purple Gradient
    @Composable
    fun brandBackground(): Modifier {
        val isDark = isSystemInDarkTheme()
        val colors = if (isDark) {
            listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155))
        } else {
            listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9), Color(0xFFE2E8F0))
        }
        
        return Modifier.background(
            Brush.verticalGradient(colors)
        )
    }

    // Glassmorphic Surface Colors
    @Composable
    fun glassSurfaceColor(): Color {
        return if (isSystemInDarkTheme()) {
            Color.White.copy(alpha = 0.05f)
        } else {
            Color.White.copy(alpha = 0.7f)
        }
    }

    fun getRandomColor(seed: String): Color {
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
}
