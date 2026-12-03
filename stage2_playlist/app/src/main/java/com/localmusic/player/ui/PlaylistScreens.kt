package com.localmusic.player.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.localmusic.player.data.SortKey
import kotlinx.coroutines.flow.map
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val Danger = Color(0xFFFCA5A5)

// ───────────────────────── 플레이리스트 탭 ─────────────────────────

@Composable
fun PlaylistsTab(vm: MusicViewModel, playlists: List<PlaylistSummary>, onOpen: (Long) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<PlaylistSummary?>(null) }
    var deleting by remember { mutableStateOf<PlaylistSummary?>(null) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Surface(
                onClick = { creating = true },
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color(0xFF3A4046)),
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, null, tint = Accent)
                    Spacer(Modifier.width(8.dp))
                    Text("새 플레이리스트", color = Accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
        if (playlists.isEmpty()) {
            item {
                Text(
                    "아직 플레이리스트가 없습니다.\n전체 곡에서 곡을 길게 눌러 여러 곡을 담을 수도 있습니다.",
                    Modifier.fillMaxWidth().padding(32.dp), color = TextSub, fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        items(playlists, key = { it.id }) { p ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(p.id) }.height(72.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlaylistIcon(48)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${p.count}곡 · ${formatTotal(p.totalMs)}", fontSize = 12.sp, color = TextSub)
                }
                PlaylistMenu(p.name, onRename = { renaming = p }, onDelete = { deleting = p })
            }
        }
    }

    if (creating) {
        NameDialog("새 플레이리스트", "", "만들기", onConfirm = { vm.createPlaylist(it); creating = false }, onDismiss = { creating = false })
    }
    renaming?.let { p ->
        NameDialog("이름 변경", p.name, "변경", onConfirm = { vm.renamePlaylist(p.id, it); renaming = null }, onDismiss = { renaming = null })
    }
    deleting?.let { p ->
        DeleteDialog(p.name, onConfirm = { vm.deletePlaylist(p.id); deleting = null }, onDismiss = { deleting = null })
    }
}

@Composable
private fun PlaylistIcon(sizeDp: Int) {
    Box(
        Modifier.size(sizeDp.dp).clip(RoundedCornerShape(12.dp)).background(Surface2),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = Accent, modifier = Modifier.size((sizeDp * 0.46f).dp)) }
}

@Composable
private fun PlaylistMenu(name: String, onRename: () -> Unit, onDelete: () -> Unit, tint: Color = TextSub) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, "$name 더보기", tint = tint) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("이름 변경") },
                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                onClick = { open = false; onRename() },
            )
            DropdownMenuItem(
                text = { Text("플레이리스트 삭제", color = Danger) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = Danger) },
                onClick = { open = false; onDelete() },
            )
        }
    }
}

