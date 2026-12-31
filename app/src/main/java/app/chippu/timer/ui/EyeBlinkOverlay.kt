package app.chippu.timer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

private data class EyeBox(val x: Int, val y: Int, val w: Int, val h: Int)

private data class EyeSpec(
    val w: Int,
    val h: Int,
    val face: Color,
    val l: EyeBox,
    val r: EyeBox,
    val lSplit: Color? = null,
    val rFace: Color? = null,
    val lLine: Color = Color(0xFF2D1914),
    val rLine: Color = Color(0xFF2D1914)
)

private val EYE_SPECS: Map<String, EyeSpec> = mapOf(
    // PixelAvocado 32x38 canvas mapped to 224x266
    "avocado" to EyeSpec(
        w = 224,
        h = 266,
        face = Color(0xFFFFF98A),
        l = EyeBox(70, 91, 28, 21),
        r = EyeBox(126, 91, 28, 21),
        lLine = Color(0xFF0C123D),
        rLine = Color(0xFF0C123D)
    ),
    "bee" to EyeSpec(224, 240, Color(0xFFFBCD55), EyeBox(71, 91, 20, 20), EyeBox(133, 91, 20, 20)),
    "burger" to EyeSpec(224, 240, Color(0xFFF4A558), EyeBox(69, 69, 24, 28), EyeBox(131, 69, 24, 28)),
    "cactus" to EyeSpec(224, 240, Color(0xFF80AB52), EyeBox(73, 81, 21, 21), EyeBox(130, 81, 21, 21)),
    "calico_cat" to EyeSpec(
        w = 224,
        h = 240,
        face = Color(0xFFF5A552),
        l = EyeBox(63, 72, 24, 26),
        r = EyeBox(121, 71, 29, 28),
        lSplit = Color(0xFFFEF4E4),
        rFace = Color(0xFF35343C),
        rLine = Color(0xFFFEF4E4)
    ),
    "carrot" to EyeSpec(224, 240, Color(0xFFFE8A27), EyeBox(79, 119, 17, 19), EyeBox(127, 119, 17, 19)),
    "chick" to EyeSpec(224, 240, Color(0xFFFCE460), EyeBox(68, 84, 25, 25), EyeBox(130, 84, 25, 25)),
    "cow" to EyeSpec(224, 240, Color(0xFFFFFFFF), EyeBox(66, 75, 21, 20), EyeBox(137, 75, 21, 20)),
    "cupcake" to EyeSpec(224, 240, Color(0xFFA96241), EyeBox(77, 148, 22, 18), EyeBox(124, 148, 22, 18)),
    "dino_egg" to EyeSpec(224, 240, Color(0xFFFBF6E3), EyeBox(61, 70, 31, 40), EyeBox(123, 70, 31, 40)),
    "flame" to EyeSpec(224, 240, Color(0xFFFCC64A), EyeBox(73, 136, 20, 20), EyeBox(132, 136, 19, 20)),
    "frog" to EyeSpec(224, 240, Color(0xFF91C860), EyeBox(52, 52, 28, 20), EyeBox(144, 52, 28, 20)),
    "ghost" to EyeSpec(224, 240, Color(0xFFF7FCFF), EyeBox(58, 61, 31, 41), EyeBox(128, 61, 31, 41)),
    "hamster" to EyeSpec(224, 240, Color(0xFFF4BE6A), EyeBox(69, 61, 26, 28), EyeBox(130, 61, 26, 28)),
    "koala" to EyeSpec(224, 240, Color(0xFFA49DA4), EyeBox(69, 85, 16, 22), EyeBox(136, 85, 16, 22)),
    "lamb" to EyeSpec(224, 240, Color(0xFFFDEBD9), EyeBox(78, 78, 19, 21), EyeBox(126, 78, 19, 21)),
    "octopus" to EyeSpec(224, 240, Color(0xFF78D8F8), EyeBox(59, 83, 30, 35), EyeBox(135, 83, 30, 35)),
    "owl" to EyeSpec(224, 240, Color(0xFFF9E5C0), EyeBox(65, 67, 27, 23), EyeBox(128, 67, 27, 27)),
    "panda" to EyeSpec(
        w = 224,
        h = 240,
        face = Color(0xFF35343C),
        l = EyeBox(70, 67, 21, 20),
        r = EyeBox(133, 67, 21, 20),
        lLine = Color(0xFFF2F2F6),
        rLine = Color(0xFFF2F2F6)
    ),
    "shiba" to EyeSpec(224, 240, Color(0xFFFAA447), EyeBox(84, 74, 22, 25), EyeBox(146, 74, 22, 24)),
    "sprout" to EyeSpec(224, 240, Color(0xFFC56742), EyeBox(72, 143, 25, 22), EyeBox(125, 143, 25, 22)),
    "strawberry" to EyeSpec(224, 240, Color(0xFFF1544B), EyeBox(76, 113, 18, 21), EyeBox(130, 113, 18, 21))
)

@Composable
fun EyeBlinkOverlay(
    avatarId: String,
    blinkNonce: Int = 0,
    modifier: Modifier = Modifier
) {
    val spec = EYE_SPECS[avatarId] ?: return
    var isBlinking by remember(avatarId) { mutableStateOf(false) }

    LaunchedEffect(avatarId) {
        isBlinking = false
        while (true) {
            delay(Random.nextLong(2600L, 5400L))
            isBlinking = true
            delay(145L)
            isBlinking = false
            if (Random.nextFloat() < 0.24f) {
                delay(95L)
                isBlinking = true
                delay(130L)
                isBlinking = false
            }
        }
    }

    LaunchedEffect(blinkNonce) {
        if (blinkNonce > 0) {
            isBlinking = true
            delay(145L)
            isBlinking = false
        }
    }

    if (!isBlinking) return

    Canvas(modifier = modifier) {
        val sx = size.width / spec.w.toFloat()
        val sy = size.height / spec.h.toFloat()

        val sides = listOf(
            Triple(spec.l, spec.face, Pair(spec.lSplit, spec.lLine)),
            Triple(spec.r, spec.rFace ?: spec.face, Pair(null, spec.rLine))
        )

        sides.forEach { (box, face, extra) ->
            val (split, lineColor) = extra
            val bx = (box.x - 1).toFloat()
            val by = (box.y - 1).toFloat()
            val bw = (box.w + 2).toFloat()
            val bh = (box.h + 2).toFloat()

            if (split != null) {
                val leftW = ceil((box.w + 2) * 0.54f)
                drawRect(
                    color = face,
                    topLeft = Offset(bx * sx, by * sy),
                    size = Size(leftW * sx, bh * sy)
                )
                drawRect(
                    color = split,
                    topLeft = Offset((bx + leftW) * sx, by * sy),
                    size = Size((bw - leftW) * sx, bh * sy)
                )
            } else {
                drawRect(
                    color = face,
                    topLeft = Offset(bx * sx, by * sy),
                    size = Size(bw * sx, bh * sy)
                )
            }

            val lidX = (box.x + 2).toFloat()
            val lidY = (box.y + (box.h * 0.56f).roundToInt()).toFloat()
            val lidW = max(4, box.w - 4).toFloat()
            drawRect(
                color = lineColor,
                topLeft = Offset(lidX * sx, lidY * sy),
                size = Size(lidW * sx, 4f * sy)
            )
        }
    }
}
