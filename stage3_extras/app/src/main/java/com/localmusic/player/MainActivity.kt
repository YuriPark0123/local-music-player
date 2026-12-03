package com.localmusic.player

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import com.localmusic.player.ui.FolderDetailScreen
import com.localmusic.player.ui.MiniPlayer
import com.localmusic.player.ui.PlaylistDetailScreen
import com.localmusic.player.ui.SongPickerScreen
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.localmusic.player.ui.Bg
import com.localmusic.player.ui.LibraryScreen
import com.localmusic.player.ui.LocalMusicTheme
import com.localmusic.player.ui.MusicViewModel
import com.localmusic.player.ui.NowPlayingScreen
import com.localmusic.player.ui.TextSub

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { LocalMusicTheme { MusicApp() } }
    }
}

private val audioPermission =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun requestedPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        arrayOf(audioPermission, Manifest.permission.POST_NOTIFICATIONS)
    else arrayOf(audioPermission)

private fun hasAudioPermission(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, audioPermission) == PackageManager.PERMISSION_GRANTED

@Composable
fun MusicApp(vm: MusicViewModel = viewModel()) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(hasAudioPermission(ctx)) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasAudioPermission(ctx)
    }

    LaunchedEffect(Unit) {
        if (!granted && !asked) { asked = true; launcher.launch(requestedPermissions()) }
    }
    LaunchedEffect(granted) { if (granted) vm.refresh() }

    Surface(Modifier.fillMaxSize(), color = Bg) {
        if (!granted) {
            PermissionScreen(
                onRequest = { launcher.launch(requestedPermissions()) },
                onOpenSettings = {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
                    )
                },
                onRecheck = { granted = hasAudioPermission(ctx) },
            )
        } else {
            MainScaffold(vm)
        }
    }
}

@Composable
private fun MainScaffold(vm: MusicViewModel) {
    val nav = rememberNavController()
    val pb by vm.playback.collectAsStateWithLifecycle()
    val byId by vm.songById.collectAsStateWithLifecycle()
    val queueLabel by vm.queueLabel.collectAsStateWithLifecycle()
    val current = pb.currentId?.let { byId[it] }
    val snackbar = remember { SnackbarHostState() }
    var nowPlayingOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.messages.collect { m ->
            snackbar.currentSnackbarData?.dismiss()
            launch {
                val r = snackbar.showSnackbar(m.text, m.actionLabel, duration = SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) m.action?.invoke()
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Bg,
            contentWindowInsets = WindowInsets(0),
            snackbarHost = {
                SnackbarHost(snackbar, if (current == null) Modifier.navigationBarsPadding() else Modifier)
            },
            bottomBar = {
                if (current != null) {
                    MiniPlayer(current, pb, queueLabel, { nowPlayingOpen = true }, vm::togglePlay, vm::next)
                }
            },
        ) { inner ->
            NavHost(
                navController = nav,
                startDestination = "library",
                modifier = Modifier.padding(inner).consumeWindowInsets(inner),
            ) {
                composable("library") {
                    LibraryScreen(
                        vm,
                        onOpenPlaylist = { id -> nav.navigate("playlist/$id") },
                        onOpenFolder = { path -> nav.navigate("folder/" + Uri.encode(path)) },
                    )
                }
                composable("folder/{path}") { entry ->
                    val path = entry.arguments?.getString("path") ?: "/"
                    FolderDetailScreen(vm, path, onBack = { nav.popBackStack() })
                }
                composable("playlist/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                    val id = entry.arguments!!.getLong("id")
                    PlaylistDetailScreen(
                        vm, id,
                        onBack = { nav.popBackStack("library", inclusive = false) },
                        onAddSongs = { nav.navigate("picker/$id") },
                    )
                }
                composable("picker/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
                    SongPickerScreen(vm, entry.arguments!!.getLong("id"), onDone = { nav.popBackStack() })
                }
            }
        }

        AnimatedVisibility(
            visible = nowPlayingOpen,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            NowPlayingScreen(vm, onClose = { nowPlayingOpen = false })
        }
        BackHandler(enabled = nowPlayingOpen) { nowPlayingOpen = false }
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit, onOpenSettings: () -> Unit, onRecheck: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("오디오 파일 접근 권한이 필요합니다", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                "기기에 저장된 음악·녹음 파일 목록을 읽어 오기 위해 사용합니다.",
                color = TextSub, textAlign = TextAlign.Center,
            )
            Button(onClick = onRequest) { Text("권한 허용") }
            TextButton(onClick = onOpenSettings) { Text("설정에서 직접 허용") }
            TextButton(onClick = onRecheck) { Text("허용했어요, 다시 확인") }
        }
    }
}
