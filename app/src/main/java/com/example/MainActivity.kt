package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.camera.ui.screens.CameraScreen
import com.example.camera.ui.screens.GalleryPreviewScreen
import com.example.camera.ui.screens.SettingsScreen
import com.example.camera.viewmodel.OpenCameraViewModel
import com.example.ui.theme.OpenCameraTheme

private const val ROUTE_CAMERA = "camera"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_GALLERY = "gallery"

class MainActivity : ComponentActivity() {

    private val viewModel: OpenCameraViewModel by viewModels()
    private var currentRoute: String = ROUTE_CAMERA

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val settings by viewModel.settingsState.collectAsStateWithLifecycle()
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()

            LaunchedEffect(backStackEntry) {
                currentRoute = backStackEntry?.destination?.route ?: ROUTE_CAMERA
            }

            OpenCameraTheme(
                themeStyle = settings.themeStyle,
                forceDarkSurface = true,
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_CAMERA,
                ) {
                    composable(ROUTE_CAMERA) {
                        CameraScreen(
                            uiState = uiState,
                            settings = settings,
                            viewModel = viewModel,
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                            onOpenGallery = { navController.navigate(ROUTE_GALLERY) },
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            capabilities = uiState.capabilities,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(ROUTE_GALLERY) {
                        GalleryPreviewScreen(
                            recentItems = uiState.recentItems,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val isVolumeKey = keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP
        if (isVolumeKey &&
            currentRoute == ROUTE_CAMERA &&
            (event?.repeatCount ?: 0) == 0 &&
            viewModel.settingsState.value.volumeKeysShutter
        ) {
            return viewModel.handleVolumeKey(isVolumeUp = keyCode == KeyEvent.KEYCODE_VOLUME_UP)
        }
        return super.onKeyDown(keyCode, event)
    }
}
