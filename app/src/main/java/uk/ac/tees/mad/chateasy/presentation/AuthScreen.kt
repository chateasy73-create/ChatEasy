package uk.ac.tees.mad.chateasy.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import uk.ac.tees.mad.chateasy.ViewModel.AppViewModel
import uk.ac.tees.mad.chateasy.model.UserData
import uk.ac.tees.mad.chateasy.navigation.Routes
import uk.ac.tees.mad.chateasy.ui.theme.ChatEasyTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import uk.ac.tees.mad.chateasy.utils.BackgroundUtils

@Composable
fun AuthScreen(viewModel: AppViewModel, navController: NavController) {
    val state by viewModel.authScreenState
    var isLogin by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }

    LaunchedEffect(state.success) {
        if (state.success) {
            navController.navigate(Routes.home) {
                popUpTo(Routes.auth) { inclusive = true }
            }
        }
    }

    AuthContent(
        isLogin = isLogin,
        email = email,
        password = password,
        phoneNumber = phoneNumber,
        isLoading = state.isLoading,
        error = state.error,
        onEmailChange = { email = it },
        onPasswordChange = { password = it },
        onPhoneNumberChange = { phoneNumber = it },
        onToggleMode = { 
            isLogin = !isLogin 
            viewModel.resetLoginState()
        },
        onSubmit = {
            val userData = UserData(
                email = email,
                password = password,
                phoneNumber = phoneNumber
            )
            if (isLogin) {
                viewModel.loginUser(userData)
            } else {
                viewModel.registerUser(userData)
            }
        }
    )
}

@Composable
fun AuthContent(
    isLogin: Boolean,
    email: String,
    password: String,
    phoneNumber: String,
    isLoading: Boolean,
    error: String?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onPhoneNumberChange: (String) -> Unit,
    onToggleMode: () -> Unit,
    onSubmit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(BackgroundUtils.brandBackground())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.85f),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isLogin) "Welcome Back" else "Create Account",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1E293B)
                    )
                    
                    Text(
                        text = if (isLogin) "Sign in to continue" else "Find friends and chat",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                    )
                    
                    OutlinedTextField(
                        value = email,
                        onValueChange = onEmailChange,
                        label = { Text("Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    if (!isLogin) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = onPhoneNumberChange,
                            label = { Text("Phone Number") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = onPasswordChange,
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    if (error != null) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(28.dp))
                    
                    if (isLoading) {
                        CircularProgressIndicator(color = Color(0xFF6366F1))
                    } else {
                        Button(
                            onClick = onSubmit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF6366F1)
                            )
                        ) {
                            Text(
                                text = if (isLogin) "Continue" else "Create account",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                    
                    TextButton(onClick = onToggleMode, modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = if (isLogin) "Don't have an account? Sign Up" else "Already have an account? Login",
                            color = Color(0xFF6366F1),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Login Light")
@Composable
fun AuthScreenLoginPreview() {
    ChatEasyTheme(darkTheme = false) {
        AuthContent(
            isLogin = true,
            email = "user@example.com",
            password = "password",
            phoneNumber = "",
            isLoading = false,
            error = null,
            onEmailChange = {},
            onPasswordChange = {},
            onPhoneNumberChange = {},
            onToggleMode = {},
            onSubmit = {}
        )
    }
}

@Preview(showBackground = true, name = "Login Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
fun AuthScreenLoginDarkPreview() {
    ChatEasyTheme(darkTheme = true) {
        AuthContent(
            isLogin = true,
            email = "user@example.com",
            password = "password",
            phoneNumber = "",
            isLoading = false,
            error = null,
            onEmailChange = {},
            onPasswordChange = {},
            onPhoneNumberChange = {},
            onToggleMode = {},
            onSubmit = {}
        )
    }
}

@Preview(showBackground = true, name = "SignUp Light")
@Composable
fun AuthScreenSignUpPreview() {
    ChatEasyTheme(darkTheme = false) {
        AuthContent(
            isLogin = false,
            email = "",
            password = "",
            phoneNumber = "",
            isLoading = false,
            error = null,
            onEmailChange = {},
            onPasswordChange = {},
            onPhoneNumberChange = {},
            onToggleMode = {},
            onSubmit = {}
        )
    }
}

@Preview(showBackground = true, name = "SignUp Dark", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
fun AuthScreenSignUpDarkPreview() {
    ChatEasyTheme(darkTheme = true) {
        AuthContent(
            isLogin = false,
            email = "",
            password = "",
            phoneNumber = "",
            isLoading = false,
            error = null,
            onEmailChange = {},
            onPasswordChange = {},
            onPhoneNumberChange = {},
            onToggleMode = {},
            onSubmit = {}
        )
    }
}
