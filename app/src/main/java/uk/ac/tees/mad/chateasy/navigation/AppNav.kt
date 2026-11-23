package uk.ac.tees.mad.chateasy.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import uk.ac.tees.mad.chateasy.ViewModel.AppViewModel
import uk.ac.tees.mad.chateasy.domain.RepoImpl
import uk.ac.tees.mad.chateasy.presentation.AuthScreen
import uk.ac.tees.mad.chateasy.presentation.HomeScreen
import uk.ac.tees.mad.chateasy.presentation.ChatScreen
import uk.ac.tees.mad.chateasy.presentation.SettingsScreen
import uk.ac.tees.mad.chateasy.presentation.SplashScreen

@Composable
fun AppNav() {
    val navController = rememberNavController()
    val repo = RepoImpl()
    val viewModel: AppViewModel = viewModel(factory = AppViewModel.Factory(repo))
    
    NavHost(navController = navController, startDestination = Routes.splash) {
        composable(Routes.splash) {
            SplashScreen(navController = navController)
        }
        composable(Routes.auth) {
            AuthScreen(viewModel = viewModel, navController = navController)
        }
        composable(Routes.home) {
            HomeScreen(viewModel = viewModel, navController = navController)
        }
        composable(Routes.Setting) {
            SettingsScreen(viewModel = viewModel, navController = navController)
        }
        composable("${Routes.chat}/{userId}") { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: ""
            ChatScreen(viewModel = viewModel, userId = userId, navController = navController)
        }
    }
}