package uk.ac.tees.mad.chateasy.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import uk.ac.tees.mad.chateasy.MainActivity
import uk.ac.tees.mad.chateasy.R

import uk.ac.tees.mad.chateasy.utils.NotificationHelper

class FCMService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCMService", "New Token: $token")
        updateTokenInFirestore(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        android.util.Log.d("FCMService", "Message Received from FCM: ${message.messageId}")
        
        val title = message.notification?.title ?: message.data["title"] ?: "New Message"
        val body = message.notification?.body ?: message.data["body"] ?: ""
        
        NotificationHelper(applicationContext).showNotification(title, body)
    }

    private fun updateTokenInFirestore(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val data = mapOf("fcmToken" to token)
        FirebaseFirestore.getInstance().collection("user")
            .document(uid)
            .set(data, SetOptions.merge())
            .addOnSuccessListener {
                Log.d("FCMService", "Token updated in Firestore")
            }
            .addOnFailureListener { e ->
                Log.e("FCMService", "Failed to update token", e)
            }
    }
}
