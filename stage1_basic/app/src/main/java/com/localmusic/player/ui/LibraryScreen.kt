package com.localmusic.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localmusic.player.data.Song

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(vm: MusicViewModel, onOpenNowPlaying: () -> Unit) {
    val songs by vm.sortedSongs.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val pb by vm.playback.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val byId by vm.songById.collectAsStateWithLifecycle()
    var showSort by remember { mutableStateOf(false) }
    val current = pb.currentId?.let { byId[it] }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text("내 음악", fontWeight = FontWeight.Bold, fontSize = 22.sp) },
                actions = {
                    IconButton(onClick = vm::refresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "새로고침")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
            )
        },
        bottomBar = {
            if (current != null) {
                MiniPlayer(current, pb, onOpenNowPlaying, vm::togglePlay, vm::next)
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = { showSort = true },
                    shape = RoundedCornerShape(18.dp),
                    color = Surface2,
                ) {
                    Row(
                        Modifier.height(36.dp).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.SwapVert, null, Modifier.size(16.dp))
                        Text(
                            "${settings.sortKey.label} 순 · ${if (settings.ascending) "오름차순" else "내림차순"}",
                            fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text("${songs.size}곡", fontSize = 13.sp, color = TextSub)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.shufflePlay(songs) }, enabled = songs.isNotEmpty()) {
                    Icon(Icons.Rounded.Shuffle, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("셔플 재생", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            when {
                loading && songs.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator()
                }
                songs.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
                    Text("기기에서 오디오 파일을 찾지 못했습니다.", color = TextSub)
                }
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
                        SongRow(s, playing = s.id == pb.currentId) { vm.playFrom(songs, i) }
                    }
                }
            }
        }
    }

    if (showSort) {
        SortSheet(
            initialKey = settings.sortKey,
            initialAscending = settings.ascending,
            onApply = { k, asc -> vm.setSort(k, asc); showSort = false },
            onDismiss = { showSort = false },
        )
    }
}

@Composable
private fun SongRow(song: Song, playing: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (playing) Surface1 else Color.Transparent)
            .clickable(onClick = onClick)
            .height(64.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (playing) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = if (playing) Accent else TextSub,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                fontSize = 15.sp, fontWeight = FontWeight.Medium,
                color = if (playing) Accent else TextMain,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${formatDuration(song.durationMs)} · ${formatSize(song.sizeBytes)} · ${song.ext} · ${formatDate(song.dateModifiedSec)}",
                fontSize = 12.sp, color = TextSub, maxLines = 1,
            )
        }
    }
}

@Composable
private fun MiniPlayer(
    song: Song,
    pb: PlaybackUi,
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
                    "${formatDuration(pb.positionMs)} / ${formatDuration(pb.durationMs)}",
                    fontSize = 12.sp, color = TextSub,
                )
            }
            FilledIconButton(onClick = onToggle) {
                Icon(
                    if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (pb.isPlaying) "일시정지" else "재생",
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "다음 곡")
            }
        }
    }
}
