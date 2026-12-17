package com.hikibi.box

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal val novaStrokes = mapOf(
 "home" to "M3 10L11 3Q12 2 13 3L21 10V19Q21 21 19 21H15V14H9V21H5Q3 21 3 19Z",
 "library" to "M3 3H7V21H3ZM10 3H13V21H10ZM16 5L19 4L23 20L20 21Z",
 "search" to "M17.8 10.5A7.3 7.3 0 1 1 3.2 10.5A7.3 7.3 0 1 1 17.8 10.5M16 16L21 21",
 "settings" to "M10 2H14L15 5L17 6L20 5L22 9L19.7 11V13L22 15L20 19L17 18L15 19L14 22H10L9 19L7 18L4 19L2 15L4.3 13V11L2 9L4 5L7 6L9 5ZM15.5 12A3.5 3.5 0 1 1 8.5 12A3.5 3.5 0 1 1 15.5 12",
 "audio" to "M2 10V14M6 7V17M10 3V21M14 6V18M18 9V15M22 11V13",
 "display" to "M12 2.5A9.5 9.5 0 1 1 12 21.5A9.5 9.5 0 1 1 12 2.5ZM12 3V21M15 4V20M18 6V18",
 "window" to "M8 16H5Q2 16 2 13V5Q2 3 5 3H15Q18 3 18 5V8M10 9H20Q22 9 22 11V19Q22 21 20 21H10Q8 21 8 19V11Q8 9 10 9Z",
 "video" to "M5 4H19Q22 4 22 7V17Q22 20 19 20H5Q2 20 2 17V7Q2 4 5 4ZM10 9L15 12L10 15Z",
 "saved" to "M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12M7.8 12L10.5 14.7L16.6 8.6",
 "download" to "M12 2V15M6.5 10L12 15.5L17.5 10M3.5 16V20Q3.5 21 5 21H19Q20.5 21 20.5 20V16",
 "folder" to "M2 6Q2 4 4 4H9L12 7H20Q22 7 22 9V18Q22 20 20 20H4Q2 20 2 18ZM12 10.5V16.5M9 13.5H15",
 "lyrics" to "M5 3H19Q22 3 22 6V15Q22 18 19 18H10L5 22V18Q2 18 2 15V6Q2 3 5 3ZM8 8H10V10L8 13M14 8H16V10L14 13",
 "timer" to "M20.5 15.5A9.2 9.2 0 1 1 8.5 3.5A9 9 0 0 0 20.5 15.5Z",
 "queue" to "M3 5H21M3 12H12M3 19H12M16 10L22 15L16 20Z",
 "filter" to "M3 7H6M10 7H21M3 17H14M18 17H21M10 7A2 2 0 1 1 6 7A2 2 0 1 1 10 7M18 17A2 2 0 1 1 14 17A2 2 0 1 1 18 17",
 "add" to "M4 12H20M12 4V20",
 "back" to "M15 4L7 12L15 20",
 "down" to "M5 9L12 16L19 9",
 "grid" to "M3 3H10V10H3ZM14 3H21V10H14ZM3 14H10V21H3ZM14 14H21V21H14Z",
 "list" to "M3 5H5M3 12H5M3 19H5M9 5H21M9 12H21M9 19H21",
 "pin" to "M14 2L22 10L19 11L15 15L14 20L4 10L9 9L13 5ZM9 15L3 21",
 "user" to "M16.5 7A4.5 4.5 0 1 1 7.5 7A4.5 4.5 0 1 1 16.5 7M3.5 21C3.5 12 20.5 12 20.5 21Z"
)
@Composable internal fun Outline12(id:String,tint:Color,extent:Int,desc:String?){
    val path=remember(id){PathParser().parsePathString(novaStrokes.getValue(id)).toPath()}
    Canvas(Modifier.size(extent.dp).then(if(desc==null)Modifier else Modifier.semantics{contentDescription=desc})){
        scale(size.minDimension/24f,pivot=Offset.Zero){
            drawPath(path,tint,style=Stroke(width=1.68f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}
