package com.localmusic.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localmusic.player.data.Song

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(vm: MusicViewModel, onOpenPlaylist: (Long) -> Unit) {
    val songs by vm.sortedSongs.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val pb by vm.playback.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(0) }
    var showSort by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var addTarget by remember { mutableStateOf<List<Song>?>(null) }
    val selecting = selected.isNotEmpty()

    BackHandler(enabled = selecting) { selected = emptySet() }

    Scaffold(
        containerColor = Bg,
        topBar = {
            if (selecting) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { selected = emptySet() }) { Icon(Icons.Rounded.Close, "선택 취소") }
                    },
                    title = { Text("${selected.size}곡 선택됨", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                    actions = {
                        val all = selected.size == songs.size
                        TextButton(onClick = { selected = if (all) emptySet() else songs.map { it.id }.toSet() }) {
                            Text(if (all) "선택 해제" else "전체 선택", fontWeight = FontWeight.Bold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface1),
                )
            } else {
                TopAppBar(
                    title = { Text("내 음악", fontWeight = FontWeight.Bold, fontSize = 22.sp) },
                    actions = {
                        IconButton(onClick = vm::refresh) { Icon(Icons.Rounded.Refresh, "새로고침") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
                )
            }
        },
        bottomBar = {
            if (selecting) {
                Surface(color = Surface1) {
                    Button(
                        onClick = { addTarget = songs.filter { it.id in selected } },
                        modifier = Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding().height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null)
                        Spacer(Modifier.width(8.dp))
                        Text("플레이리스트에 추가", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (!selecting) {
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = Bg,
                    contentColor = TextMain,
                    indicator = { pos ->
                        TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[tab]), color = Accent)
                    },
                ) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { TabLabel("전체 곡", songs.size, tab == 0) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { TabLabel("플레이리스트", playlists.size, tab == 1) })
                }
            }

            if (tab == 1 && !selecting) {
                PlaylistsTab(vm, playlists, onOpenPlaylist)
            } else {
                SongsTab(
                    songs = songs, loading = loading, currentId = pb.currentId, selected = selected,
                    sortLabel = "${settings.sortKey.label} 순 · ${if (settings.ascending) "오름차순" else "내림차순"}",
                    onSortClick = { showSort = true },
                    onShuffle = { vm.shufflePlay(songs) },
                    onClick = { i, s ->
                        if (selecting) selected = selected.toggle(s.id) else vm.playFrom(songs, i)
                    },
                    onLongClick = { s -> selected = selected + s.id },
                    onAddOne = { s -> addTarget = listOf(s) },
                )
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

    addTarget?.let { target ->
        AddToPlaylistSheet(
            playlists = playlists,
            songCount = target.size,
            onPick = { p ->
                vm.addToPlaylist(p.id, p.name, target)
                addTarget = null; selected = emptySet()
            },
            onCreate = { name ->
                vm.createPlaylist(name, target)
                addTarget = null; selected = emptySet()
            },
            onDismiss = { addTarget = null },
        )
    }
}

private fun Set<Long>.toggle(id: Long) = if (id in this) this - id else this + id

@Composable
private fun TabLabel(text: String, count: Int, active: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text, fontSize = 15.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) TextMain else TextSub)
        Text("$count", fontSize = 15.sp, color = TextSub)
    }
}

@Composable
private fun SongsTab(
    songs: List<Song>,
    loading: Boolean,
    currentId: Long?,
    selected: Set<Long>,
    sortLabel: String,
    onSortClick: () -> Unit,
    onShuffle: () -> Unit,
    onClick: (Int, Song) -> Unit,
    onLongClick: (Song) -> Unit,
    onAddOne: (Song) -> Unit,
) {
    val selecting = selected.isNotEmpty()
    Column(Modifier.fillMaxSize()) {
        if (!selecting) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(onClick = onSortClick, shape = RoundedCornerShape(18.dp), color = Surface2) {
                    Row(
                        Modifier.height(36.dp).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.SwapVert, null, Modifier.size(16.dp))
                        Text(sortLabel, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onShuffle, enabled = songs.isNotEmpty()) {
                    Icon(Icons.Rounded.Shuffle, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("셔플 재생", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        when {
            loading && songs.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            songs.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
                Text("기기에서 오디오 파일을 찾지 못했습니다.", color = TextSub)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
                    SongRow(
                        song = s,
                        playing = s.id == currentId,
                        selecting = selecting,
                        checked = s.id in selected,
                        onClick = { onClick(i, s) },
                        onLongClick = { onLongClick(s) },
                        onAddToPlaylist = { onAddOne(s) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongRow(
    song: Song,
    playing: Boolean,
    selecting: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (playing || checked) Surface1 else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = "선택")
            .height(64.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Checkbox(
                    checked = checked, onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = OnAccent),
                )
            }
        } else {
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
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                fontSize = 15.sp, fontWeight = FontWeight.Medium,
                color = if (playing) Accent else TextMain,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(song.metaLine(), fontSize = 12.sp, color = TextSub, maxLines = 1)
        }
        if (!selecting) {
            var menu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Rounded.MoreVert, "${song.title} 더보기", tint = TextSub)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("플레이리스트에 추가") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                        onClick = { menu = false; onAddToPlaylist() },
                    )
                    DropdownMenuItem(
                        text = { Text("여러 곡 선택") },
                        onClick = { menu = false; onLongClick() },
                    )
                }
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
    }
}

fun Song.metaLine(): String =
    "${formatDuration(durationMs)} · ${formatSize(sizeBytes)} · $ext · ${formatDate(dateModifiedSec)}"
