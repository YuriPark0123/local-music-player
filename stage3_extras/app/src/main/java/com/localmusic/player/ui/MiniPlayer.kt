package com.localmusic.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localmusic.player.data.Song

@Composable
fun MiniPlayer(
    song: Song,
    pb: PlaybackUi,
    queueLabel: String,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Surface1)
            .clickable(onClick = onOpen)
            .navigationBarsPadding()
    ) {
        LinearProgressIndicator(
            progress = { if (pb.durationMs > 0) pb.positionMs.toFloat() / pb.durationMs else 0f },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = Accent,
            trackColor = Line,
            drawStopIndicator = {},
            gapSize = 0.dp,
        )
        Row(
            Modifier.height(70.dp).padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(song.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${formatDuration(pb.positionMs)} / ${formatDuration(pb.durationMs)} · $queueLabel",
                    fontSize = 12.sp, color = TextSub, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            FilledIconButton(onClick = onToggle) {
                Icon(
                    if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (pb.isPlaying) "일시정지" else "재생",
                )
            }
            IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, contentDescription = "다음 곡") }
        }
    }
}
