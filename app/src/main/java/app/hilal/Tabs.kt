package app.hilal

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Bottom tab bar. The glass pill follows the pager position, so it slides with the swipe
 * and glides between tabs when one is tapped.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GlassTabBar(
    pager: PagerState,
    tabs: List<Pair<String, String>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(70.dp)
            .glass(RoundedCornerShape(35.dp), Color.White, 0.10f)
            .padding(6.dp)
    ) {
        val slot = maxWidth / tabs.size
        val pos = pager.currentPage + pager.currentPageOffsetFraction
        Box(
            Modifier
                .offset(x = slot * pos)
                .width(slot)
                .fillMaxHeight()
                .glass(RoundedCornerShape(29.dp), Color.White, 0.22f)
        )
        Row(Modifier.fillMaxSize()) {
            tabs.forEachIndexed { i, (glyph, label) ->
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(29.dp))
                        .clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Text(glyph, fontSize = 20.sp)
                    Text(label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
    }
}
