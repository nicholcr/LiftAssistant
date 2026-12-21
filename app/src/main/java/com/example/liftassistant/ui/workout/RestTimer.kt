package com.example.liftassistant.ui.workout

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.liftassistant.LiftAssistantApplication
import com.example.liftassistant.R
import com.example.liftassistant.ui.theme.Spacing
import com.example.liftassistant.domain.timer.RestTimerMath
import com.example.liftassistant.timer.RestTimer
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The rest timer button (§6.3): tap to start or cancel, long-press to set the duration on a
 * radial dial. The timer itself runs app-wide (see [RestTimer]), so it keeps going, with a
 * notification, when this screen or the app is left.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RestTimerButton(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val timer = remember { (context.applicationContext as LiftAssistantApplication).container.restTimer }
    val state by timer.state.collectAsState()
    var showDial by remember { mutableStateOf(false) }
    var askedForNotifications by remember { mutableStateOf(false) }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { timer.start() }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.endAtMillis) {
        timer.checkFinished()
        while (state.isRunning) {
            now = System.currentTimeMillis()
            delay(250L)
            timer.checkFinished()
        }
    }
    val remaining = state.endAtMillis?.let { RestTimerMath.remainingSeconds(it, now) } ?: 0
    val label = RestTimerMath.format(if (state.isRunning) remaining else state.durationSeconds)
    val description = if (state.isRunning) {
        stringResource(R.string.timer_cancel_description, label)
    } else {
        stringResource(R.string.timer_start_description, label)
    }

    fun start() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission && !askedForNotifications) {
            askedForNotifications = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            timer.start()
        }
    }

    RestTimerButtonContent(
        isRunning = state.isRunning,
        label = label,
        progress = remaining.toFloat() / state.durationSeconds.coerceAtLeast(remaining).coerceAtLeast(1).toFloat(),
        description = description,
        onClick = { if (state.isRunning) timer.cancel() else start() },
        onLongClick = { showDial = true },
        modifier = modifier
    )

    if (showDial) {
        RestTimerDialDialog(
            initialSeconds = state.durationSeconds,
            onDone = { seconds ->
                timer.setDuration(seconds)
                showDial = false
            },
            onDismiss = { showDial = false }
        )
    }
}

/**
 * The timer as a pill in the workout's bottom bar: the timer icon and the duration when idle;
 * while running, a shrinking ring and the time left on the primary container.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RestTimerButtonContent(
    isRunning: Boolean,
    label: String,
    progress: Float,
    description: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = if (isRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (isRunning) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        modifier = modifier
            .height(Spacing.minTouchTarget)
            .clip(CircleShape)
            .background(container)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(start = 12.dp, end = Spacing.medium)
    ) {
        if (isRunning) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(22.dp),
                color = content,
                strokeWidth = 3.dp,
                trackColor = content.copy(alpha = 0.24f),
                strokeCap = ProgressIndicatorDefaults.CircularDeterminateStrokeCap
            )
        } else {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = content
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = content
        )
    }
}

/**
 * The radial dial (§6.3): one turn is a minute, clockwise adds time. A light tick every 5 seconds
 * and a stronger one at each minute. Tapping the minutes lets them be typed.
 */
@Composable
private fun RestTimerDialDialog(
    initialSeconds: Int,
    onDone: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val dial = remember { RestTimerMath.Dial(initialSeconds) }
    var seconds by remember { mutableIntStateOf(dial.seconds) }
    /** Minutes being typed in the centre, or null when not typing. */
    var minutesText by remember { mutableStateOf<String?>(null) }
    val view = LocalView.current

    fun update(newSeconds: Int) {
        haptic(view, RestTimerMath.hapticFor(seconds, newSeconds))
        seconds = newSeconds
    }

    /** Applies typed minutes, so Done or a turn of the dial never drops them. */
    fun applyTypedMinutes() {
        minutesText?.let { update(dial.setMinutes(it.toIntOrNull() ?: 0)) }
        minutesText = null
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier.padding(Spacing.medium),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.small)
            ) {
                Text(stringResource(R.string.timer_dial_title), style = MaterialTheme.typography.titleLarge)
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
                    DialFace(
                        seconds = seconds,
                        onTurn = { from, to ->
                            applyTypedMinutes()
                            update(dial.turn(from, to))
                        },
                        modifier = Modifier.size(260.dp)
                    )
                    val typed = minutesText
                    if (typed != null) {
                        MinutesField(
                            text = typed,
                            onTextChange = { minutesText = it },
                            onDone = ::applyTypedMinutes
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${seconds / 60}",
                                style = MaterialTheme.typography.displayMedium,
                                modifier = Modifier.clickable { minutesText = (seconds / 60).toString() }
                            )
                            Text(
                                text = ":%02d".format(seconds % 60),
                                style = MaterialTheme.typography.displayMedium
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.timer_dial_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = {
                        applyTypedMinutes()
                        onDone(dial.seconds)
                    }) { Text(stringResource(R.string.done)) }
                }
            }
        }
    }
}

@Composable
private fun DialFace(
    seconds: Int,
    onTurn: (fromDegrees: Float, toDegrees: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.outline
    val activeColor = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier.pointerInput(Unit) {
            var last = 0f
            fun angleOf(position: Offset): Float {
                val dx = position.x - size.width / 2f
                val dy = position.y - size.height / 2f
                // 0° at the top, growing clockwise.
                return Math.toDegrees(atan2(dx.toDouble(), -dy.toDouble())).toFloat()
            }
            detectDragGestures(
                onDragStart = { last = angleOf(it) },
                onDrag = { change, _ ->
                    change.consume()
                    val angle = angleOf(change.position)
                    onTurn(last, angle)
                    last = angle
                }
            )
        }
    ) {
        val radius = min(size.width, size.height) / 2f - 16.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val stroke = 10.dp.toPx()
        drawCircle(trackColor, radius, center, style = Stroke(stroke))
        for (i in 0 until 60) {
            val angle = Math.toRadians(i * 6.0)
            val outer = radius - stroke
            val inner = outer - if (i % 5 == 0) 12.dp.toPx() else 5.dp.toPx()
            drawLine(
                color = tickColor,
                start = center + Offset((sin(angle) * inner).toFloat(), (-cos(angle) * inner).toFloat()),
                end = center + Offset((sin(angle) * outer).toFloat(), (-cos(angle) * outer).toFloat()),
                strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.dp.toPx()
            )
        }
        val sweep = (seconds % 60) * RestTimerMath.DEGREES_PER_SECOND
        drawArc(
            color = activeColor,
            startAngle = -90f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = center - Offset(radius, radius),
            size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
        val knobAngle = Math.toRadians(sweep.toDouble())
        drawCircle(
            color = activeColor,
            radius = 14.dp.toPx(),
            center = center + Offset((sin(knobAngle) * radius).toFloat(), (-cos(knobAngle) * radius).toFloat())
        )
    }
}

@Composable
private fun MinutesField(text: String, onTextChange: (String) -> Unit, onDone: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value = text,
        onValueChange = { new -> if (new.length <= 2 && new.all(Char::isDigit)) onTextChange(new) },
        label = { Text(stringResource(R.string.timer_minutes)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .width(120.dp)
            .focusRequester(focus)
    )
}

private fun haptic(view: View, kind: RestTimerMath.Haptic) {
    when (kind) {
        RestTimerMath.Haptic.NONE -> Unit
        RestTimerMath.Haptic.TICK -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        RestTimerMath.Haptic.MINUTE -> view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.LONG_PRESS
        )
    }
}
