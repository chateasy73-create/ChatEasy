package uk.ac.tees.mad.chateasy

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import uk.ac.tees.mad.chateasy.navigation.AppNav
import uk.ac.tees.mad.chateasy.ui.theme.ChatEasyTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import uk.ac.tees.mad.chateasy.ViewModel.AppViewModel
import uk.ac.tees.mad.chateasy.domain.RepoImpl

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Handle permission results if needed
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Check and request runtime permissions from MainActivity
        checkAndRequestPermissions()

        setContent {
            val repo = RepoImpl()
            val viewModel: AppViewModel = viewModel(factory = AppViewModel.Factory(repo))
            
            // All setup and initialization function calls orchestrated from MainActivity
            initializeViewModel(viewModel)

            ChatEasyTheme {
                AppNav(viewModel)
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.READ_CONTACTS)
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    private fun initializeViewModel(viewModel: AppViewModel) {
        // Explicit function call for initializing notification helper
        viewModel.initNotificationHelper(this)
    }
}
