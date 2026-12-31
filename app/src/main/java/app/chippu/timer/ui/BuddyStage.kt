package app.chippu.timer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.chippu.timer.timer.TimerPhase
import app.chippu.timer.timer.TimerSnapshot

@Composable
fun FocusSpeechBubble(
    editable: Boolean,
    visible: Boolean,
    taskText: String,
    displayTask: String,
    onTaskChange: (String) -> Unit,
    onSubmit: () -> Unit,
    scale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val uiScale = scale.coerceIn(0.82f, 1.25f)
    val bubbleWidth = (224f * uiScale).dp
    val bubbleHeight = (40f * uiScale).dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.alpha(if (visible) 1f else 0f)
    ) {
        Box {
            // Hard pixel drop shadow
            Box(
                modifier = Modifier
                    .width(bubbleWidth)
                    .height(bubbleHeight)
                    .offset(x = 3.dp, y = 3.dp)
                    .background(ChippuColors.BrownInk)
            )

            Box(
                modifier = Modifier
                    .width(bubbleWidth)
                    .height(bubbleHeight)
                    .background(ChippuColors.BubbleBg)
                    .border(2.dp, ChippuColors.BrownInk)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (editable && visible) {
                    if (taskText.isEmpty()) {
                        Text(
                            text = "Name your focus",
                            color = ChippuColors.BubbleMuted.copy(alpha = 0.92f),
                            fontSize = (13f * uiScale).sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = taskText,
                        onValueChange = { onTaskChange(it.take(24)) },
                        singleLine = true,
                        cursorBrush = SolidColor(Color(0xFFD86F58)),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                        textStyle = TextStyle(
                            color = ChippuColors.BrownInk,
                            fontSize = (13f * uiScale).sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = displayTask.ifEmpty { "Name your focus" },
                        color = if (displayTask.isEmpty()) ChippuColors.BubbleMuted else ChippuColors.BrownInk,
                        fontSize = (12.5f * uiScale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Downward speech pointer overlapping bottom border by 2dp
        Canvas(
            modifier = Modifier
                .offset(y = (-2).dp)
                .size(width = 16.dp, height = 10.dp)
        ) {
            val fillPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = fillPath, color = ChippuColors.BubbleBg)

            val strokePath = Path().apply {
                moveTo(1.dp.toPx(), 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width - 1.dp.toPx(), 0f)
            }
            drawPath(
                path = strokePath,
                color = ChippuColors.BrownInk,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Square,
                    join = StrokeJoin.Miter
                )
            )
        }
    }
}

@Composable
fun BuddyStage(
    buddy: BuddyItem,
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
    scale: Float = 1f,
    blinkNonce: Int = 0,
    previewOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val stageWidth = (280f * scale).dp
    val stageHeight = (332.5f * scale).dp
    val buddy240Height = (300f * scale).dp
    val buddy240TopOffset = (16.25f * scale).dp
    val pitSize = (142.5f * scale).dp
    val pitOffsetX = (66.25f * scale).dp
    val pitOffsetY = (182.5f * scale).dp

    val bubbleVisible = when {
        previewOnly -> true
        snapshot.phase == TimerPhase.SETUP -> true
        snapshot.phase == TimerPhase.TIMER -> snapshot.task.isNotEmpty()
        else -> false
    }
    val bubbleEditable = !previewOnly && snapshot.phase == TimerPhase.SETUP
    val bubbleDisplayText = when {
        previewOnly -> taskText.ifBlank { "Name your focus" }
        snapshot.phase == TimerPhase.TIMER -> snapshot.task.uppercase()
        else -> ""
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        FocusSpeechBubble(
            editable = bubbleEditable,
            visible = bubbleVisible,
            taskText = taskText,
            displayTask = bubbleDisplayText,
            onTaskChange = onTaskChange,
            onSubmit = onStart,
            scale = scale
        )

        Spacer(Modifier.height((6f * scale).dp))

        Box(modifier = Modifier.size(stageWidth, stageHeight)) {
            if (buddy.drawableRes == null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PixelAvocado(modifier = Modifier.fillMaxSize())
                    EyeBlinkOverlay(
                        avatarId = buddy.id,
                        blinkNonce = blinkNonce,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .offset(y = buddy240TopOffset)
                        .size(stageWidth, buddy240Height)
                ) {
                    Image(
                        bitmap = ImageBitmap.imageResource(buddy.drawableRes),
                        contentDescription = buddy.label,
                        filterQuality = FilterQuality.None,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    EyeBlinkOverlay(
                        avatarId = buddy.id,
                        blinkNonce = blinkNonce,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            PitTimer(
                snapshot = snapshot,
                minutesText = minutesText,
                onMinutesChange = onMinutesChange,
                onStart = onStart,
                onStop = onStop,
                onAckAlarm = onAckAlarm,
                onLog = onLog,
                onSkip = onSkip,
                scale = scale,
                pitSize = pitSize,
                previewOnly = previewOnly,
                modifier = Modifier.offset(x = pitOffsetX, y = pitOffsetY)
            )
        }
    }
}
