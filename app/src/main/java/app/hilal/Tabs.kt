package app.hilal

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Bottom tab bar. The glass pill follows the pages when they scroll, glides when a tab is tapped,
 * and can be dragged across the tabs with a finger. When you let go it settles on the nearest tab
 * while the pages slide to match.
 */
@Composable
fun GlassTabBar(
    pager: PagerState,
    tabs: List<Pair<String, String>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val count = tabs.size
    // While dragging, the pill follows the finger in tab units (dragPos); otherwise it follows the pager.
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(70.dp)
            .glass(RoundedCornerShape(35.dp), Color.White, 0.10f)
            .padding(6.dp)
    ) {
        val slot = maxWidth / count
        val slotPx = with(LocalDensity.current) { slot.toPx() }

        // Settle on the nearest tab: the pill and the pages move together.
        val finish: () -> Unit = {
            val start = dragPos
            val target = start.roundToInt().coerceIn(0, count - 1)
            scope.launch {
                coroutineScope {
                    launch {
                        animate(
                            initialValue = start,
                            targetValue = target.toFloat(),
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ) { v, _ -> dragPos = v }
                    }
                    launch { pager.animateScrollToPage(target) }
                }
                dragging = false
            }
        }

        // The offset lambda is read during layout, so moving the pill does not recompose the bar.
        Box(
            Modifier
                .offset {
                    val p = if (dragging) dragPos else pager.currentPage + pager.currentPageOffsetFraction
                    IntOffset((slotPx * p).roundToInt(), 0)
                }
                .width(slot)
                .fillMaxHeight()
                .glass(RoundedCornerShape(29.dp), Color.White, 0.22f)
        )

        Row(
            Modifier
                .fillMaxSize()
                .pointerInput(slotPx, count) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragPos = pager.currentPage + pager.currentPageOffsetFraction
                            dragging = true
                        },
                        onDragEnd = { finish() },
                        onDragCancel = { finish() },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            dragPos = (dragPos + amount / slotPx).coerceIn(0f, (count - 1).toFloat())
                        },
                    )
                },
        ) {
            tabs.forEachIndexed { i, (glyph, label) ->
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(29.dp))
                        .clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(glyph, fontSize = 20.sp)
                    Text(label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
    }
}
