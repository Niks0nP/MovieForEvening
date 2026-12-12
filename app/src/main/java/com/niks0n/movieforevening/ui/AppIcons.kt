package com.niks0n.movieforevening

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

internal object AppIcons {
    private fun icon(name: String, data: String, filled: Boolean = false) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = addPathNodes(data),
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
        ).build()

    private const val flag = "M5 21V5Q5 3 7 3H17Q19 3 19 5V21L12 16.5Z"
    val BookmarkBorder = icon("save", flag)
    val Bookmark = icon("saved", flag, true)
    val ChevronRight = icon("open", "M9 6L15 12L9 18")
    val ErrorOutline = icon("error", "M12 3A9 9 0 1 0 12 21A9 9 0 1 0 12 3M12 8V13M12 16V16.2")
    val Wifi = icon("wifi", "M2 8Q12 -0.5 22 8M5.5 12Q12 6 18.5 12M9 16Q12 13 15 16M12 19H12.2")
    val Dialpad = icon("pin", buildString {
        for (y in listOf(4, 9, 14, 19)) for (x in listOf(7, 12, 17)) {
            if (y != 19 || x == 12) append("M$x $y v0.7h0.7v-0.7Z")
        }
    }, true)
    val CloudDone = icon("cloud", "M7 18H6A4 4 0 0 1 5 10A7 7 0 0 1 18 9A4.5 4.5 0 0 1 18 18H7M9 12L11 14L15 10")
    val LocalMovies = icon("movie", "M3 4H21V20H3ZM7 4V20M17 4V20M3 9H7M3 15H7M17 9H21M17 15H21M7 12H17")
    val CollectionsBookmark = icon("collection", "M3 7V21H17M7 3H21V17H7ZM12 3V11L14 9L16 11V3")
    val MovieFilter = icon("clapper", "M3 4H21V20H3ZM3 10H21M3 4L8 10M10 4L15 10M17 4L21 9")
}
