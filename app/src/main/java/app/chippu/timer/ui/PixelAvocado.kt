package app.chippu.timer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

private val PALETTE = mapOf(
    'O' to Color(0xFF0C123D),
    'D' to Color(0xFF397D22),
    'G' to Color(0xFF72BD27),
    'L' to Color(0xFFA9E23D),
    'Y' to Color(0xFFFFF98A),
    'S' to Color(0xFFEEF36A),
    'W' to Color(0xFFFFFFFF),
    'P' to Color(0xFFFF6996),
    'H' to Color(0x330C123D)
)

private val GRID = arrayOf(
    ".........OOOO.......OOOO........",
    "........OGLLGO.....OGGLGO.......",
    "........OGGLGOO...OOGLDGO.......",
    ".........ODDGGGO.OGGGDDO........",
    "..........OOODDGOOGDDOO.........",
    "............OOODGDOO............",
    "............OODGGGDOO...........",
    "...........ODGGLLGGDDO..........",
    "..........ODGLLYYLLGGDO.........",
    ".........ODGLLYYYYLLGGDO........",
    "........ODGLYYYYYYYYLGGDO.......",
    "........ODGLYYYSYYYYLGGDO.......",
    ".......ODGLYYYYYYYYYYLGGDO......",
    "......ODGLYWOOYYYYWOOYLGGDO.....",
    "......ODGLYOOOYYYYOOOYLGGDO.....",
    ".....ODGLYYOOOYYYYOOOYLGGDO.....",
    ".....ODGLYYYYYYOYYYYYYYLGGDO....",
    ".....ODGLYYPPYYYYYYPPYYLGGDO....",
    "....ODGLYYYPPYYYYYYPPYYYLGGDO...",
    "....ODGLYYYYYYYYYSYYYYYYLGGDO...",
    "....ODGLYSYYYYYYYYYYYYYYLGGDO...",
    "...ODGLYYYYYYYYYYYYYYYYYYLGGDO..",
    "...ODGLYYYYYYYYYYYYYYYYYYLGGDO..",
    "...ODGLYYYYYYYYYYYYYYYYYYLGGDO..",
    "..ODGLYYYYYYYYYYYYYYYYYYYYLGGDO.",
    "..ODGLYYYYYYYYYYYYYYYYYYYYLGGDO.",
    "..ODGLYYYYYYYYYYYYYYYYYYYYLGGDO.",
    "..ODGLSYYYYYYYYYYYYYYYYYYSLGGDO.",
    "..ODGLSYYYYYYYYYYYYYYYYYYSLGGDO.",
    "...ODGLSYYYYYYYYYYYYYYYYSLGGDO..",
    "...ODGGLLSSYYYYYYYYYYSSLLGGDDO..",
    "....ODGGLLLSSSSSSSSSSLLLGGDDO...",
    ".....ODGGGLLLLLLLLLLLLGGGDDO....",
    "......OODGGGGGGGGGGGGGGDDOO.....",
    "........OODDDDDDDDDDDDDOO.......",
    "..........OOOOOOOOOOOOO.........",
    ".........HHHHHHHHHHHHHHH........",
    "...........HHHHHHHHHHH.........."
)

@Composable
fun PixelAvocado(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cols = 32f
        val rows = GRID.size.toFloat()
        val cellW = size.width / cols
        val cellH = size.height / rows

        for (y in GRID.indices) {
            val row = GRID[y]
            var x = 0
            while (x < 32) {
                val ch = row[x]
                val color = PALETTE[ch]
                if (color == null) {
                    x++
                    continue
                }
                var end = x + 1
                while (end < 32 && row[end] == ch) {
                    end++
                }
                drawRect(
                    color = color,
                    topLeft = Offset(x * cellW, y * cellH),
                    size = Size((end - x) * cellW + 0.5f, cellH + 0.5f)
                )
                x = end
            }
        }
    }
}
