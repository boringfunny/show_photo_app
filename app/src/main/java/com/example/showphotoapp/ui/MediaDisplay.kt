package com.example.showphotoapp.ui

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.showphotoapp.data.FitMode
import com.example.showphotoapp.data.MediaEntry
import com.example.showphotoapp.data.MediaType
import com.example.showphotoapp.data.TransitionStyle
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import androidx.media3.common.MediaItem as ExoMediaItem

@Composable
fun MediaDisplay(
    state: PhotoFrameUiState,
    onVideoEnded: () -> Unit
) {
    val item = state.currentItem ?: return
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when (item.mediaType) {
            MediaType.Photo -> PhotoTransition(
                item = item,
                transitionStyle = state.settings.transitionStyle,
                fitMode = state.settings.fitMode
            )
            MediaType.Video -> VideoFrame(
                item = item,
                muted = state.settings.mutedVideo,
                fitMode = state.settings.fitMode,
                maxSeconds = state.settings.videoMaxSeconds,
                onEnded = onVideoEnded
            )
        }

        if (state.settings.dimOverlay > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = state.settings.dimOverlay))
            )
        }

        if (state.settings.showClock) {
            Text(
                text = state.now.format(DateTimeFormatter.ofPattern("HH:mm  yyyy-MM-dd")),
                color = Color.White.copy(alpha = 0.82f),
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
            )
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun PhotoTransition(
    item: MediaEntry,
    transitionStyle: TransitionStyle,
    fitMode: FitMode
) {
    val resolvedStyle = remember(item.uriString, transitionStyle) {
        if (transitionStyle == TransitionStyle.Random) {
            val styles = listOf(
                TransitionStyle.Fade,
                TransitionStyle.Slide,
                TransitionStyle.Zoom,
                TransitionStyle.Dissolve
            )
            styles[Math.floorMod(item.uriString.hashCode(), styles.size)]
        } else {
            transitionStyle
        }
    }
    AnimatedContent(
        targetState = item,
        transitionSpec = { transitionFor(resolvedStyle) },
        label = "photo-transition"
    ) { target ->
        Box(modifier = Modifier.fillMaxSize()) {
            PhotoImage(target, fitMode)
            if (resolvedStyle == TransitionStyle.Dissolve) {
                DissolveTexture(seed = target.uriString.hashCode())
            }
        }
    }
}

private fun transitionFor(style: TransitionStyle): ContentTransform {
    return when (style) {
        TransitionStyle.Slide -> (
            (slideInHorizontally(tween(900)) { it } + fadeIn(tween(900)))
                togetherWith (slideOutHorizontally(tween(900)) { -it / 3 } + fadeOut(tween(900)))
            )
        TransitionStyle.Zoom -> (
            (fadeIn(tween(950)) + scaleIn(tween(950), initialScale = 1.08f))
                togetherWith (fadeOut(tween(950)) + scaleOut(tween(950), targetScale = 0.96f))
            )
        TransitionStyle.Dissolve -> (
            fadeIn(tween(1200)) togetherWith fadeOut(tween(1200))
            )
        else -> (
            fadeIn(tween(850)) togetherWith fadeOut(tween(850))
            )
    }
}

@Composable
private fun PhotoImage(item: MediaEntry, fitMode: FitMode) {
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(Uri.parse(item.uriString))
            .crossfade(false)
            .build(),
        contentDescription = item.displayName,
        contentScale = if (fitMode == FitMode.Fill) ContentScale.Crop else ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun DissolveTexture(seed: Int) {
    var visible by remember(seed) { mutableStateOf(true) }
    LaunchedEffect(seed) {
        visible = true
        delay(700)
        visible = false
    }
    if (!visible) return
    Canvas(modifier = Modifier.fillMaxSize()) {
        val step = 42f
        val columns = (size.width / step).toInt() + 1
        val rows = (size.height / step).toInt() + 1
        for (x in 0..columns) {
            for (y in 0..rows) {
                val v = Math.floorMod((x * 73856093) xor (y * 19349663) xor seed, 100)
                if (v < 22) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.05f),
                        radius = 1.8f + (v % 4),
                        center = Offset(x * step, y * step)
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoFrame(
    item: MediaEntry,
    muted: Boolean,
    fitMode: FitMode,
    maxSeconds: Int,
    onEnded: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(item.uriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(ExoMediaItem.fromUri(Uri.parse(item.uriString)))
            repeatMode = Player.REPEAT_MODE_OFF
            volume = if (muted) 0f else 1f
            prepare()
            playWhenReady = true
        }
    }

    LaunchedEffect(player, muted) {
        player.volume = if (muted) 0f else 1f
    }

    LaunchedEffect(item.uriString, maxSeconds) {
        delay(maxSeconds * 1_000L)
        onEnded()
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    onEnded()
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    AndroidView(
        factory = {
            PlayerView(it).apply {
                useController = false
                resizeMode = if (fitMode == FitMode.Fill) {
                    androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                } else {
                    androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                this.player = player
            }
        },
        update = {
            it.player = player
            it.resizeMode = if (fitMode == FitMode.Fill) {
                androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            } else {
                androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
