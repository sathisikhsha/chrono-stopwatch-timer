package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CountdownState
import com.example.model.CountdownStatus
import com.example.model.TimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CountdownDial(
    state: CountdownState,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCompleted = state.status == CountdownStatus.COMPLETED
    val isRunning = state.status == CountdownStatus.RUNNING
    val isPaused = state.status == CountdownStatus.PAUSED
    val canEdit = !isRunning

    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(durationMillis = 80),
        label = "countdown_progress",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "completion_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val activeArcColor by animateColorAsState(
        targetValue = when (state.status) {
            CountdownStatus.COMPLETED -> MaterialTheme.colorScheme.error
            CountdownStatus.PAUSED -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.primary
        },
        label = "countdown_arc_color",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val majorTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
    val surfaceGlow = activeArcColor.copy(alpha = if (isCompleted) pulseAlpha * 0.35f else 0.14f)
    val dialDescription = stringResource(R.string.cd_timer_dial)

    Box(
        modifier = modifier
            .widthIn(max = 320.dp)
            .aspectRatio(1f)
            .semantics { contentDescription = dialDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minSide = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeWidth = minSide * 0.045f
            val outerRadius = (minSide / 2f) - strokeWidth * 1.4f
            val tickOuter = outerRadius - strokeWidth * 1.15f

            if (isRunning || isCompleted) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(surfaceGlow, Color.Transparent),
                        center = center,
                        radius = minSide * 0.52f,
                    ),
                    radius = minSide * 0.52f,
                    center = center,
                )
            }

            // 60 radial precision ticks inside track
            for (i in 0 until 60) {
                val angleRad = ((i * 6f) - 90f) * (PI / 180.0)
                val isMajor = i % 5 == 0
                val tickLength = if (isMajor) minSide * 0.038f else minSide * 0.018f
                val startR = tickOuter
                val endR = tickOuter - tickLength
                val start = Offset(
                    x = center.x + (startR * cos(angleRad)).toFloat(),
                    y = center.y + (startR * sin(angleRad)).toFloat(),
                )
                val end = Offset(
                    x = center.x + (endR * cos(angleRad)).toFloat(),
                    y = center.y + (endR * sin(angleRad)).toFloat(),
                )
                drawLine(
                    color = if (isMajor) majorTickColor else tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val arcSize = Size(outerRadius * 2f, outerRadius * 2f)

            // Base circular track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            // Active sweep arc
            val sweep = if (isCompleted) 360f else 360f * animatedProgress
            if (sweep > 0.5f) {
                drawArc(
                    color = if (isCompleted) activeArcColor.copy(alpha = pulseAlpha) else activeArcColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            // Terminal indicator dot
            if (!isCompleted && animatedProgress > 0.005f) {
                val tipAngleRad = ((-90f + sweep) * (PI / 180.0))
                val tipCenter = Offset(
                    x = center.x + (outerRadius * cos(tipAngleRad)).toFloat(),
                    y = center.y + (outerRadius * sin(tipAngleRad)).toFloat(),
                )
                drawCircle(
                    color = activeArcColor,
                    radius = strokeWidth * 0.72f,
                    center = tipCenter,
                )
            }
        }

        // Center readout and status pill
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(CircleShape)
                .then(
                    if (canEdit) {
                        Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true),
                                onClick = onEditClick,
                            )
                            .testTag("edit_time_button")
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            val statusLabel = when (state.status) {
                CountdownStatus.IDLE -> stringResource(R.string.label_ready)
                CountdownStatus.RUNNING -> stringResource(R.string.label_running)
                CountdownStatus.PAUSED -> stringResource(R.string.label_paused)
                CountdownStatus.COMPLETED -> stringResource(R.string.label_times_up)
            }
            val statusContainer = when (state.status) {
                CountdownStatus.COMPLETED -> MaterialTheme.colorScheme.errorContainer
                CountdownStatus.RUNNING -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val statusTextColor = when (state.status) {
                CountdownStatus.COMPLETED -> MaterialTheme.colorScheme.onErrorContainer
                CountdownStatus.RUNNING -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                color = statusContainer,
                shape = RoundedCornerShape(50),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = statusTextColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusTextColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val formatted = TimeFormatter.formatCountdown(state.remainingMillis)
            Text(
                text = formatted,
                style = if (formatted.length > 5) {
                    MaterialTheme.typography.displayMedium
                } else {
                    MaterialTheme.typography.displayLarge
                },
                color = if (isCompleted) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (canEdit) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.action_edit_duration),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.label_tap_to_set),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Text(
                    text = TimeFormatter.formatCountdown(state.initialDurationMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun StopwatchDial(
    elapsedMillis: Long,
    isRunning: Boolean,
    lapCount: Int,
    modifier: Modifier = Modifier,
) {
    val activeColor by animateColorAsState(
        targetValue = if (isRunning) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.primary
        },
        label = "stopwatch_arc_color",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val majorTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val dialDescription = stringResource(R.string.cd_stopwatch_dial)

    // Smooth 60-second revolution sweep
    val cycleFraction = ((elapsedMillis % 60_000L).toFloat() / 60_000f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .widthIn(max = 300.dp)
            .aspectRatio(1f)
            .semantics { contentDescription = dialDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minSide = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeWidth = minSide * 0.042f
            val outerRadius = (minSide / 2f) - strokeWidth * 1.4f
            val tickOuter = outerRadius - strokeWidth * 1.15f

            if (isRunning) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeColor.copy(alpha = 0.14f), Color.Transparent),
                        center = center,
                        radius = minSide * 0.5f,
                    ),
                    radius = minSide * 0.5f,
                    center = center,
                )
            }

            // 60 chronometer ticks
            for (i in 0 until 60) {
                val angleRad = ((i * 6f) - 90f) * (PI / 180.0)
                val isMajor = i % 5 == 0
                val tickLength = if (isMajor) minSide * 0.04f else minSide * 0.02f
                val start = Offset(
                    x = center.x + (tickOuter * cos(angleRad)).toFloat(),
                    y = center.y + (tickOuter * sin(angleRad)).toFloat(),
                )
                val end = Offset(
                    x = center.x + ((tickOuter - tickLength) * cos(angleRad)).toFloat(),
                    y = center.y + ((tickOuter - tickLength) * sin(angleRad)).toFloat(),
                )
                drawLine(
                    color = if (isMajor) majorTickColor else tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val arcSize = Size(outerRadius * 2f, outerRadius * 2f)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            val sweep = 360f * cycleFraction
            if (elapsedMillis > 0L) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = if (sweep < 1f) 2f else sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            // Sweeping second-hand marker dot
            val tipAngleRad = ((-90f + sweep) * (PI / 180.0))
            val tipCenter = Offset(
                x = center.x + (outerRadius * cos(tipAngleRad)).toFloat(),
                y = center.y + (outerRadius * sin(tipAngleRad)).toFloat(),
            )
            drawCircle(
                color = activeColor,
                radius = strokeWidth * 0.72f,
                center = tipCenter,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(20.dp),
        ) {
            Surface(
                color = if (isRunning) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = if (isRunning) {
                        stringResource(R.string.label_running)
                    } else if (elapsedMillis > 0L) {
                        stringResource(R.string.label_paused)
                    } else {
                        stringResource(R.string.label_ready)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isRunning) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val mainText = TimeFormatter.formatStopwatchMain(elapsedMillis)
            val centisText = TimeFormatter.formatStopwatchCentiseconds(elapsedMillis)

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = mainText,
                    style = if (mainText.length > 5) {
                        MaterialTheme.typography.displayMedium
                    } else {
                        MaterialTheme.typography.displayLarge
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = centisText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = activeColor,
                    modifier = Modifier.padding(bottom = 4.dp),
                    maxLines = 1,
                )
            }

            if (lapCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.label_lap_number, lapCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
