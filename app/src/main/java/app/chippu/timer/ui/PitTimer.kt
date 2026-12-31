package app.chippu.timer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.chippu.timer.data.MarkdownLogger
import app.chippu.timer.timer.TimerPhase
import app.chippu.timer.timer.TimerSnapshot
import kotlinx.coroutines.delay

object ChippuColors {
    val Navy = Color(0xFF0C123D)
    val BrownInk = Color(0xFF4C2D1D)
    val BubbleBg = Color(0xFFFDF9ED)
    val BubbleMuted = Color(0xFF6F5D50)
    val Coral = Color(0xFFFF9476)
    val Flesh = Color(0xFFFFF98A)
    val PitBrown = Color(0xFF57301F)
    val PitRim = Color(0xFF3D2317)
    val PitTan = Color(0xFFC38A42)
    val PitFlash = Color(0xFFD9A97A)
    val MinCream = Color(0xFFFFF6DC)
    val White = Color(0xFFFFFFFF)
    val BgCream = Color(0xFFFBF9F5)

    // Workspace palette matching Desktop workspace.css
    val WsBg = Color(0xFFFBF6EE)
    val WsSurface = Color(0xFFFFFDF9)
    val WsSurfaceAlt = Color(0xFFF5EDE1)
    val WsBorder = Color(0xFFE5D8C5)
    val WsInk = Color(0xFF3C2416)
    val WsMuted = Color(0xFF7E6858)
    val WsAccent = Color(0xFF52301E)
    val WsAccentSoft = Color(0xFFF3E4D1)
}

private val PitTextShadow = Shadow(
    color = Color(0xFF261209),
    offset = Offset(0f, 2f),
    blurRadius = 0f
)

private val HardNavyShadow = Shadow(
    color = ChippuColors.Navy,
    offset = Offset(2f, 2f),
    blurRadius = 0f
)

