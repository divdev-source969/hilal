package app.hilal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Bottom tab bar. The glass pill follows the pager, so it slides with the swipe, glides when a
 * tab is tapped, and can be dragged across the tabs with a finger. On release it snaps to the
 * nearest tab.
 */
@Composable
fun GlassTabBar(
    pager: PagerState,
    tabs: List<Pair<String, String>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(70.dp)
            .glass(RoundedCornerShape(35.dp), Color.White, 0.10f)
            .padding(6.dp)
    ) {
        val slot = maxWidth / tabs.size
        val slotPx = with(LocalDensity.current) { slot.toPx() }
        val pos = pager.currentPage + pager.currentPageOffsetFraction
        Box(
            Modifier
                .offset(x = slot * pos)
                .width(slot)
                .fillMaxHeight()
                .glass(RoundedCornerShape(29.dp), Color.White, 0.22f)
        )
        Row(
            Modifier
                .fillMaxSize()
                .pointerInput(slotPx, tabs.size) {
                    detectHorizontalDragGestures(
                        onDragStart = {},
                        onDragEnd = { settle(pager, scope, tabs.size) },
                        onDragCancel = { settle(pager, scope, tabs.size) },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            // Moving the pill one slot moves the pager one page.
                            val pages = amount / slotPx
                            val px = pages * pager.layoutInfo.pageSize
                            scope.launch { pager.scroll { scrollBy(px) } }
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

private fun settle(pager: PagerState, scope: CoroutineScope, count: Int) {
    val target = (pager.currentPage + pager.currentPageOffsetFraction).roundToInt().coerceIn(0, count - 1)
    scope.launch { pager.animateScrollToPage(target) }
}
