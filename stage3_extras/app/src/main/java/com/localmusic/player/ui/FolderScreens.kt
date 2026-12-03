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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localmusic.player.data.Song

// ───────────────────────── 폴더 탭 ─────────────────────────

@Composable
fun FoldersTab(vm: MusicViewModel, folders: List<FolderSummary>, onOpen: (String) -> Unit) {
    val hidden by vm.hiddenFolders.collectAsStateWithLifecycle()
    var showHidden by rememberSaveable { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize()) {
        if (folders.isEmpty()) {
            item {
                Text(
                    "표시할 폴더가 없습니다.", Modifier.fillMaxWidth().padding(32.dp),
                    color = TextSub, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        items(folders, key = { it.path }) { f ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(f.path) }.height(68.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolderIcon(Icons.Rounded.Folder)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${f.count}곡 · ${formatTotal(f.totalMs)} · ${f.path}",
                        fontSize = 12.sp, color = TextSub, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                var menu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "${f.name} 더보기", tint = TextSub) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("이 폴더 숨기기") },
                            leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                            onClick = { menu = false; vm.setFolderHidden(f.path, true) },
                        )
                    }
                }
            }
        }

        if (hidden.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth().clickable { showHidden = !showHidden }.height(52.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("숨긴 폴더 ${hidden.size}개", Modifier.weight(1f), fontSize = 13.sp, color = TextSub, fontWeight = FontWeight.Medium)
                    Icon(
                        if (showHidden) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        if (showHidden) "숨긴 폴더 접기" else "숨긴 폴더 펼치기", tint = TextSub,
                    )
                }
            }
            if (showHidden) {
                items(hidden, key = { "hidden:" + it.path }) { f ->
                    Row(
                        Modifier.fillMaxWidth().height(64.dp).padding(start = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FolderIcon(Icons.Rounded.FolderOff)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name, fontSize = 15.sp, color = TextSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${f.count}곡 · ${f.path}", fontSize = 12.sp, color = TextSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = { vm.setFolderHidden(f.path, false) }) { Text("다시 표시", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
        item {
            Text(
                "숨긴 폴더의 곡은 전체 곡·검색에 나오지 않습니다. 플레이리스트에 담긴 곡은 그대로 재생됩니다.",
                Modifier.fillMaxWidth().padding(20.dp), color = TextSub, fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun FolderIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Surface2),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Accent, modifier = Modifier.size(22.dp)) }
}

// ───────────────────────── 폴더 상세 ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderDetailScreen(vm: MusicViewModel, path: String, onBack: () -> Unit) {
    val all by vm.sortedSongs.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val pb by vm.playback.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val songs = remember(all, path) { all.filter { it.folder == path } }
    val name = path.substringAfterLast('/').ifEmpty { "/" }
    var showSort by remember { mutableStateOf(false) }
    var addTarget by remember { mutableStateOf<List<Song>?>(null) }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "뒤로") } },
                title = {},
                actions = {
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "폴더 메뉴") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("폴더 전체를 플레이리스트에 추가") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                                enabled = songs.isNotEmpty(),
                                onClick = { menu = false; addTarget = songs },
                            )
                            DropdownMenuItem(
                                text = { Text("이 폴더 숨기기") },
                                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                                onClick = { menu = false; vm.setFolderHidden(path, true); onBack() },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(name, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${songs.size}곡 · ${formatTotal(songs.sumOf { it.durationMs })} · $path",
                    fontSize = 13.sp, color = TextSub, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { vm.playFrom(songs, 0, name) }, enabled = songs.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp),
                ) { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("재생", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { vm.shufflePlay(songs, name) }, enabled = songs.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Surface2, contentColor = TextMain),
                ) { Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("셔플") }
            }
            Row(Modifier.padding(start = 16.dp, bottom = 4.dp)) {
                Surface(onClick = { showSort = true }, shape = RoundedCornerShape(18.dp), color = Surface2) {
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
            }
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
                    SongRow(
                        song = s, playing = s.id == pb.currentId, selecting = false, checked = false,
                        onClick = { vm.playFrom(songs, i, name) },
                        onLongClick = null,
                        onAddToPlaylist = { addTarget = listOf(s) },
                    )
                }
            }
        }
    }

    if (showSort) {
        SortSheet(
            initialKey = settings.sortKey, initialAscending = settings.ascending,
            onApply = { k, asc -> vm.setSort(k, asc); showSort = false },
            onDismiss = { showSort = false },
        )
    }
    addTarget?.let { target ->
        AddToPlaylistSheet(
            playlists = playlists, songCount = target.size,
            onPick = { p -> vm.addToPlaylist(p.id, p.name, target); addTarget = null },
            onCreate = { n -> vm.createPlaylist(n, target); addTarget = null },
            onDismiss = { addTarget = null },
        )
    }
}