// ───────────────────────── 플레이리스트 상세 ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(vm: MusicViewModel, playlistId: Long, onBack: () -> Unit, onAddSongs: () -> Unit) {
    // first = 로드 완료 여부 (삭제된 플레이리스트면 뒤로)
    val state by remember(playlistId) { vm.playlistDetail(playlistId).map { true to it } }
        .collectAsStateWithLifecycle(false to null)
    val (loaded, detail) = state
    LaunchedEffect(loaded, detail == null) { if (loaded && detail == null) onBack() }
    if (detail == null) return

    val pb by vm.playback.collectAsStateWithLifecycle()
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var sorting by remember { mutableStateOf(false) }

    val order = remember(detail.items) { detail.items.toMutableStateList() }
    val custom = detail.sortKey == null
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIdx = order.indexOfFirst { it.entrySongId == from.key }
        val toIdx = order.indexOfFirst { it.entrySongId == to.key }
        if (fromIdx >= 0 && toIdx >= 0) order.add(toIdx, order.removeAt(fromIdx))
    }
    val songs = order.map { it.song }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "뒤로") } },
                title = {},
                actions = {
                    PlaylistMenu(detail.name, onRename = { renaming = true }, onDelete = { deleting = true }, tint = TextMain)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(detail.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${order.size}곡 · ${formatTotal(songs.sumOf { it.durationMs })}",
                    fontSize = 13.sp, color = TextSub,
                )
                if (detail.missing > 0) {
                    Text("찾을 수 없는 파일 ${detail.missing}곡은 숨겨졌습니다", fontSize = 12.sp, color = Danger)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { vm.playFrom(songs, 0, detail.name) }, enabled = songs.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp),
                ) { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("재생", fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { vm.shufflePlay(songs, detail.name) }, enabled = songs.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Surface2, contentColor = TextMain),
                ) { Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("셔플") }
                Button(
                    onClick = onAddSongs,
                    modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Surface2, contentColor = TextMain),
                ) { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("곡 추가") }
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(onClick = { sorting = true }, shape = RoundedCornerShape(18.dp), color = Surface1) {
                    Row(
                        Modifier.height(36.dp).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.SwapVert, null, Modifier.size(16.dp))
                        Text(
                            detail.sortKey?.let { "${it.label} 순 · ${if (detail.ascending) "오름차순" else "내림차순"}" } ?: "사용자 지정 순서",
                            fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                if (custom && order.size > 1) Text("≡ 를 끌어 순서 변경", fontSize = 12.sp, color = TextSub)
            }

            if (order.isEmpty()) {
                Text(
                    "곡이 없습니다. ‘곡 추가’를 눌러 담아 보세요.",
                    Modifier.fillMaxWidth().padding(32.dp), color = TextSub, fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }

            LazyColumn(Modifier.fillMaxSize(), state = listState) {
                itemsIndexed(order, key = { _, it -> it.entrySongId }) { index, item ->
                    ReorderableItem(reorderState, key = item.entrySongId, enabled = custom) { dragging ->
                        val playing = item.song.id == pb.currentId
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .then(if (dragging) Modifier.shadow(8.dp, RoundedCornerShape(12.dp)) else Modifier)
                                .background(if (dragging) Surface2 else if (playing) Surface1 else Bg)
                                .clickable { vm.playFrom(songs, index, detail.name) }
                                .height(62.dp)
                                .padding(start = if (custom) 4.dp else 16.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (custom) {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier.draggableHandle(
                                        onDragStopped = { vm.reorderPlaylist(playlistId, order.toList()) },
                                    ),
                                ) { Icon(Icons.Rounded.DragHandle, "순서 변경", tint = TextSub) }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.song.title, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                                    color = if (playing) Accent else TextMain,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${formatDuration(item.song.durationMs)} · ${formatSize(item.song.sizeBytes)}",
                                    fontSize = 12.sp, color = TextSub,
                                )
                            }
                            IconButton(onClick = { vm.removeFromPlaylist(playlistId, item) }) {
                                Icon(Icons.Rounded.RemoveCircleOutline, "${item.song.title} 플레이리스트에서 빼기", tint = TextSub)
                            }
                        }
                    }
                }
            }
        }
    }

    if (renaming) {
        NameDialog("이름 변경", detail.name, "변경", onConfirm = { vm.renamePlaylist(playlistId, it); renaming = false }, onDismiss = { renaming = false })
    }
    if (deleting) {
        DeleteDialog(detail.name, onConfirm = { deleting = false; vm.deletePlaylist(playlistId) }, onDismiss = { deleting = false })
    }
    if (sorting) {
        PlaylistSortSheet(
            initialKey = detail.sortKey, initialAscending = detail.ascending,
            onApply = { k, asc -> vm.setPlaylistSort(playlistId, k, asc, order.toList()); sorting = false },
            onDismiss = { sorting = false },
        )
    }
}

