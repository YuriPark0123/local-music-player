package com.localmusic.player.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val Accent = Color(0xFF5EEAD4)
val OnAccent = Color(0xFF0B1F1C)
val Bg = Color(0xFF111315)
val Surface1 = Color(0xFF1A1D20)
val Surface2 = Color(0xFF24282C)
val Line = Color(0xFF2E3338)
val TextMain = Color(0xFFECEEF0)
val TextSub = Color(0xFFA3A9B0)

private val scheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    background = Bg,
    onBackground = TextMain,
    surface = Bg,
    onSurface = TextMain,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSub,
    surfaceContainer = Surface1,
    surfaceContainerLow = Surface1,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Surface2,
    outline = Line,
    outlineVariant = Line,
)

@Composable
fun LocalMusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}

fun formatDuration(ms: Long): String {
    val t = (ms / 1000).coerceAtLeast(0)
    val h = t / 3600
    val m = (t % 3600) / 60
    val s = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatSize(bytes: Long): String =
    if (bytes >= 1024 * 1024) "%.1f MB".format(bytes / 1048576.0) else "%d KB".format(bytes / 1024)

fun formatDate(sec: Long, withTime: Boolean = false): String =
    SimpleDateFormat(if (withTime) "yyyy.MM.dd HH:mm" else "yyyy.MM.dd", Locale.KOREA)
        .format(Date(sec * 1000))

/** 플레이리스트 총 재생 시간: "48분", "1시간 3분" */
fun formatTotal(ms: Long): String {
    val min = (ms / 60000).toInt()
    return if (min >= 60) "${min / 60}시간 ${min % 60}분" else "${min}분"
}
