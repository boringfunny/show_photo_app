package com.example.showphotoapp.ui

import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.showphotoapp.data.AppSettings
import com.example.showphotoapp.data.FitMode
import com.example.showphotoapp.data.TransitionStyle
import java.time.LocalTime

@Composable
fun ControlOverlay(
    state: PhotoFrameUiState,
    onSelectFolder: () -> Unit,
    onRescan: () -> Unit,
    onSettingsChange: (AppSettings) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHideCurrent: () -> Unit,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ElevatedButton(onClick = onPrevious) { Text("上一张") }
            ElevatedButton(onClick = onNext) { Text("下一张") }
            ElevatedButton(onClick = onToggleFavorite, enabled = state.currentItem != null) {
                Text(if (state.currentItem?.favorite == true) "取消收藏" else "收藏")
            }
            OutlinedButton(onClick = onHideCurrent, enabled = state.currentItem != null) {
                Text("隐藏")
            }
        }

        SettingsSheet(
            state = state,
            onSelectFolder = onSelectFolder,
            onRescan = onRescan,
            onSettingsChange = onSettingsChange,
            onUserInteraction = onUserInteraction
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsSheet(
    state: PhotoFrameUiState,
    onSelectFolder: () -> Unit,
    onRescan: () -> Unit,
    onSettingsChange: (AppSettings) -> Unit,
    onUserInteraction: () -> Unit
) {
    val settings = state.settings
    Column(
        modifier = Modifier
            .width(360.dp)
            .background(Color(0xE615191D), RoundedCornerShape(8.dp))
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("电子相册", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        state.statusMessage?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSelectFolder) { Text("选择文件夹") }
            OutlinedButton(onClick = onRescan, enabled = state.hasFolder && !state.isScanning) {
                Text(if (state.isScanning) "扫描中" else "重新扫描")
            }
        }

        LabeledSwitch(
            label = "随机播放",
            checked = settings.shuffle,
            onCheckedChange = {
                onUserInteraction()
                onSettingsChange(settings.copy(shuffle = it))
            }
        )

        Text("轮播间隔：${settings.intervalSeconds} 秒")
        Slider(
            value = settings.intervalSeconds.toFloat(),
            onValueChange = {
                onUserInteraction()
                onSettingsChange(settings.copy(intervalSeconds = it.toInt()))
            },
            valueRange = 5f..300f,
            steps = 58
        )

        Text("过渡效果")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TransitionStyle.entries.forEach { style ->
                FilterChip(
                    selected = settings.transitionStyle == style,
                    onClick = {
                        onUserInteraction()
                        onSettingsChange(settings.copy(transitionStyle = style))
                    },
                    label = { Text(style.label()) }
                )
            }
        }

        Text("画面适配")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.fitMode == mode,
                    onClick = {
                        onUserInteraction()
                        onSettingsChange(settings.copy(fitMode = mode))
                    },
                    label = { Text(if (mode == FitMode.Fill) "填满" else "完整") }
                )
            }
        }

        LabeledSwitch(
            label = "显示时间",
            checked = settings.showClock,
            onCheckedChange = {
                onUserInteraction()
                onSettingsChange(settings.copy(showClock = it))
            }
        )

        LabeledSwitch(
            label = "视频静音",
            checked = settings.mutedVideo,
            onCheckedChange = {
                onUserInteraction()
                onSettingsChange(settings.copy(mutedVideo = it))
            }
        )

        Text("视频最长播放：${settings.videoMaxSeconds} 秒")
        Slider(
            value = settings.videoMaxSeconds.toFloat(),
            onValueChange = {
                onUserInteraction()
                onSettingsChange(settings.copy(videoMaxSeconds = it.toInt()))
            },
            valueRange = 5f..600f
        )

        Text("暗化遮罩：${(settings.dimOverlay * 100).toInt()}%")
        Slider(
            value = settings.dimOverlay,
            onValueChange = {
                onUserInteraction()
                onSettingsChange(settings.copy(dimOverlay = it))
            },
            valueRange = 0f..0.85f
        )

        SleepControls(
            settings = settings,
            onSettingsChange = onSettingsChange,
            onUserInteraction = onUserInteraction
        )

        if (state.warnings.isNotEmpty()) {
            Text("扫描提示", style = MaterialTheme.typography.titleSmall)
            state.warnings.take(5).forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SleepControls(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onUserInteraction: () -> Unit
) {
    var draftEnabled by remember(settings.sleepEnabled, settings.sleepStart, settings.sleepEnd) {
        mutableStateOf(settings.sleepEnabled)
    }
    var draftStart by remember(settings.sleepEnabled, settings.sleepStart, settings.sleepEnd) {
        mutableStateOf(settings.sleepStart)
    }
    var draftEnd by remember(settings.sleepEnabled, settings.sleepStart, settings.sleepEnd) {
        mutableStateOf(settings.sleepEnd)
    }
    val hasChanges = draftEnabled != settings.sleepEnabled ||
        draftStart != settings.sleepStart ||
        draftEnd != settings.sleepEnd

    LabeledSwitch(
        label = "休眠黑屏",
        checked = draftEnabled,
        onCheckedChange = {
            onUserInteraction()
            draftEnabled = it
        }
    )
    Text("休眠时间")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TimeWheelPicker(
            label = "开始",
            time = draftStart,
            onTimeChange = {
                onUserInteraction()
                draftStart = it
            },
            modifier = Modifier.weight(1f)
        )
        TimeWheelPicker(
            label = "结束",
            time = draftEnd,
            onTimeChange = {
                onUserInteraction()
                draftEnd = it
            },
            modifier = Modifier.weight(1f)
        )
    }
    Button(
        onClick = {
            onUserInteraction()
            onSettingsChange(
                settings.copy(
                    sleepEnabled = draftEnabled,
                    sleepStart = draftStart,
                    sleepEnd = draftEnd
                )
            )
        },
        enabled = hasChanges,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("确认休眠时间")
    }
}

