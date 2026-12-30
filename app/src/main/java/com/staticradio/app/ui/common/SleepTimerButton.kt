package com.staticradio.app.ui.common

import com.staticradio.app.i18n.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.staticradio.app.StaticRadioApp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

private const val MAX_MINUTES = 24 * 60

/** Header button for the sleep timer; highlighted while a timer is running. */
@Composable
fun SleepTimerButton() {
    val app = LocalContext.current.applicationContext as StaticRadioApp
    val endAt by app.playbackRepository.sleepTimerEndAtMillis.collectAsState()
    var open by remember { mutableStateOf(false) }
    val active = endAt != null
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable { open = true }
            .semantics { contentDescription = tr("Sleep timer") },
        contentAlignment = Alignment.Center
    ) {
        SleepTimerIcon(if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
    }

    if (open) {
        SleepTimerDialog(
            endAt = endAt,
            onStart = { minutes ->
                app.radioController.startSleepTimer(TimeUnit.MINUTES.toMillis(minutes.toLong()))
                open = false
            },
            onCancelTimer = app.radioController::cancelSleepTimer,
            onDismiss = { open = false }
        )
    }
}

/** A crescent moon with a small "z". */
@Composable
private fun SleepTimerIcon(tint: Color) {
    Canvas(Modifier.size(24.dp)) {
        val s = size.minDimension
        val disc = Path().apply { addOval(Rect(Offset(s * 0.42f, s * 0.58f), s * 0.36f)) }
        val bite = Path().apply { addOval(Rect(Offset(s * 0.62f, s * 0.40f), s * 0.31f)) }
        drawPath(Path.combine(PathOperation.Difference, disc, bite), tint)

        val z = Path().apply {
            moveTo(s * 0.60f, s * 0.10f)
            lineTo(s * 0.90f, s * 0.10f)
            lineTo(s * 0.60f, s * 0.40f)
            lineTo(s * 0.90f, s * 0.40f)
        }
        drawPath(z, tint, style = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun SleepTimerDialog(
    endAt: Long?,
    onStart: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    var minutes by remember { mutableIntStateOf(30) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Sleep timer")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (endAt != null) {
                    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(endAt) {
                        while (true) {
                            now = System.currentTimeMillis()
                            delay(1000)
                        }
                    }
                    val left = TimeUnit.MILLISECONDS.toSeconds((endAt - now).coerceAtLeast(0))
                    Text(tr("Playback stops in"), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "%d:%02d:%02d".format(left / 3600, left / 60 % 60, left % 60),
                        style = MaterialTheme.typography.headlineMedium
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60).forEach { preset ->
                            OutlinedButton(onClick = { minutes = preset }) { Text("${preset}m") }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = { minutes = (minutes - 5).coerceAtLeast(5) }) { Text("-") }
                        Text(
                            "%d:%02d".format(minutes / 60, minutes % 60),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        OutlinedButton(onClick = { minutes = (minutes + 5).coerceAtMost(MAX_MINUTES) }) { Text("+") }
                    }
                }
            }
        },
        confirmButton = {
            if (endAt != null) {
                TextButton(onClick = onCancelTimer) { Text(tr("Stop timer")) }
            } else {
                TextButton(onClick = { onStart(minutes) }) { Text(tr("Start")) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Close")) } }
    )
}