@Composable
fun PitTimer(
    snapshot: TimerSnapshot,
    minutesText: String,
    onMinutesChange: (String) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onAckAlarm: () -> Unit,
    onLog: () -> Unit,
    onSkip: () -> Unit,
    scale: Float = 1f,
    pitSize: Dp = (144f * scale).dp,
    previewOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    var flashOn by remember { mutableStateOf(false) }
    val fontScale = scale.coerceIn(0.84f, 1.25f)

    LaunchedEffect(snapshot.phase, previewOnly) {
        if (!previewOnly && snapshot.phase == TimerPhase.ALARM) {
            while (true) {
                flashOn = !flashOn
                delay(220L)
            }
        } else {
            flashOn = false
        }
    }

    Box(
        modifier = modifier.size(pitSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rimPx = (4.8f * scale).dp.toPx()
            drawCircle(color = ChippuColors.PitBrown)

            if (!previewOnly) {
                if (snapshot.phase == TimerPhase.ALARM) {
                    drawCircle(color = if (flashOn) ChippuColors.PitTan else ChippuColors.PitFlash)
                } else if (snapshot.progress > 0f) {
                    val sweep = (snapshot.progress * 360f).coerceIn(0f, 360f)
                    drawArc(
                        color = ChippuColors.PitTan,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = true
                    )
                }
            }

            drawCircle(
                color = ChippuColors.PitRim,
                radius = (size.minDimension - rimPx) / 2f,
                style = Stroke(width = rimPx)
            )
        }

        Column(
            modifier = Modifier
                .size(pitSize * 0.84f)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (if (previewOnly) TimerPhase.SETUP else snapshot.phase) {
                TimerPhase.SETUP -> {
                    if (previewOnly) {
                        Text(
                            text = minutesText.ifEmpty { "25" },
                            color = ChippuColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = (31f * fontScale).sp,
                            letterSpacing = (-0.5f).sp,
                            style = TextStyle(shadow = PitTextShadow)
                        )
                    } else {
                        BasicTextField(
                            value = minutesText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                onMinutesChange(digits)
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(ChippuColors.Flesh),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onStart() }),
                            textStyle = TextStyle(
                                color = ChippuColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = (31f * fontScale).sp,
                                textAlign = TextAlign.Center,
                                letterSpacing = (-0.5f).sp,
                                shadow = PitTextShadow
                            ),
                            modifier = Modifier.width((76f * scale).dp)
                        )
                    }

                    Text(
                        text = "MIN",
                        color = ChippuColors.MinCream,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (11f * fontScale).sp,
                        letterSpacing = 1.sp,
                        style = TextStyle(shadow = PitTextShadow)
                    )

                    Spacer(Modifier.height((5f * scale).dp))
                    Box(
                        modifier = Modifier
                            .width((66f * scale).dp)
                            .height(2.dp)
                            .background(ChippuColors.Coral)
                    )
                    Spacer(Modifier.height((5f * scale).dp))

                    val startModifier = if (previewOnly) {
                        Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    } else {
                        Modifier
                            .clickable(onClick = onStart)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    }
                    Text(
                        text = "START",
                        color = ChippuColors.Coral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (13.5f * fontScale).sp,
                        letterSpacing = 0.8.sp,
                        style = TextStyle(shadow = PitTextShadow),
                        modifier = startModifier
                    )
                }

                TimerPhase.TIMER -> {
                    Text(
                        text = MarkdownLogger.formatElapsed(snapshot.remainingSeconds),
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (26f * fontScale).sp,
                        letterSpacing = (-0.5f).sp,
                        style = TextStyle(shadow = PitTextShadow)
                    )
                    Spacer(Modifier.height((5f * scale).dp))
                    Box(
                        modifier = Modifier
                            .width((66f * scale).dp)
                            .height(2.dp)
                            .background(ChippuColors.Coral)
                    )
                    Spacer(Modifier.height((5f * scale).dp))
                    Text(
                        text = "STOP",
                        color = ChippuColors.Coral,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (11.5f * fontScale).sp,
                        letterSpacing = 0.8.sp,
                        style = TextStyle(shadow = PitTextShadow),
                        modifier = Modifier
                            .clickable(onClick = onStop)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                TimerPhase.ALARM -> {
                    Text(
                        text = "DONE!",
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (18f * fontScale).sp,
                        style = TextStyle(shadow = HardNavyShadow)
                    )
                    Text(
                        text = "00:00",
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (12f * fontScale).sp,
                        style = TextStyle(shadow = PitTextShadow)
                    )
                    Spacer(Modifier.height((5f * scale).dp))
                    PixelButton(label = "↵ OK", fill = ChippuColors.Flesh, onClick = onAckAlarm)
                }

                TimerPhase.LOG -> {
                    Text(
                        text = if (snapshot.outcomeCompleted) "COMPLETED" else "ABANDONED",
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (11.5f * fontScale).sp,
                        style = TextStyle(shadow = PitTextShadow)
                    )
                    Text(
                        text = "${snapshot.plannedMinutes}m · ${MarkdownLogger.formatElapsed(snapshot.elapsedSeconds)}",
                        color = ChippuColors.Flesh,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (9.5f * fontScale).sp,
                        style = TextStyle(shadow = PitTextShadow)
                    )
                    Text(
                        text = snapshot.task.ifEmpty { "(no label)" },
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = (9f * fontScale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = PitTextShadow)
                    )
                    Spacer(Modifier.height((5f * scale).dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        PixelButton(label = "LOG", fill = ChippuColors.Flesh, onClick = onLog)
                        PixelButton(label = "SKIP", fill = ChippuColors.White, onClick = onSkip)
                    }
                }
            }
        }
    }
}

@Composable
fun PixelButton(
    label: String,
    fill: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(modifier = modifier) {
        if (!pressed) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.dp, y = 2.dp)
                    .background(ChippuColors.Navy)
            )
        }
        Box(
            modifier = Modifier
                .offset(y = if (pressed) 1.dp else 0.dp)
                .background(fill)
                .border(2.dp, ChippuColors.Navy)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = ChippuColors.Navy,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = (-0.3).sp
            )
        }
    }
}