// ───────────────────────── 곡 추가 (선택 화면) ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongPickerScreen(vm: MusicViewModel, playlistId: Long, onDone: () -> Unit) {
    val detail by remember(playlistId) { vm.playlistDetail(playlistId) }.collectAsStateWithLifecycle(null)
    val songs by vm.sortedSongs.collectAsStateWithLifecycle()
    val existing = remember(detail) { detail?.items?.map { it.song.id }?.toSet() ?: emptySet() }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    val addable = songs.filter { it.id !in existing }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.Rounded.Close, "닫기") } },
                title = {
                    Column {
                        Text("곡 추가", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(detail?.name ?: "", fontSize = 12.sp, color = TextSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    val all = addable.isNotEmpty() && selected.size == addable.size
                    TextButton(onClick = { selected = if (all) emptySet() else addable.map { it.id }.toSet() }) {
                        Text(if (all) "선택 해제" else "전체 선택", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface1),
            )
        },
        bottomBar = {
            Surface(color = Surface1) {
                Button(
                    onClick = {
                        detail?.let { d -> vm.addToPlaylist(d.id, d.name, songs.filter { it.id in selected }) }
                        onDone()
                    },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) { Text("${selected.size}곡 추가", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            items(songs, key = { it.id }) { s ->
                val already = s.id in existing
                val checked = already || s.id in selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = checked, enabled = !already, role = Role.Checkbox,
                            onClick = { selected = if (s.id in selected) selected - s.id else selected + s.id },
                        )
                        .background(if (s.id in selected) Surface1 else Color.Transparent)
                        .height(64.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked, onCheckedChange = null, enabled = !already,
                        colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = OnAccent),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            s.title, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                            color = if (already) TextSub else TextMain, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(if (already) "이미 추가됨" else s.metaLine(), fontSize = 12.sp, color = TextSub, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ───────────────────────── 시트 · 다이얼로그 ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<PlaylistSummary>,
    songCount: Int,
    onPick: (PlaylistSummary) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Surface1) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            Text("플레이리스트에 추가", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
            Text("${songCount}곡", fontSize = 13.sp, color = TextSub, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { creating = true }.height(56.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Surface2),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Add, null, tint = Accent) }
                Spacer(Modifier.width(14.dp))
                Text("새 플레이리스트 만들기", color = Accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(playlists, key = { it.id }) { p ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(p) }.height(56.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlaylistIcon(40)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${p.count}곡", fontSize = 12.sp, color = TextSub)
                        }
                    }
                }
            }
        }
    }
    if (creating) {
        NameDialog("새 플레이리스트", "", "만들고 추가", onConfirm = { creating = false; onCreate(it) }, onDismiss = { creating = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistSortSheet(
    initialKey: SortKey?,
    initialAscending: Boolean,
    onApply: (SortKey?, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var key by remember { mutableStateOf(initialKey) }
    var asc by remember { mutableStateOf(initialAscending) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surface1,
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Text("플레이리스트 정렬", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.selectableGroup()) {
                val options: List<Pair<SortKey?, Pair<String, String>>> =
                    listOf<Pair<SortKey?, Pair<String, String>>>(null to ("사용자 지정 순서" to "직접 끌어서 정한 순서")) +
                        SortKey.entries.map { it to (it.label to it.desc) }
                options.forEach { (k, text) ->
                    Row(
                        Modifier.fillMaxWidth().height(56.dp)
                            .selectable(selected = k == key, onClick = { key = k }, role = Role.RadioButton),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = k == key, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Accent))
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(text.first, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(text.second, fontSize = 12.sp, color = TextSub)
                        }
                    }
                }
            }
            key?.let { k ->
                Spacer(Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = Surface2) {
                    Row(Modifier.padding(4.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DirOption("오름차순", k.ascHint, asc, Modifier.weight(1f)) { asc = true }
                        DirOption("내림차순", k.descHint, !asc, Modifier.weight(1f)) { asc = false }
                    }
                }
            }
            if (initialKey != null && key == null) {
                Text(
                    "지금 보이는 순서가 사용자 지정 순서로 저장됩니다.",
                    fontSize = 12.sp, color = TextSub, modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { onApply(key, asc) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) { Text("적용", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun DirOption(label: String, hint: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(52.dp).selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) Color(0xFF3A4046) else Color.Transparent,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (selected) TextMain else TextSub)
            Text(hint, fontSize = 11.sp, color = if (selected) TextMain else TextSub)
        }
    }
}

@Composable
fun NameDialog(title: String, initial: String, confirmLabel: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it.take(50) },
                singleLine = true, label = { Text("이름") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) { Text(confirmLabel, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
private fun DeleteDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        title = { Text("플레이리스트 삭제") },
        text = { Text("‘$name’ 플레이리스트를 삭제할까요?\n음악 파일은 지워지지 않습니다.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("삭제", color = Danger, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}
