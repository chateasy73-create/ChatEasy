package uk.ac.tees.mad.chateasy.domain

import android.content.ContentResolver
import android.provider.ContactsContract
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

import uk.ac.tees.mad.chateasy.data.Repo
import uk.ac.tees.mad.chateasy.model.ChatMessage
import uk.ac.tees.mad.chateasy.model.ChatUser
import uk.ac.tees.mad.chateasy.model.ResultState
import uk.ac.tees.mad.chateasy.model.UserData

class RepoImpl : Repo {
    private val auth = FirebaseAuth.getInstance()
    private var _firestore: FirebaseFirestore? = null

    private val firestore: FirebaseFirestore
        get() {
            if (_firestore == null) {
                _firestore = FirebaseFirestore.getInstance().apply {
                    val settings = com.google.firebase.firestore.firestoreSettings {
                        setLocalCacheSettings(com.google.firebase.firestore.PersistentCacheSettings.newBuilder().build())
                    }
                    firestoreSettings = settings
                }
            }
            return _firestore!!
        }

    private fun getChatId(uid1: String, uid2: String): String {
        return if (uid1 < uid2) "${uid1}_${uid2}" else "${uid2}_${uid1}"
    }

    override fun getContacts(contentResolver: ContentResolver): Flow<ResultState<List<ChatUser>>> = callbackFlow {
        trySend(ResultState.Loading)
        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            trySend(ResultState.error("User not logged in"))
            close()
            awaitClose {}
            return@callbackFlow
        }