@Composable
private fun TimeWheelPicker(
    label: String,
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberWheel(
                value = time.hour,
                min = 0,
                max = 23,
                onValueChange = { onTimeChange(time.withHour(it)) },
                modifier = Modifier.weight(1f)
            )
            Text(":", style = MaterialTheme.typography.titleMedium)
            NumberWheel(
                value = time.minute,
                min = 0,
                max = 59,
                onValueChange = { onTimeChange(time.withMinute(it)) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NumberWheel(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier.height(116.dp),
        factory = { context ->
            NumberPicker(context).apply {
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                wrapSelectorWheel = true
                setFormatter { number -> "%02d".format(number) }
                minValue = min
                maxValue = max
                this.value = value.coerceIn(min, max)
                setOnValueChangedListener { _, _, newValue -> onValueChange(newValue) }
            }
        },
        update = { picker ->
            picker.setOnValueChangedListener(null)
            picker.minValue = min
            picker.maxValue = max
            picker.wrapSelectorWheel = true
            picker.setFormatter { number -> "%02d".format(number) }
            picker.value = value.coerceIn(min, max)
            picker.setOnValueChangedListener { _, _, newValue -> onValueChange(newValue) }
        }
    )
}

@Composable
private fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun EmptyFrame(
    statusMessage: String?,
    onSelectFolder: () -> Unit,
    onRescan: () -> Unit,
    isScanning: Boolean,
    hasFolder: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.height(120.dp))
        Text("电子相册", style = MaterialTheme.typography.headlineLarge, color = Color.White)
        Spacer(Modifier.height(12.dp))
        Text(
            statusMessage ?: "请选择照片/视频文件夹",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onSelectFolder) { Text("选择文件夹") }
            OutlinedButton(onClick = onRescan, enabled = hasFolder && !isScanning) {
                Text(if (isScanning) "扫描中" else "扫描")
            }
        }
    }
}

@Composable
fun SleepScreen(onWake: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onWake() }
    )
}

private fun TransitionStyle.label(): String {
    return when (this) {
        TransitionStyle.Random -> "随机"
        TransitionStyle.Fade -> "淡化"
        TransitionStyle.Slide -> "横切"
        TransitionStyle.Zoom -> "渐变缩放"
        TransitionStyle.Dissolve -> "溶解"
    }
}
