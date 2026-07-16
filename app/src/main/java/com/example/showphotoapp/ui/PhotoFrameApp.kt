package com.example.showphotoapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.showphotoapp.data.AppSettings

@Composable
fun PhotoFrameApp(
    state: PhotoFrameUiState,
    onSelectFolder: () -> Unit,
    onRescan: () -> Unit,
    onSettingsChange: (AppSettings) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHideCurrent: () -> Unit,
    onUserInteraction: () -> Unit,
    onVideoEnded: () -> Unit
) {
    MaterialTheme(
        colorScheme = darkPhotoFrameColorScheme()
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            if (state.isSleeping) {
                SleepScreen(onWake = onUserInteraction)
            } else {
                var controlsVisible by remember { mutableStateOf(!state.hasFolder || state.queue.isEmpty()) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .clickable {
                            onUserInteraction()
                            controlsVisible = !controlsVisible
                        }
                ) {
                    if (state.currentItem == null) {
                        EmptyFrame(
                            statusMessage = state.statusMessage,
                            onSelectFolder = onSelectFolder,
                            onRescan = onRescan,
                            isScanning = state.isScanning,
                            hasFolder = state.hasFolder
                        )
                    } else {
                        MediaDisplay(
                            state = state,
                            onVideoEnded = onVideoEnded
                        )
                    }

                    if (controlsVisible) {
                        ControlOverlay(
                            state = state,
                            onSelectFolder = {
                                onUserInteraction()
                                onSelectFolder()
                            },
                            onRescan = {
                                onUserInteraction()
                                onRescan()
                            },
                            onSettingsChange = {
                                onUserInteraction()
                                onSettingsChange(it)
                            },
                            onNext = {
                                onUserInteraction()
                                onNext()
                            },
                            onPrevious = {
                                onUserInteraction()
                                onPrevious()
                            },
                            onToggleFavorite = {
                                onUserInteraction()
                                onToggleFavorite()
                            },
                            onHideCurrent = {
                                onUserInteraction()
                                onHideCurrent()
                            },
                            onUserInteraction = onUserInteraction,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}
