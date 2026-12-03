package com.localmusic.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player

@Composable
fun NowPlayingScreen(vm: MusicViewModel, onClose: () -> Unit) {
    val pb by vm.playback.collectAsStateWithLifecycle()
    val byId by vm.songById.collectAsStateWithLifecycle()
    val queueLabel by vm.queueLabel.collectAsStateWithLifecycle()
    val song = pb.currentId?.let { byId[it] }

    LaunchedEffect(song == null) { if (song == null) onClose() }
    if (song == null) return

    val repeatLabel = when (pb.repeatMode) {
        Player.REPEAT_MODE_ALL -> "전체 반복"
        Player.REPEAT_MODE_ONE -> "한 곡 반복"
        else -> "끔"
    }
    val repeatOn = pb.repeatMode != Player.REPEAT_MODE_OFF

    Surface(Modifier.fillMaxSize(), color = Bg) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "닫기")
                }
                Text(
                    "$queueLabel · ${pb.index + 1} / ${pb.count}",
                    Modifier.weight(1f), fontSize = 13.sp, color = TextSub, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.width(48.dp))
            }

            // 파일 정보 카드 (앨범 표지 대신)
            Surface(
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp), color = Surface1,
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Surface2),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.MusicNote, null, tint = Accent, modifier = Modifier.size(26.dp)) }
                        Spacer(Modifier.width(12.dp))
                        Badge(song.ext.uppercase().ifEmpty { "?" }, TextMain)
                        Spacer(Modifier.width(6.dp))
                        Badge(song.mimeType, TextSub)
                    }
                    InfoRow("폴더", song.folder)
                    InfoRow("파일 크기", formatSize(song.sizeBytes))
                    InfoRow("수정한 날짜", formatDate(song.dateModifiedSec, withTime = true))
                }
            }

            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)) {
                Text(song.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(song.fileName, fontSize = 13.sp, color = TextSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            // 시크바: 끄는 동안에는 로컬 값만 바꾸고, 손을 떼면 이동
            var dragging by remember { mutableStateOf<Float?>(null) }
            val dur = pb.durationMs.coerceAtLeast(1).toFloat()
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
                Slider(
                    value = (dragging ?: pb.positionMs.toFloat()).coerceIn(0f, dur),
                    onValueChange = { dragging = it },
                    onValueChangeFinished = {
                        dragging?.let { vm.seekTo(it.toLong()) }
                        dragging = null
                    },
                    valueRange = 0f..dur,
                    colors = SliderDefaults.colors(
                        thumbColor = TextMain, activeTrackColor = Accent, inactiveTrackColor = Line,
                    ),
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDuration(dragging?.toLong() ?: pb.positionMs), fontSize = 12.sp, color = TextSub)
                    Text(formatDuration(pb.durationMs), fontSize = 12.sp, color = TextSub)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = vm::toggleShuffle, modifier = Modifier.size(52.dp)) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = if (pb.shuffle) "셔플 끄기" else "셔플 켜기",
                        tint = if (pb.shuffle) Accent else TextSub,
                    )
                }
                IconButton(onClick = vm::previous, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, "이전 곡", Modifier.size(32.dp))
                }
                FilledIconButton(
                    onClick = vm::togglePlay,
                    modifier = Modifier.size(76.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Accent, contentColor = OnAccent),
                ) {
                    Icon(
                        if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (pb.isPlaying) "일시정지" else "재생",
                        modifier = Modifier.size(36.dp),
                    )
                }
                IconButton(onClick = vm::next, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipNext, "다음 곡", Modifier.size(32.dp))
                }
                IconButton(onClick = vm::cycleRepeat, modifier = Modifier.size(52.dp)) {
                    Icon(
                        if (pb.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "반복: $repeatLabel",
                        tint = if (repeatOn) Accent else TextSub,
                    )
                }
            }

            // 10초 이동 + 재생 속도 (녹음 파일 들을 때 유용)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.seekBy(-10_000) }) { Icon(Icons.Rounded.Replay10, "10초 뒤로", tint = TextSub) }
                var speedMenu by remember { mutableStateOf(false) }
                Box {
                    Surface(
                        onClick = { speedMenu = true },
                        shape = RoundedCornerShape(16.dp),
                        color = Surface1,
                    ) {
                        Text(
                            "속도 ${formatSpeed(pb.speed)}",
                            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = if (pb.speed != 1f) Accent else TextMain,
                        )
                    }
                    DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                        listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { sp ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        formatSpeed(sp),
                                        color = if (sp == pb.speed) Accent else TextMain,
                                        fontWeight = if (sp == pb.speed) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = { speedMenu = false; vm.setSpeed(sp) },
                            )
                        }
                    }
                }
                IconButton(onClick = { vm.seekBy(10_000) }) { Icon(Icons.Rounded.Forward10, "10초 앞으로", tint = TextSub) }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Chip("반복: $repeatLabel", if (repeatOn) Accent else TextSub)
                Spacer(Modifier.width(8.dp))
                Chip("셔플 ${if (pb.shuffle) "켬" else "끔"}", if (pb.shuffle) Accent else TextSub)
            }

            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("다음 곡", fontSize = 13.sp, color = TextSub, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                if (pb.repeatMode == Player.REPEAT_MODE_ONE) {
                    NextBox { Text("한 곡 반복 중 — 이 곡을 계속 재생합니다", fontSize = 13.sp, color = TextSub) }
                } else if (pb.upNextIds.isEmpty()) {
                    NextBox { Text("마지막 곡입니다", fontSize = 13.sp, color = TextSub) }
                } else {
                    pb.upNextIds.mapNotNull { byId[it] }.forEach { s ->
                        NextBox {
                            Text(s.title, Modifier.weight(1f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatDuration(s.durationMs), fontSize = 12.sp, color = TextSub)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Badge(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(shape = RoundedCornerShape(6.dp), color = Surface2) {
        Text(text, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row {
        Text(label, Modifier.width(84.dp), fontSize = 13.sp, color = TextSub)
        Text(value, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Chip(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(shape = RoundedCornerShape(12.dp), color = Surface1) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color)
    }
}

@Composable
private fun NextBox(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), color = Surface1, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.height(48.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

private fun formatSpeed(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "${speed.toInt()}.0x" else "${speed}x"