        val phoneToNameMap = mutableMapOf<String, String>()
        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
            ),
            null,
            null,
            null
        )
        cursor?.use {
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            while (it.moveToNext()) {
                val number = it.getString(numberIndex).replace("\\s".toRegex(), "").replace("-", "")
                val name = it.getString(nameIndex)
                phoneToNameMap[number] = name
            }
        }

        firestore.collection("user").get().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val allUsers = task.result.documents.map { doc ->
                    val firestorePhoneNumber = doc.getString("phoneNumber") ?: ""
                    val normalizedPhoneNumber = firestorePhoneNumber.replace("\\s".toRegex(), "").replace("-", "")
                    
                    // Try to find the name in phone contacts first
                    val contactName = phoneToNameMap[normalizedPhoneNumber] 
                        ?: phoneToNameMap.entries.find { it.key.endsWith(normalizedPhoneNumber.takeLast(10)) }?.value
                        ?: doc.getString("name") 
                        ?: doc.getString("email") 
                        ?: "Unknown"

                    ChatUser(
                        uid = doc.getString("uid") ?: "",
                        name = contactName,
                        email = doc.getString("email") ?: "",
                        phoneNumber = firestorePhoneNumber,
                        fcmToken = doc.getString("fcmToken") ?: ""
                    )
                }

                val matchedUsers = allUsers.filter { user ->
                    val normalizedUserPhone = user.phoneNumber.replace("\\s".toRegex(), "").replace("-", "")
                    user.uid != currentUid && (phoneToNameMap.containsKey(normalizedUserPhone) || phoneToNameMap.keys.any { it.endsWith(normalizedUserPhone.takeLast(10)) })
                }

                // Temporary list to hold updated users with last message
                val finalUsers = mutableListOf<ChatUser>()
                var processedCount = 0

                if (matchedUsers.isEmpty()) {
                    trySend(ResultState.Succes(emptyList()))
                    return@addOnCompleteListener
                }

                matchedUsers.forEach { user ->
                    firestore.collection("messages")
                        .whereEqualTo("chatId", getChatId(currentUid, user.uid))
                        .get()
                        .addOnCompleteListener { msgTask ->
                            val lastMsg = if (msgTask.isSuccessful && !msgTask.result.isEmpty) {
                                msgTask.result.documents
                                    .mapNotNull { it.getString("message") to (it.getLong("timestamp") ?: 0L) }
                                    .maxByOrNull { it.second }?.first ?: ""
                            } else ""
                            
                            finalUsers.add(user.copy(lastMessage = lastMsg))
                            processedCount++
                            if (processedCount == matchedUsers.size) {
                                trySend(ResultState.Succes(finalUsers.sortedByDescending { it.lastMessage.isNotEmpty() }))
                            }
                        }
                }
            } else {
                trySend(ResultState.error(task.exception?.localizedMessage ?: "Error fetching users"))
            }
        }
        awaitClose { close() }
    }
    override fun sendMessage(receiverId: String, message: String): Flow<ResultState<String>> = callbackFlow {
        trySend(ResultState.Loading)
        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            trySend(ResultState.error("User not logged in"))
            close()
            awaitClose {}
            return@callbackFlow
        }

        val chatMessage = mapOf(
            "senderId" to currentUid,
            "receiverId" to receiverId,
            "chatId" to getChatId(currentUid, receiverId),
            "message" to message,
            "timestamp" to System.currentTimeMillis()
        )

        firestore.collection("messages").add(chatMessage)
            .addOnSuccessListener {
                android.util.Log.d("RepoImpl", "Message saved to Firestore. Fetching receiver token for: $receiverId")
                // Get receiver's token and send push notification
                firestore.collection("user").document(receiverId).get()
                    .addOnSuccessListener { document ->
                        val receiverToken = document.getString("fcmToken")
                        if (!receiverToken.isNullOrEmpty()) {
                            android.util.Log.d("RepoImpl", "Receiver token found: $receiverToken. Sending FCM...")
                            sendPushNotification(receiverToken, message)
                        } else {
                            android.util.Log.w("RepoImpl", "Receiver token NOT FOUND in Firestore for: $receiverId")
                        }
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.e("RepoImpl", "Failed to get receiver document", e)
                    }
                trySend(ResultState.Succes("Message Sent"))
            }
            .addOnFailureListener { e ->
                trySend(ResultState.error(e.localizedMessage ?: "Failed to send message"))
            }
        awaitClose {  }
    }

    private fun sendPushNotification(token: String, message: String) {
        val client = OkHttpClient()
        val json = JSONObject()
        val data = JSONObject()
        val notification = JSONObject()

        try {
            notification.put("title", "New Message")
            notification.put("body", message)
            
            data.put("title", "New Message")
            data.put("body", message)
            
            json.put("to", token)
            json.put("notification", notification)
            json.put("data", data)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = json.toString().toRequestBody(mediaType)

            // NOTE: This uses the Legacy FCM API. A Server Key is required.
            // For production, this should be handled by a Cloud Function to keep the key secure.
            val serverKey = "YOUR_FCM_SERVER_KEY_HERE" 
            
            if (serverKey == "YOUR_FCM_SERVER_KEY_HERE") {
                android.util.Log.e("RepoImpl", "CRITICAL: FCM Server Key is still a placeholder. Notifications will NOT work.")
                return
            }

            val request = Request.Builder()
                .url("https://fcm.googleapis.com/fcm/send")
                .post(requestBody)
                .addHeader("Authorization", "key=$serverKey")
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    android.util.Log.e("RepoImpl", "FCM Send Failed", e)
                }

                override fun onResponse(call: Call, response: Response) {
                    android.util.Log.d("RepoImpl", "FCM Send Response: ${response.code}")
                    response.close()
                }
            })
        } catch (e: Exception) {
            android.util.Log.e("RepoImpl", "FCM Preparation Failed", e)
        }
    }

    override fun getMessages(receiverId: String): Flow<ResultState<List<ChatMessage>>> = callbackFlow {
        trySend(ResultState.Loading)
        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            trySend(ResultState.error("User not logged in"))
            close()
            awaitClose {}
            return@callbackFlow
        }

        val registration = firestore.collection("messages")
            .whereEqualTo("chatId", getChatId(currentUid, receiverId))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(ResultState.error(error.localizedMessage ?: "Error fetching messages"))
                    return@addSnapshotListener
                }
 
                if (snapshot != null) {
                    val messages = snapshot.documents.mapNotNull { doc ->
                        ChatMessage(
                            senderId = doc.getString("senderId") ?: "",
                            receiverId = doc.getString("receiverId") ?: "",
                            chatId = doc.getString("chatId") ?: "",
                            message = doc.getString("message") ?: "",
                            timestamp = doc.getLong("timestamp") ?: 0L
                        )
                    }.sortedBy { it.timestamp }
                    trySend(ResultState.Succes(messages))
                }
            }

        awaitClose { registration.remove() }
    }

    override fun getNewMessages(): Flow<ChatMessage> = callbackFlow {
        val currentUid = auth.currentUser?.uid ?: run {
            android.util.Log.w("RepoImpl", "getNewMessages: No current UID. Listener aborted.")
            awaitClose {}
            return@callbackFlow
        }
        
        android.util.Log.d("RepoImpl", "Starting global message listener for: $currentUid")
        var isInitialSnapshot = true

        val registration = firestore.collection("messages")
            .whereEqualTo("receiverId", currentUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("RepoImpl", "Snapshot listener error", error)
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    android.util.Log.d("RepoImpl", "Snapshot received. isInitial: $isInitialSnapshot, ChangeCount: ${snapshot.documentChanges.size}")
                    
                    if (isInitialSnapshot) {
                        isInitialSnapshot = false
                        android.util.Log.d("RepoImpl", "Skipping initial snapshot load...")
                        return@addSnapshotListener
                    }

                    for (change in snapshot.documentChanges) {
                        if (change.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                            val doc = change.document
                            val message = ChatMessage(
                                senderId = doc.getString("senderId") ?: "",
                                receiverId = doc.getString("receiverId") ?: "",
                                chatId = doc.getString("chatId") ?: "",
                                message = doc.getString("message") ?: "",
                                timestamp = doc.getLong("timestamp") ?: 0L
                            )
                            android.util.Log.d("RepoImpl", "NEW MESSAGE RECEIVED: ${message.message}")
                            trySend(message)
                        }
                    }
                }
            }
        awaitClose { 
            android.util.Log.d("RepoImpl", "Closing global message listener...")
            registration.remove() 
        }
    }
    override suspend fun registerUser(userdata: UserData): Flow<ResultState<String>> =
        callbackFlow {

            trySend(ResultState.Loading)

            val email = userdata.email
            val password = userdata.password
            val phoneNumber = userdata.phoneNumber


            if (email.isNullOrEmpty() || password.isNullOrEmpty()) {
                trySend(ResultState.error("Email or Password cannot be empty"))
                close()
                awaitClose {}
                return@callbackFlow
            }

            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val uid = auth.currentUser?.uid
                        if (uid != null) {
                            val userMap = mapOf(
                                "uid" to uid,
                                "email" to email,
                                "phoneNumber" to phoneNumber
                            )
                            firestore.collection("user").document(uid)
                                .set(userMap)
                                .addOnSuccessListener {
                                    trySend(ResultState.Succes("Registration Successful"))
                                }
                                .addOnFailureListener { e ->
                                    trySend(ResultState.error(e.localizedMessage ?: "Firestore error"))
                                }
                        } else {
                            trySend(ResultState.error("User UID not found"))
                        }
                    } else {
                        trySend(
                            ResultState.error(
                                task.exception?.localizedMessage ?: "Unknown error"
                            )
                        )
                    }
                }

            awaitClose { close() }
        }

    override fun loginuserwithemailandpassword(userdata: UserData): Flow<ResultState<String>> =
        callbackFlow {

            trySend(ResultState.Loading)

            val email = userdata.email
            val password = userdata.password

            if (email.isNullOrEmpty() || password.isNullOrEmpty()) {
                trySend(ResultState.error("Email or Password cannot be empty"))
                close()
                awaitClose {}
                return@callbackFlow
            }

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        trySend(ResultState.Succes("Login Successful"))
                    } else {
                        trySend(
                            ResultState.error(
                                task.exception?.localizedMessage ?: "Unknown error"
                            )
                        )
                    }
                }

            awaitClose { close() }
        }

    override fun updateFcmToken(token: String): Flow<ResultState<String>> = callbackFlow {
        trySend(ResultState.Loading)
        val uid = auth.currentUser?.uid
        if (uid != null) {
            val data = mapOf("fcmToken" to token)
            firestore.collection("user").document(uid)
                .set(data, SetOptions.merge())
                .addOnSuccessListener {
                    trySend(ResultState.Succes("Token Updated"))
                }
                .addOnFailureListener { e ->
                    trySend(ResultState.error(e.localizedMessage ?: "Firestore error"))
                }
        } else {
            trySend(ResultState.error("User not logged in"))
        }
        awaitClose { close() }
    }

    override fun logout(): Flow<ResultState<String>> = callbackFlow {
        trySend(ResultState.Loading)
        auth.signOut()
        trySend(ResultState.Succes("Logged out"))
        close()
        awaitClose { }
    }

    override fun clearCache(): Flow<ResultState<String>> = callbackFlow {
        trySend(ResultState.Loading)
        firestore.terminate().addOnCompleteListener { terminateTask ->
            if (terminateTask.isSuccessful) {
                firestore.clearPersistence().addOnCompleteListener { clearTask ->
                    if (clearTask.isSuccessful) {
                        trySend(ResultState.Succes("Cache Cleared"))
                    } else {
                        trySend(ResultState.error(clearTask.exception?.localizedMessage ?: "Failed to clear cache"))
                    }
                    _firestore = null // Reset the instance so it gets re-initialized on next use
                    close()
                }
            } else {
                trySend(ResultState.error(terminateTask.exception?.localizedMessage ?: "Failed to terminate Firestore"))
                close()
            }
        }
        awaitClose { }
    }
}