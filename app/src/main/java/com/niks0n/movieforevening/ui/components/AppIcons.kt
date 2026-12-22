package com.niks0n.movieforevening.ui.components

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
    val Trash = icon("delete", "M3 6H21M9 6V4Q9 3 10 3H14Q15 3 15 4V6M5 6L6 19Q6 21 8 21H16Q18 21 18 19L19 6M10 10V17M14 10V17")
    val ChevronRight = icon("open", "M9 6L15 12L9 18")
    val Film = icon("film", "M4 3H20Q22 3 22 5V19Q22 21 20 21H4Q2 21 2 19V5Q2 3 4 3ZM7 3V21M17 3V21M2 7.5H7M2 12H7M2 16.5H7M17 7.5H22M17 12H22M17 16.5H22")
    val Globe = icon("globe", "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12M12 2C6 6 6 18 12 22C18 18 18 6 12 2ZM2 12H22")
    val Star = icon("star", "M11 3Q12 1 13 3L15.5 8L21 8.8Q23 9.1 21.6 10.6L17.6 14.5L18.6 20Q19 22 17.1 21L12 18.4L6.9 21Q5 22 5.4 20L6.4 14.5L2.4 10.6Q1 9.1 3 8.8L8.5 8Z")
    val Calendar = icon("calendar", "M6 4H18Q21 4 21 7V18Q21 21 18 21H6Q3 21 3 18V7Q3 4 6 4ZM7 2V6M17 2V6M3 10H21")
    val Shield = icon("shield", "M12 2Q16 4.5 20.5 5.5V11Q20.5 18 12 22Q3.5 18 3.5 11V5.5Q8 4.5 12 2Z")
    val Ticket = icon("ticket", "M2 10L17 2.5L19 6.5A2.2 2.2 0 0 0 21 10.5L23 14.5L8 22L6 18A2.2 2.2 0 0 0 4 14Z")
    val Back = icon("back", "M11 5L4 12L11 19M5 12H20")
    val Info = icon("details", "M21.5 12A9.5 9.5 0 1 1 2.5 12A9.5 9.5 0 1 1 21.5 12M12 11.5V16.5M12 7.5V7.7")
    val Cross = icon("skip", "M6 6L18 18M6 18L18 6")
    val Check = icon("check", "M4 12L9.5 17.5L20 6.5")
    val Sparkles = icon("sparkles", "M9 7Q10 14 16 15Q10 16 9 22Q8 16 2 15Q8 14 9 7ZM19 2Q19.5 6 22 7Q19.5 8 19 12Q18.5 8 16 7Q18.5 6 19 2Z", true)
    val Filters = icon("filters", "M2 5H11M15 5H22M2 12H6M10 12H22M2 19H13M17 19H22M15 5A2 2 0 1 1 11 5A2 2 0 1 1 15 5M10 12A2 2 0 1 1 6 12A2 2 0 1 1 10 12M17 19A2 2 0 1 1 13 19A2 2 0 1 1 17 19")
    val Tune = icon("tune", "M3 7H6M12 7H21M3 17H12M18 17H21M12 7A3 3 0 1 1 6 7A3 3 0 1 1 12 7M18 17A3 3 0 1 1 12 17A3 3 0 1 1 18 17")
    val Heart = icon("heart", "M12 20.7S2.8 15 2.8 8.8C2.8 3.4 9.1 2 12 6.6C14.9 2 21.2 3.4 21.2 8.8C21.2 15 12 20.7 12 20.7Z", true)
    val ErrorOutline = icon("error", "M12 3A9 9 0 1 0 12 21A9 9 0 1 0 12 3M12 8V13M12 16V16.2")
    val Wifi = icon("wifi", "M2 8Q12 -0.5 22 8M5.5 12Q12 6 18.5 12M9 16Q12 13 15 16M12 19H12.2")
    val Dialpad = icon("pin", buildString {
        for (y in listOf(4, 9, 14, 19)) for (x in listOf(7, 12, 17)) {
            if (y != 19 || x == 12) append("M$x $y v0.7h0.7v-0.7Z")
        }
    }, true)
    val CloudDone = icon("cloud", "M7 18H6A4 4 0 0 1 5 10A7 7 0 0 1 18 9A4.5 4.5 0 0 1 18 18H7M9 12L11 14L15 10")
    val MovieFilter = icon("clapper", "M3 4H21V20H3ZM3 10H21M3 4L8 10M10 4L15 10M17 4L21 9")
}
