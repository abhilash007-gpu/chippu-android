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
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.chippu.timer.data.MarkdownLogger
import app.chippu.timer.timer.TimerPhase
import app.chippu.timer.timer.TimerSnapshot
import kotlinx.coroutines.delay

object ChippuColors {
    val Navy = Color(0xFF0C123D)
    val Flesh = Color(0xFFFFF98A)
    val PitBrown = Color(0xFF57301F)
    val PitTan = Color(0xFFC38A42)
    val PitFlash = Color(0xFFD9A97A)
    val White = Color(0xFFFFFFFF)
    val BgCream = Color(0xFFFBF9F5)
}

private val HardShadow = Shadow(
    color = ChippuColors.Navy,
    offset = Offset(2f, 2f),
    blurRadius = 0f
)

private val SmallShadow = Shadow(
    color = ChippuColors.Navy,
    offset = Offset(1.5f, 1.5f),
    blurRadius = 0f
)

@Composable
fun PitTimer(
    snapshot: TimerSnapshot,
    minutesText: String,
    taskText: String,
    onMinutesChange: (String) -> Unit,
    onTaskChange: (String) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onAckAlarm: () -> Unit,
    onLog: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var flashOn by remember { mutableStateOf(false) }

    LaunchedEffect(snapshot.phase) {
        if (snapshot.phase == TimerPhase.ALARM) {
            while (true) {
                flashOn = !flashOn
                delay(220L)
            }
        } else {
            flashOn = false
        }
    }

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        // Circular pit + clockwise elapsed wedge + alarm flash + navy rim
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rimPx = 5.dp.toPx()
            drawCircle(color = ChippuColors.PitBrown)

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

            drawCircle(
                color = ChippuColors.Navy,
                radius = (size.minDimension - rimPx) / 2f,
                style = Stroke(width = rimPx)
            )
        }

        Column(
            modifier = Modifier
                .size(118.dp)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (snapshot.phase) {
                TimerPhase.SETUP -> {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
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
                                imeAction = ImeAction.Next
                            ),
                            textStyle = TextStyle(
                                color = ChippuColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                textAlign = TextAlign.Center,
                                letterSpacing = (-1).sp,
                                shadow = HardShadow
                            ),
                            modifier = Modifier.width(54.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "MIN",
                            color = ChippuColors.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                            style = TextStyle(shadow = SmallShadow)
                        )
                    }

                    Spacer(Modifier.height(3.dp))

                    Box(
                        modifier = Modifier
                            .width(102.dp)
                            .background(Color(0x470C123D))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (taskText.isEmpty()) {
                            Text(
                                text = "(task)",
                                color = Color(0xCCFFF98A),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                        BasicTextField(
                            value = taskText,
                            onValueChange = { onTaskChange(it.take(24)) },
                            singleLine = true,
                            cursorBrush = SolidColor(ChippuColors.Flesh),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onStart() }),
                            textStyle = TextStyle(
                                color = ChippuColors.White,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                shadow = SmallShadow
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(102.dp)
                            .height(2.dp)
                            .background(ChippuColors.Flesh)
                    )

                    Spacer(Modifier.height(6.dp))
                    PixelButton(label = "↵ START", fill = ChippuColors.Flesh, onClick = onStart)
                }

                TimerPhase.TIMER -> {
                    if (snapshot.task.isNotEmpty()) {
                        Text(
                            text = snapshot.task.uppercase(),
                            color = ChippuColors.Flesh,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = SmallShadow)
                        )
                    }
                    Text(
                        text = MarkdownLogger.formatElapsed(snapshot.remainingSeconds),
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        letterSpacing = (-1).sp,
                        style = TextStyle(shadow = HardShadow)
                    )
                    Spacer(Modifier.height(4.dp))
                    PixelButton(label = "STOP", fill = ChippuColors.White, onClick = onStop)
                }

                TimerPhase.ALARM -> {
                    Text(
                        text = "DONE!",
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        style = TextStyle(shadow = HardShadow)
                    )
                    Text(
                        text = "00:00",
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        style = TextStyle(shadow = SmallShadow)
                    )
                    Spacer(Modifier.height(5.dp))
                    PixelButton(label = "OK", fill = ChippuColors.Flesh, onClick = onAckAlarm)
                }

                TimerPhase.LOG -> {
                    Text(
                        text = if (snapshot.outcomeCompleted) "COMPLETED" else "ABANDONED",
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        style = TextStyle(shadow = SmallShadow)
                    )
                    Text(
                        text = "${snapshot.plannedMinutes}m · ${MarkdownLogger.formatElapsed(snapshot.elapsedSeconds)}",
                        color = ChippuColors.Flesh,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        style = TextStyle(shadow = SmallShadow)
                    )
                    Text(
                        text = snapshot.task.ifEmpty { "(no label)" },
                        color = ChippuColors.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = SmallShadow)
                    )
                    Spacer(Modifier.height(5.dp))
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
