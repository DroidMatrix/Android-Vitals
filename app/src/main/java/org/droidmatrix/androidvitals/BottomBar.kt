package org.droidmatrix.androidvitals

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

@Composable
fun BottomBar() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val items = listOf("Dashboard" to R.drawable.ic_layout_dashboard, "Process" to R.drawable.ic_list, "Settings" to R.drawable.ic_settings)
    val haze = remember { HazeState() }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp).clip(RoundedCornerShape(24.dp))) {
        val segmentWidth = (maxWidth - 8.dp) / 3
        val indicatorX by animateDpAsState(targetValue = segmentWidth * selected, animationSpec = tween(250), label = "selection")
        Box(Modifier.matchParentSize().hazeSource(haze).background(Color(0xfff2f2ef)))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).hazeEffect(haze)
            .background(Color.White.copy(alpha = 0.45f)).border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(24.dp)).padding(4.dp)) {
            Box(Modifier.offset(x = indicatorX).width(segmentWidth).height(48.dp)
                .clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.85f)))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { index, item ->
                    Row(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(20.dp))
                        .semantics { this.selected = selected == index }
                        .clickable(role = Role.Tab) { selected = index },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        val color = if (selected == index) Color(0xff202420) else Color(0xff636863)
                        Icon(painterResource(item.second), contentDescription = null, tint = color, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(item.first, fontSize = 11.sp, maxLines = 1, color = color)
                    }
                }
            }
        }
    }
}
