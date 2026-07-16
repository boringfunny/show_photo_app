package com.example.showphotoapp

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.showphotoapp.data.MediaCacheDatabase
import com.example.showphotoapp.data.MediaScanner
import com.example.showphotoapp.data.SettingsRepository
import com.example.showphotoapp.ui.PhotoFrameApp
import com.example.showphotoapp.ui.PhotoFrameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PhotoFrameViewModel by viewModels {
        PhotoFrameViewModelFactory(application)
    }

    private val openFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            viewModel.setFolder(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()

        setContent {
            val state by viewModel.uiState.collectAsState()
            LaunchedEffect(state.isSleeping) {
                if (state.isSleeping) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
            PhotoFrameApp(
                state = state,
                onSelectFolder = { openFolderLauncher.launch(null) },
                onRescan = viewModel::scanFolder,
                onSettingsChange = viewModel::updateSettings,
                onNext = viewModel::next,
                onPrevious = viewModel::previous,
                onToggleFavorite = viewModel::toggleFavorite,
                onHideCurrent = viewModel::hideCurrent,
                onUserInteraction = viewModel::registerUserInteraction,
                onVideoEnded = viewModel::next
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

private class PhotoFrameViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PhotoFrameViewModel(
            application = application,
            settingsRepository = SettingsRepository(application),
            database = MediaCacheDatabase(application),
            scanner = MediaScanner(application)
        ) as T
    }
}
