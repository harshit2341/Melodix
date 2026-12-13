package com.melodix.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.media.MediaMetadataRetriever
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import coil.compose.AsyncImage
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.VideoView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.melodix.access.GuestAccessStore
import com.melodix.auth.AuthRepository
import com.melodix.data.local.FavouriteEntity
import com.melodix.data.local.LocalAudioEntity
import com.melodix.data.local.LibrarySearchPolicy
import com.melodix.data.local.LibraryMetadataPolicy
import com.melodix.data.local.LibraryGraph
import com.melodix.data.local.PlaylistEntity
import com.melodix.data.local.PlaylistTrackEntity
import com.melodix.data.local.RecentlyPlayedEntity
import com.melodix.settings.ThemeStore
import com.melodix.settings.PlaybackPreferencesStore
import com.melodix.settings.PlaybackSpeedPolicy
import com.melodix.settings.PlaybackQueueStore
import com.melodix.settings.PlaybackQueuePolicy
import com.melodix.settings.SavedPlaybackQueue
import com.melodix.settings.SavedQueueItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOf
import java.util.concurrent.Executor
import kotlinx.coroutines.launch
import kotlinx.coroutines.awaitCancellation
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

private val Muted = Color(0xFFB8B8B8)

private data class LocalAudioTrack(val id: String, val title: String, val uri: Uri, val artist: String? = null, val album: String? = null, val genre: String? = null)
private data class AudioMetadata(val title: String, val artist: String?, val album: String?, val genre: String?)
private data class QueueTrack(val index: Int, val title: String, val artist: String, val isCurrent: Boolean)

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    // Compose observes this so controls recompose as soon as the MediaController connects.
    private var controller by mutableStateOf<MediaController?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = SessionToken(this, ComponentName(this, MelodixPlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            try { controller = controllerFuture?.get() } catch (_: Exception) { }
        }, Executor { command -> runOnUiThread(command) })

        val repository = LibraryGraph.repository(applicationContext)
        val guestAccess = GuestAccessStore(applicationContext)
        val themeStore = ThemeStore(applicationContext)
        val playbackPreferencesStore = PlaybackPreferencesStore(applicationContext)
        val playbackQueueStore = PlaybackQueueStore(applicationContext)
        setContent {
            MelodixLaunchGate {
                MelodixHome(
                    repository = repository,
                    guestAccess = guestAccess,
                    themeStore = themeStore,
                    playbackPreferencesStore = playbackPreferencesStore,
                    playbackQueueStore = playbackQueueStore,
                    playerProvider = { controller },
                    resolveName = ::displayName,
                    readMetadata = ::readAudioMetadata,
                    persistUriPermission = ::persistUriPermission
                )
            }
        }
    }

    private fun persistUriPermission(uri: Uri) {
        runCatching { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Selected audio"
    }

    private fun readAudioMetadata(uri: Uri, fallbackTitle: String): AudioMetadata {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(this, uri)
            fun value(key: Int): String? = retriever.extractMetadata(key)?.trim()?.takeIf { it.isNotEmpty() }
            AudioMetadata(
                title = value(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: fallbackTitle.substringBeforeLast('.', fallbackTitle),
                artist = value(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: value(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST),
                album = value(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                genre = value(MediaMetadataRetriever.METADATA_KEY_GENRE)
            )
        } catch (_: Exception) {
            AudioMetadata(fallbackTitle.substringBeforeLast('.', fallbackTitle), null, null, null)
        } finally {
            runCatching { retriever.release() }
        }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        super.onDestroy()
    }
}

/** Converts Media3 failures into concise, actionable messages for listeners. */
private fun playbackErrorGuidance(error: androidx.media3.common.PlaybackException): String {
    val details = generateSequence<Throwable>(error) { it.cause }
        .mapNotNull { it.message }
        .joinToString(" ")
    return PlaybackErrorPolicy.guidance(error.errorCode, details)
}


@Composable
@Suppress("InlinedApi")
private fun MelodixLaunchGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val introResourceId = remember {
        R.raw.melodix_intro
    }
    // This state is fresh on a new launcher entry and saved across Activity recreation.
    var introFinished by rememberSaveable { mutableStateOf(false) }
    val showIntro = IntroLaunchPolicy.shouldPlay(introFinished, introResourceId != 0)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Playback remains available if notifications are declined. */ }

    LaunchedEffect(showIntro) {
        if (!showIntro && NotificationPermissionPolicy.shouldRequest(
                Build.VERSION.SDK_INT,
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            )) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (showIntro) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                VideoView(viewContext).apply {
                    setVideoURI(Uri.parse("android.resource://${viewContext.packageName}/$introResourceId"))
                    setOnPreparedListener { mediaPlayer ->
                        mediaPlayer.setVolume(1f, 1f)
                        start()
                    }
                    setOnCompletionListener { introFinished = true }
                    setOnErrorListener { _, _, _ -> introFinished = true; true }
                }
            }
        )
    } else {
        content()
    }
}

@Composable
private fun MelodixHome(
    repository: com.melodix.data.local.LibraryRepository,
    guestAccess: GuestAccessStore,
    themeStore: ThemeStore,
    playbackPreferencesStore: PlaybackPreferencesStore,
    playbackQueueStore: PlaybackQueueStore,
    playerProvider: () -> MediaController?,
    resolveName: (Uri) -> String,
    readMetadata: (Uri, String) -> AudioMetadata,
    persistUriPermission: (Uri) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val authRepository = remember { runCatching { AuthRepository() }.getOrNull() }
    var accountEmail by remember { mutableStateOf(authRepository?.currentUser?.email) }
    val playlists by repository.playlists().collectAsState(initial = emptyList())
    val favourites by repository.favourites().collectAsState(initial = emptyList())
    val recent by repository.recentlyPlayed().collectAsState(initial = emptyList())
    val guestCount by guestAccess.distinctGuestTracksPlayed.collectAsState(initial = 0)
    val selectedTheme by themeStore.selectedTheme.collectAsState(initial = "Luxury Gold")
    val playbackPreferences by playbackPreferencesStore.preferences.collectAsState(initial = com.melodix.settings.PlaybackPreferences())
    var selectedTrack by remember { mutableStateOf<RecentlyPlayedEntity?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    val shuffle = playbackPreferences.shuffleEnabled
    val repeatOne = playbackPreferences.repeatOneEnabled
    val vibeAutoplayEnabled = playbackPreferences.vibeAutoplayEnabled
    val playbackSpeed = playbackPreferences.playbackSpeed
    var currentPosition by remember { mutableFloatStateOf(0f) }
    var duration by remember { mutableFloatStateOf(0f) }
    var artworkBytes by remember { mutableStateOf<ByteArray?>(null) }
    var currentAlbum by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableStateOf("Home") }
    val savedLocalAudio by repository.localAudio().collectAsState(initial = emptyList())
    val localLibrary = savedLocalAudio.map { LocalAudioTrack(it.trackId, it.title, Uri.parse(it.mediaUri), it.artist, it.album, it.genre) }
    var libraryScanStatuses by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var isLibraryScanning by remember { mutableStateOf(false) }
    var isRefreshingMetadata by remember { mutableStateOf(false) }
    var libraryQuery by remember { mutableStateOf("") }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    val selectedPlaylistTracksFlow = remember(selectedPlaylistId) {
        selectedPlaylistId?.let { repository.playlistTracks(it) } ?: flowOf(emptyList<PlaylistTrackEntity>())
    }
    val selectedPlaylistTracks by selectedPlaylistTracksFlow.collectAsState(initial = emptyList())
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var renamingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var isSeeking by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var sleepTimerJob by remember { mutableStateOf<Job?>(null) }
    var queueSnapshot by remember { mutableStateOf<List<QueueTrack>>(emptyList()) }
    val accountId = remember(accountEmail, authRepository) { authRepository?.currentUser?.uid }
    var previousQueueAccountId by remember { mutableStateOf(accountId) }
    var activeQueueAccountId by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val player = playerProvider()
            if (player == null) {
                notice = "Player is connecting. Please try again in a moment."
                return@launch
            }
            persistUriPermission(uri)
            // Registration is determined from Firebase when configured; without an account, guest rules apply.
            val registered = authRepository?.currentUser != null
            val trackId = uri.toString()
            if (!guestAccess.tryReserveTrackStart(trackId, registered)) {
                notice = "Guest limit reached (15 tracks). Sign in or create an account to continue."
                return@launch
            }
            runCatching {
                val metadata = readMetadata(uri, resolveName(uri))
                val item = MediaItem.Builder().setUri(uri).setMediaMetadata(
                    MediaMetadata.Builder().setTitle(metadata.title).setArtist(metadata.artist ?: "Unknown artist").setAlbumTitle(metadata.album).build()
                ).build()
                player.setMediaItem(item)
                player.prepare()
                if (!guestAccess.tryRecordTrackStart(trackId, registered)) {
                    player.pause()
                    notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                    return@runCatching
                }
                player.play()
                val track = RecentlyPlayedEntity(trackId, metadata.title, metadata.artist ?: "Unknown artist", null, uri.toString())
                repository.recordPlay(track)
                selectedTrack = track
                isPlaying = true
                notice = "Playing ${metadata.title}"
            }.onFailure { notice = "Couldn't open this audio file: ${it.localizedMessage ?: "unsupported file"}" }
        }
    }

    var coverTargetPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val target = coverTargetPlaylist
        coverTargetPlaylist = null
        if (uri != null && target != null) {
            runCatching {
                persistUriPermission(uri)
                scope.launch {
                    repository.updatePlaylistCover(target.id, uri.toString())
                    notice = "Cover updated for ${target.name}"
                }
            }.onFailure { notice = "Couldn't save playlist cover: ${it.localizedMessage ?: "unknown error"}" }
        }
    }

    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            uris.distinctBy { it.toString() }.forEach(persistUriPermission)
            val existingByUri = savedLocalAudio.associateBy { it.mediaUri }
            val imported = withContext(Dispatchers.IO) {
                uris.distinctBy { it.toString() }.mapNotNull { uri ->
                    runCatching {
                        val old = existingByUri[uri.toString()]
                        val metadata = readMetadata(uri, old?.title ?: resolveName(uri))
                        LocalAudioEntity(
                            trackId = uri.toString(),
                            title = metadata.title.ifBlank { old?.title ?: resolveName(uri) },
                            mediaUri = uri.toString(),
                            addedAt = old?.addedAt ?: System.currentTimeMillis(),
                            artist = metadata.artist ?: old?.artist,
                            album = metadata.album ?: old?.album,
                            genre = metadata.genre ?: old?.genre
                        )
                    }.getOrNull()
                }
            }
            if (imported.isNotEmpty()) {
                runCatching { repository.saveLocalAudio(imported) }
                    .onSuccess {
                        libraryScanStatuses = libraryScanStatuses - imported.map { it.trackId }.toSet()
                        val refreshed = imported.count { it.trackId in existingByUri }
                        val added = imported.size - refreshed
                        notice = "Library updated: $added new · $refreshed existing file(s) refreshed"
                    }
                    .onFailure { notice = "Couldn't update library: ${it.localizedMessage ?: "unknown error"}" }
            } else notice = "No readable audio files were imported."
        }
    }

    // Preserve an already-running service queue on Activity recreation; clear only on identity changes.
    LaunchedEffect(accountId) {
        val accountChanged = previousQueueAccountId != accountId
        activeQueueAccountId = null
        var player: MediaController? = null
        while (player == null) {
            player = playerProvider()
            if (player == null) delay(250)
        }
        val activePlayer = player
        runCatching {
            if (accountChanged) {
                activePlayer.stop()
                activePlayer.clearMediaItems()
            }
            if (activePlayer.mediaItemCount == 0 && accountId != null) {
                playbackQueueStore.load(accountId)?.takeIf { it.items.isNotEmpty() }?.let { saved ->
                    val items = playbackQueueStore.toMediaItems(saved)
                    if (items.isNotEmpty()) {
                        activePlayer.setMediaItems(items, saved.currentIndex, saved.positionMs)
                        activePlayer.prepare()
                        // Restore the queue without unexpectedly starting audio after app launch.
                        activePlayer.pause()
                    }
                }
            }
            previousQueueAccountId = accountId
            activeQueueAccountId = accountId
        }.onFailure {
            activeQueueAccountId = null
            notice = "Saved queue could not be restored. Re-import any unavailable files."
        }
    }

    // Persist queue structure, current item and playback position periodically.
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            val player = playerProvider()
            val currentAccountId = authRepository?.currentUser?.uid
            if (player != null && currentAccountId != null && currentAccountId == activeQueueAccountId) {
                val candidates = (0 until player.mediaItemCount).map { index ->
                    val media = player.getMediaItemAt(index)
                    val uri = media.localConfiguration?.uri?.toString()
                    if (uri.isNullOrBlank()) null else SavedQueueItem(
                        uri, media.mediaMetadata.title?.toString() ?: "Unknown track",
                        media.mediaMetadata.artist?.toString() ?: "Unknown artist",
                        media.mediaMetadata.albumTitle?.toString()
                    )
                }
                val snapshot = PlaybackQueuePolicy.snapshot(
                    candidates, player.currentMediaItemIndex, player.currentPosition
                )
                runCatching { playbackQueueStore.save(currentAccountId, snapshot) }
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val player = playerProvider()
            if (player != null) {
                isPlaying = player.isPlaying
                duration = player.duration.takeIf { it > 0 }?.toFloat() ?: 0f
                val activeMediaUri = player.currentMediaItem?.localConfiguration?.uri?.toString()
                if (!activeMediaUri.isNullOrBlank() && activeMediaUri != selectedTrack?.mediaUri) {
                    val metadata = player.mediaMetadata
                    selectedTrack = RecentlyPlayedEntity(
                        trackId = activeMediaUri,
                        title = metadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown track",
                        artist = metadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown artist",
                        artworkUri = null,
                        mediaUri = activeMediaUri
                    )
                }
                artworkBytes = player.mediaMetadata.artworkData
                currentAlbum = player.mediaMetadata.albumTitle?.toString()?.takeIf { it.isNotBlank() }
                if (!isSeeking) currentPosition = player.currentPosition.coerceAtLeast(0).toFloat()
                queueSnapshot = (0 until player.mediaItemCount).map { index ->
                    val metadata = player.getMediaItemAt(index).mediaMetadata
                    QueueTrack(index, metadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown track",
                        metadata.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown artist",
                        index == player.currentMediaItemIndex)
                }
            }
            delay(500)
        }
    }

    LaunchedEffect(playbackPreferences.equalizerPreset) {
        MelodixPlaybackService.applyEqualizerPreset(playbackPreferences.equalizerPreset)
    }

    LaunchedEffect(playbackPreferences, playerProvider()) {
        playerProvider()?.let { player ->
            player.shuffleModeEnabled = playbackPreferences.shuffleEnabled
            player.repeatMode = if (playbackPreferences.repeatOneEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            player.playbackParameters = PlaybackParameters(playbackPreferences.playbackSpeed, 1.0f)
            // Re-apply the saved device equalizer profile whenever the controller reconnects.
            MelodixPlaybackService.applyEqualizerPreset(playbackPreferences.equalizerPreset)
        }
    }

    // Re-attach when the asynchronously connected MediaController becomes available.
    DisposableEffect(playerProvider()) {
        val player = playerProvider()
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                notice = playbackErrorGuidance(error)
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    // Record every playlist track as it becomes current, not just the first selection.
    LaunchedEffect(Unit) {
        var activePlayer: MediaController? = null
        while (activePlayer == null) {
            activePlayer = playerProvider()
            if (activePlayer == null) delay(250)
        }
        val connectedPlayer = activePlayer
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (!HistoryTransitionPolicy.shouldRecord(reason)) return
                val item = mediaItem ?: return
                val uri = item.localConfiguration?.uri?.toString() ?: return
                val trackId = item.mediaId.removePrefix("playlist:").takeIf { item.mediaId.startsWith("playlist:") } ?: uri
                val title = item.mediaMetadata.title?.toString() ?: "Unknown track"
                val artist = item.mediaMetadata.artist?.toString()
                val registered = authRepository?.currentUser != null
                scope.launch {
                    // Record only when a track actually enters playback; preflight checks do not consume quota.
                    if (!guestAccess.tryRecordTrackStart(trackId, registered)) {
                        connectedPlayer.pause()
                        notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                        return@launch
                    }
                    val historyItem = RecentlyPlayedEntity(trackId, title, artist, null, uri)
                    repository.recordPlay(historyItem)
                    selectedTrack = historyItem
                }
            }
        }
        connectedPlayer.addListener(listener)
        try { awaitCancellation() } finally { connectedPlayer.removeListener(listener) }
    }

    // Vibe Match Autoplay: when a local track ends, choose the closest available
    // title-keyword/mood match from the user's imported library. This is deliberately
    // local-only; it does not claim to understand audio acoustically or fetch licensed streams.
    LaunchedEffect(localLibrary, recent, vibeAutoplayEnabled, accountEmail) {
        var player: MediaController? = null
        while (player == null) {
            player = playerProvider()
            if (player == null) delay(250)
        }
        val activePlayer = player
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState != Player.STATE_ENDED || !vibeAutoplayEnabled) return
                // Playlist playback owns its queue; do not replace it with a single Vibe Match item.
                if (activePlayer.currentMediaItem?.mediaId?.startsWith("playlist:") == true) return
                val currentId = activePlayer.currentMediaItem?.localConfiguration?.uri?.toString()
                val recentlyPlayedIds = recent.take(8).map { it.trackId }.toSet()
                val candidate = chooseVibeMatch(localLibrary, currentId, recentlyPlayedIds) ?: return
                val registered = accountEmail != null || authRepository?.currentUser != null
                scope.launch {
                    if (!guestAccess.tryReserveTrackStart(candidate.id, registered)) {
                        notice = "Vibe Autoplay paused — guest limit reached. Sign in to keep listening."
                        return@launch
                    }
                    runCatching {
                        val item = MediaItem.Builder().setUri(candidate.uri).setMediaMetadata(
                            MediaMetadata.Builder().setTitle(candidate.title).setArtist(candidate.artist ?: "Unknown artist").setAlbumTitle(candidate.album).build()
                        ).build()
                        activePlayer.setMediaItem(item)
                        activePlayer.prepare()
                        if (!guestAccess.tryRecordTrackStart(candidate.id, registered)) {
                            activePlayer.pause()
                            notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                            return@runCatching
                        }
                        activePlayer.play()
                        val historyItem = RecentlyPlayedEntity(candidate.id, candidate.title, candidate.artist ?: "Unknown artist", null, candidate.uri.toString())
                        repository.recordPlay(historyItem)
                        selectedTrack = historyItem
                        isPlaying = true
                        notice = "Vibe Match Autoplay · ${candidate.title}"
                    }.onFailure { notice = "Couldn't autoplay the next vibe: ${it.localizedMessage ?: "file unavailable"}" }
                }
            }
        }
        activePlayer.addListener(listener)
        try { awaitCancellation() } finally { activePlayer.removeListener(listener) }
    }

    val palette = themePalette(selectedTheme)
    val colors = if (selectedTheme == "Minimal White") {
        lightColorScheme(primary = palette.accent, onPrimary = Color.White, secondary = palette.accent,
            background = palette.background, surface = palette.surface, onSurface = Color(0xFF202020))
    } else {
        darkColorScheme(primary = palette.accent, onPrimary = Color(0xFF101010), secondary = palette.accent,
            background = palette.background, surface = palette.surface, onSurface = Color.White)
    }
    MaterialTheme(colorScheme = colors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onSurface) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(painter = painterResource(id = com.melodix.app.R.drawable.melodix_brand), contentDescription = "Melodix logo", modifier = Modifier.height(42.dp))
                        Column {
                            Text("MELODIX", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                            Text("Feel Every Beat", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(if (accountEmail != null) "SIGNED IN" else "GUEST  $guestCount/15", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home", "Discover", "Library", "Queue", "Playlists", "Favourites", "History", "Account", "Themes").forEach { tab ->
                        val chosen = activeTab == tab
                        Text(
                            tab,
                            color = if (chosen) MaterialTheme.colorScheme.onPrimary else Muted,
                            modifier = Modifier.background(if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                                .clickable { activeTab = tab }.padding(horizontal = 12.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                when (activeTab) {
                    "Discover" -> DiscoverContent(
                        localTracks = localLibrary,
                        recentTracks = recent,
                        favouriteTracks = favourites,
                        onPlayLocal = { track -> scope.launch {
                            val registered = authRepository?.currentUser != null
                            if (!guestAccess.tryReserveTrackStart(track.id, registered)) {
                                notice = "Guest limit reached (15 tracks). Sign in to continue."
                            } else playerProvider()?.let { player -> runCatching {
                                val playable = if (registered) localLibrary else listOf(track)
                                val items = playable.map { audio -> MediaItem.Builder().setUri(audio.uri).setMediaMetadata(
                                    MediaMetadata.Builder().setTitle(audio.title).setArtist(audio.artist ?: "Unknown artist").setAlbumTitle(audio.album).build()
                                ).build() }
                                player.setMediaItems(items, playable.indexOfFirst { it.id == track.id }.coerceAtLeast(0), 0L)
                                player.prepare()
                                if (!guestAccess.tryRecordTrackStart(track.id, registered)) {
                                    player.pause()
                                    notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                                    return@runCatching
                                }
                                player.play()
                                val entry = RecentlyPlayedEntity(track.id, track.title, track.artist ?: "Unknown artist", null, track.uri.toString())
                                repository.recordPlay(entry); selectedTrack = entry; isPlaying = true
                                notice = "Playing ${track.title}"
                            }.onFailure { notice = "Couldn't play this track: ${it.localizedMessage ?: "unsupported file"}" } }
                        } },
                        onPlayRecent = { track -> scope.launch {
                            val registered = authRepository?.currentUser != null
                            if (!guestAccess.tryReserveTrackStart(track.trackId, registered)) notice = "Guest limit reached (15 tracks). Sign in to continue."
                            else playerProvider()?.let { player -> runCatching {
                                val item = MediaItem.Builder().setUri(Uri.parse(track.mediaUri)).setMediaMetadata(
                                    MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist ?: "Unknown artist").build()
                                ).build()
                                player.setMediaItem(item); player.prepare()
                                if (!guestAccess.tryRecordTrackStart(track.trackId, registered)) {
                                    player.pause()
                                    notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                                    return@runCatching
                                }
                                player.play()
                                repository.recordPlay(track); selectedTrack = track; isPlaying = true
                                notice = "Playing ${track.title}"
                            }.onFailure { notice = "This audio file may need to be re-imported." } }
                        } }
                    )
                    "Home" -> HomeContent(
                        localTracks = localLibrary,
                        recentTracks = recent,
                        onPlayRecommended = { track -> scope.launch {
                            val registered = authRepository?.currentUser != null
                            if (!guestAccess.tryReserveTrackStart(track.id, registered)) {
                                notice = "Guest limit reached (15 tracks). Sign in to continue."
                            } else playerProvider()?.let { player -> runCatching {
                                val playable = if (registered) localLibrary else listOf(track)
                                val items = playable.map { audio -> MediaItem.Builder().setUri(audio.uri).setMediaMetadata(
                                    MediaMetadata.Builder().setTitle(audio.title).setArtist(audio.artist ?: "Unknown artist").setAlbumTitle(audio.album).build()
                                ).build() }
                                player.setMediaItems(items, playable.indexOfFirst { it.id == track.id }.coerceAtLeast(0), 0L)
                                player.prepare()
                                if (!guestAccess.tryRecordTrackStart(track.id, registered)) {
                                    player.pause()
                                    notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                                    return@runCatching
                                }
                                player.play()
                                val entry = RecentlyPlayedEntity(track.id, track.title, track.artist ?: "Unknown artist", null, track.uri.toString())
                                repository.recordPlay(entry); selectedTrack = entry; isPlaying = true
                                notice = "Playing ${track.title}"
                            }.onFailure { notice = "Couldn't play this track: ${it.localizedMessage ?: "unsupported file"}" } }
                        } },
                        selectedTrack = selectedTrack,
                        artworkBytes = artworkBytes,
                        albumTitle = currentAlbum,
                        queueCount = queueSnapshot.size,
                        queuePreview = queueSnapshot.filter { !it.isCurrent }.take(3),
                        onOpenQueue = { activeTab = "Queue" },
                        onPlayQueuedTrack = { index -> scope.launch {
                            val player = playerProvider()
                            if (player == null || index !in 0 until player.mediaItemCount) return@launch
                            val item = player.getMediaItemAt(index)
                            val uri = item.localConfiguration?.uri?.toString()
                            val trackId = item.mediaId.removePrefix("playlist:").takeIf { item.mediaId.startsWith("playlist:") } ?: uri
                            val registered = authRepository?.currentUser != null
                            if (trackId == null) {
                                notice = "This queue item is unavailable. Re-import the track."
                            } else if (!guestAccess.tryReserveTrackStart(trackId, registered)) {
                                notice = "Guest limit reached (15 tracks). Sign in to continue."
                            } else {
                                player.seekToDefaultPosition(index)
                                player.play()
                            }
                        } },
                        isPlaying = isPlaying,
                        currentPosition = currentPosition,
                        duration = duration,
                        isFavourite = selectedTrack?.let { track -> favourites.any { it.trackId == track.trackId } } == true,
                        onChoose = { picker.launch(arrayOf("audio/*")) },
                        onTogglePlay = {
                            playerProvider()?.let { player -> if (player.isPlaying) player.pause() else player.play() }
                        },
                        onPrevious = { playerProvider()?.seekToPreviousMediaItem() },
                        onNext = { playerProvider()?.seekToNextMediaItem() },
                        onSeekStart = { isSeeking = true },
                        onSeek = { currentPosition = it },
                        onSeekEnd = {
                            playerProvider()?.let { player ->
                                val target = PlaybackSeekPolicy.clamp(currentPosition.toLong(), player.duration)
                                player.seekTo(target)
                                currentPosition = target.toFloat()
                            }
                            isSeeking = false
                        },
                        playbackSpeed = playbackSpeed,
                        onPlaybackSpeed = { speed -> scope.launch { playbackPreferencesStore.setPlaybackSpeed(speed) } },
                        onSeekBy = { deltaMs ->
                            playerProvider()?.let { player ->
                                val target = PlaybackSeekPolicy.target(player.currentPosition, player.duration, deltaMs)
                                player.seekTo(target)
                                currentPosition = target.toFloat()
                            }
                        },
                        onFavourite = {
                            selectedTrack?.let { track -> scope.launch {
                                if (favourites.any { it.trackId == track.trackId }) repository.removeFavourite(track.trackId)
                                else repository.addFavourite(FavouriteEntity(track.trackId, track.title, track.artist, track.artworkUri, track.mediaUri))
                            } }
                        },
                        shuffle = shuffle,
                        repeatOne = repeatOne,
                        onShuffle = { val enabled = !shuffle; scope.launch { playbackPreferencesStore.setShuffleEnabled(enabled) }; playerProvider()?.shuffleModeEnabled = enabled },
                        onRepeat = { val enabled = !repeatOne; scope.launch { playbackPreferencesStore.setRepeatOneEnabled(enabled) }; playerProvider()?.repeatMode = if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF },
                        onSleepTimer = { showSleepTimer = true },
                        vibeAutoplayEnabled = vibeAutoplayEnabled,
                        onVibeAutoplay = { scope.launch { playbackPreferencesStore.setVibeAutoplayEnabled(!vibeAutoplayEnabled) } },
                        equalizerPreset = playbackPreferences.equalizerPreset,
                        onEqualizerPreset = { preset ->
                            scope.launch { playbackPreferencesStore.setEqualizerPreset(preset) }
                            MelodixPlaybackService.applyEqualizerPreset(preset)
                        }
                    )
                    "Library" -> LibraryContent(
                        tracks = localLibrary,
                        playCounts = recent.associate { it.trackId to it.playCount },
                        query = libraryQuery,
                        onQueryChanged = { libraryQuery = it },
                        onImport = { multiPicker.launch(arrayOf("audio/*")) },
                        scanStatuses = libraryScanStatuses,
                        isScanning = isLibraryScanning,
                        isRefreshingMetadata = isRefreshingMetadata,
                        onRefreshMetadata = {
                            if (!isRefreshingMetadata && localLibrary.isNotEmpty()) scope.launch {
                                isRefreshingMetadata = true
                                try {
                                    val existingByUri = savedLocalAudio.associateBy { it.mediaUri }
                                    val refreshed = withContext(Dispatchers.IO) {
                                        localLibrary.mapNotNull { track ->
                                            runCatching {
                                                val old = existingByUri[track.uri.toString()]
                                                val metadata = readMetadata(track.uri, old?.title ?: track.title)
                                                LocalAudioEntity(
                                                    trackId = track.id,
                                                    title = metadata.title.ifBlank { old?.title ?: track.title },
                                                    mediaUri = track.uri.toString(),
                                                    addedAt = old?.addedAt ?: System.currentTimeMillis(),
                                                    artist = metadata.artist ?: old?.artist,
                                                    album = metadata.album ?: old?.album,
                                                    genre = metadata.genre ?: old?.genre
                                                )
                                            }.getOrNull()
                                        }
                                    }
                                    if (refreshed.isNotEmpty()) {
                                        repository.saveLocalAudio(refreshed)
                                        libraryScanStatuses = emptyMap()
                                        notice = "Metadata refreshed for ${refreshed.size} of ${localLibrary.size} track(s). Existing tags were kept when no new tag was found."
                                    } else notice = "No metadata could be read from the selected audio files."
                                } catch (error: Exception) {
                                    notice = "Metadata refresh failed: ${error.localizedMessage ?: "unknown error"}"
                                } finally {
                                    isRefreshingMetadata = false
                                }
                            }
                        },
                        onScan = {
                            if (!isLibraryScanning) scope.launch {
                                isLibraryScanning = true
                                try {
                                    val results = withContext(Dispatchers.IO) {
                                        localLibrary.associate { track ->
                                            val status = try {
                                                context.contentResolver.openFileDescriptor(track.uri, "r")?.use { LibraryScanPolicy.AVAILABLE }
                                                    ?: LibraryScanPolicy.PROVIDER_EMPTY
                                            } catch (cancelled: CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                LibraryScanPolicy.statusForFailure(error)
                                            }
                                            track.id to status
                                        }
                                    }
                                    libraryScanStatuses = results
                                    val available = results.values.count { it == "Available" }
                                    val unavailable = results.size - available
                                    notice = "Library check complete: $available available · $unavailable need attention. Nothing was deleted."
                                } finally {
                                    isLibraryScanning = false
                                }
                            }
                        },
                        onPlay = { track -> scope.launch {
                            val registered = authRepository?.currentUser != null
                            if (!guestAccess.tryReserveTrackStart(track.id, registered)) {
                                notice = "Guest limit reached (15 tracks). Sign in or create an account to continue."
                            } else {
                                val player = playerProvider()
                                if (player != null) runCatching {
                                    val queueTracks = if (registered) localLibrary else listOf(track)
                                    val mediaItems = queueTracks.map { audio ->
                                        MediaItem.Builder().setUri(audio.uri).setMediaMetadata(
                                            MediaMetadata.Builder().setTitle(audio.title).setArtist(audio.artist ?: "Unknown artist").setAlbumTitle(audio.album).build()
                                        ).build()
                                    }
                                    val startIndex = queueTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                    player.setMediaItems(mediaItems, startIndex, 0L)
                                    player.prepare()
                                    if (!guestAccess.tryRecordTrackStart(track.id, registered)) {
                                        player.pause()
                                        notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                                        return@runCatching
                                    }
                                    player.play()
                                    val historyItem = RecentlyPlayedEntity(track.id, track.title, track.artist ?: "Unknown artist", null, track.uri.toString())
                                    repository.recordPlay(historyItem)
                                    selectedTrack = historyItem
                                    isPlaying = true
                                    notice = if (registered) "Playing ${track.title} · ${queueTracks.size} tracks queued" else "Playing ${track.title} · Sign in for full queue"
                                }.onFailure { notice = "Couldn't play this track: ${it.localizedMessage ?: "unsupported file"}" }
                            }
                        } },
                        onEnqueue = { track ->
                            val registered = authRepository?.currentUser != null
                            val player = playerProvider()
                            if (!registered) notice = "Sign in to build a multi-track queue. Guest mode keeps one track at a time."
                            else if (player != null) {
                                val item = MediaItem.Builder().setUri(track.uri).setMediaMetadata(
                                    MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist ?: "Unknown artist").setAlbumTitle(track.album).build()
                                ).build()
                                player.addMediaItem(item)
                                notice = "Added ${track.title} to the end of the queue"
                            }
                        },
                        onPlayNext = { track ->
                            val registered = authRepository?.currentUser != null
                            val player = playerProvider()
                            if (!registered) notice = "Sign in to use Play Next. Guest mode keeps one track at a time."
                            else if (player != null) {
                                val item = MediaItem.Builder().setUri(track.uri).setMediaMetadata(
                                    MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist ?: "Unknown artist").setAlbumTitle(track.album).build()
                                ).build()
                                if (player.mediaItemCount == 0) {
                                    player.setMediaItem(item)
                                    player.prepare()
                                    player.play()
                                } else {
                                    val insertAt = (player.currentMediaItemIndex + 1).coerceIn(0, player.mediaItemCount)
                                    player.addMediaItem(insertAt, item)
                                }
                                notice = "Play Next: ${track.title}"
                            }
                        },
                        onRemove = { track -> scope.launch { repository.removeLocalAudio(track.id); notice = "Removed ${track.title} from library" } },
                        onRemoveSelected = { selected -> scope.launch {
                            selected.forEach { repository.removeLocalAudio(it.id) }
                            notice = "Removed ${selected.size} selected track(s) from your Melodix library"
                        } }
                    )
                    "Queue" -> QueueContent(
                        tracks = queueSnapshot,
                        onMoveUp = { index -> playerProvider()?.let { if (index > 0) it.moveMediaItem(index, index - 1) } },
                        onMoveDown = { index -> playerProvider()?.let { if (index < queueSnapshot.lastIndex) it.moveMediaItem(index, index + 1) } },
                        onRemove = { index -> playerProvider()?.removeMediaItem(index) },
                        onClear = { playerProvider()?.clearMediaItems(); selectedTrack = null; isPlaying = false; notice = "Queue cleared" },
                        onPlay = { index -> scope.launch {
                            val player = playerProvider()
                            if (player == null || index !in 0 until player.mediaItemCount) return@launch
                            val item = player.getMediaItemAt(index)
                            val uri = item.localConfiguration?.uri?.toString()
                            val trackId = item.mediaId.removePrefix("playlist:").takeIf { item.mediaId.startsWith("playlist:") } ?: uri
                            val registered = authRepository?.currentUser != null
                            if (trackId == null) {
                                notice = "This queue item is unavailable. Re-import the track."
                            } else if (!guestAccess.tryReserveTrackStart(trackId, registered)) {
                                notice = "Guest limit reached (15 tracks). Sign in to continue."
                            } else {
                                player.seekToDefaultPosition(index)
                                player.play()
                            }
                        } }
                    )
                    "Playlists" -> PlaylistContent(
                        playlists = playlists,
                        recentTrack = selectedTrack,
                        selectedPlaylistId = selectedPlaylistId,
                        selectedTracks = selectedPlaylistTracks,
                        onCreate = { showCreatePlaylist = true },
                        onOpen = { selectedPlaylistId = it.id },
                        onAddTrack = { playlist -> selectedTrack?.let { track -> scope.launch {
                            val added = repository.addToPlaylist(PlaylistTrackEntity(playlist.id, track.trackId, track.title, track.artist, track.artworkUri, track.mediaUri, 0))
                            notice = if (added) "Added to ${playlist.name}" else "Already in ${playlist.name}"
                        } } },
                        onRemoveTrack = { track -> selectedPlaylistId?.let { id -> scope.launch { repository.removeFromPlaylist(id, track.trackId); notice = "Removed ${track.title}" } } },
                        onMoveTrack = { from, to -> selectedPlaylistId?.let { id -> scope.launch { repository.movePlaylistTrack(id, from, to); notice = "Playlist order updated" } } },
                        onRename = { playlist -> renamingPlaylist = playlist; renameValue = playlist.name },
                        onChangeCover = { playlist -> coverTargetPlaylist = playlist; coverPicker.launch(arrayOf("image/*")) },
                        onPlayTrack = { track -> scope.launch {
                            val registered = authRepository?.currentUser != null
                            if (!guestAccess.tryReserveTrackStart(track.trackId, registered)) {
                                notice = "Guest limit reached (15 tracks). Sign in or create an account to continue."
                            } else {
                                val player = playerProvider()
                                if (player != null) runCatching {
                                    val uri = Uri.parse(track.mediaUri)
                                    val item = MediaItem.Builder().setMediaId("playlist:${track.trackId}").setUri(uri).setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist).build()).build()
                                    player.setMediaItem(item)
                                    player.prepare()
                                    if (!guestAccess.tryRecordTrackStart(track.trackId, registered)) {
                                        player.pause()
                                        notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                                        return@runCatching
                                    }
                                    player.play()
                                    val recentTrack = RecentlyPlayedEntity(track.trackId, track.title, track.artist, track.artworkUri, track.mediaUri)
                                    repository.recordPlay(recentTrack)
                                    selectedTrack = recentTrack
                                    notice = "Playing ${track.title}"
                                }.onFailure { notice = "Couldn't play this track: ${it.localizedMessage ?: "file unavailable"}" }
                            }
                        } },
                        onPlayPlaylist = { tracks, shuffle -> scope.launch {
                            if (tracks.isEmpty()) { notice = "This playlist is empty"; return@launch }
                            val registered = authRepository?.currentUser != null
                            // Guests can start individual tracks within their 15-distinct-track allowance;
                            // a multi-track queue is reserved for signed-in accounts to prevent bypassing the cap.
                            val playableTracks = if (registered) tracks else if (shuffle) tracks.shuffled().take(1) else tracks.take(1)
                            val first = playableTracks.first()
                            if (!guestAccess.tryReserveTrackStart(first.trackId, registered)) {
                                notice = "Guest limit reached (15 tracks). Sign in or create an account to continue."
                                return@launch
                            }
                            val player = playerProvider()
                            if (player == null) { notice = "Player is connecting. Try again."; return@launch }
                            runCatching {
                                val items = playableTracks.map { track ->
                                    MediaItem.Builder().setMediaId("playlist:${track.trackId}")
                                        .setUri(Uri.parse(track.mediaUri))
                                        .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist).build())
                                        .build()
                                }
                                player.setMediaItems(items)
                                player.shuffleModeEnabled = registered && (shuffle || playbackPreferences.shuffleEnabled)
                                player.prepare()
                                if (!guestAccess.tryRecordTrackStart(first.trackId, registered)) {
                                    player.pause()
                                    notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                                    return@runCatching
                                }
                                player.play()
                                val firstHistory = RecentlyPlayedEntity(first.trackId, first.title, first.artist, first.artworkUri, first.mediaUri)
                                repository.recordPlay(firstHistory)
                                selectedTrack = firstHistory
                                isPlaying = true
                                notice = if (registered) "${if (shuffle) "Shuffling" else "Playing"} ${tracks.size} playlist tracks" else "Playing first track. Sign in to play the full playlist queue."
                            }.onFailure { notice = "Couldn't start playlist: ${it.localizedMessage ?: "file unavailable"}" }
                        } },
                        onDelete = { playlist -> scope.launch { repository.deletePlaylist(playlist.id); if (selectedPlaylistId == playlist.id) selectedPlaylistId = null } }
                    )
                    "Favourites" -> TrackList("Your favourites", favourites.map { it.title to (it.artist ?: "Unknown artist") }, emptyMessage = "No favourites yet")
                    "History" -> HistoryContent(
                        tracks = recent,
                        onPlay = { track -> scope.launch {
                            val registered = authRepository?.currentUser != null
                            if (!guestAccess.tryReserveTrackStart(track.trackId, registered)) {
                                notice = "Guest limit reached (15 tracks). Sign in or create an account to continue."
                            } else {
                                runCatching {
                                    val player = playerProvider() ?: error("Player is not ready")
                                    val item = MediaItem.Builder().setUri(Uri.parse(track.mediaUri))
                                        .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist).build()).build()
                                    player.setMediaItem(item); player.prepare()
                                    if (!guestAccess.tryRecordTrackStart(track.trackId, registered)) {
                                        player.pause()
                                        notice = "Guest limit reached (15 tracks). Sign in to continue listening."
                                        return@runCatching
                                    }
                                    player.play()
                                    repository.recordPlay(track)
                                    selectedTrack = track
                                    notice = "Playing ${track.title}"
                                }.onFailure { notice = "Couldn't play this track: ${it.localizedMessage ?: "file unavailable"}" }
                            }
                        } },
                        onClear = { scope.launch { repository.clearHistory(); notice = "Listening history cleared" } }
                    )
                    "Account" -> AccountContent(
                        authRepository = authRepository,
                        email = accountEmail,
                        onEmailChanged = { accountEmail = it },
                        onNotice = { notice = it }
                    )
                    "Themes" -> ThemeContent(selectedTheme = selectedTheme, onSelect = { name ->
                        scope.launch { themeStore.setTheme(name); notice = "$name theme applied" }
                    })
                }
                if (notice.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(notice, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }
                if (selectedTrack != null) {
                    Spacer(Modifier.height(10.dp))
                    MiniPlayerBar(
                        track = selectedTrack!!,
                        artworkBytes = artworkBytes,
                        isPlaying = isPlaying,
                        onOpen = { activeTab = "Home" },
                        onTogglePlay = { playerProvider()?.let { player -> if (player.isPlaying) player.pause() else player.play() } },
                        onNext = { playerProvider()?.seekToNextMediaItem() }
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("LOCAL LIBRARY · PLAY MUSIC YOU HAVE THE RIGHT TO USE", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    if (showSleepTimer) {
        AlertDialog(
            onDismissRequest = { showSleepTimer = false },
            title = { Text("Sleep timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pause playback automatically after:")
                    SleepTimerPolicy.allowedMinutes.forEach { minutes ->
                        TextButton(onClick = {
                            sleepTimerJob?.cancel()
                            sleepTimerJob = scope.launch {
                                delay(SleepTimerPolicy.delayMillis(minutes) ?: return@launch)
                                playerProvider()?.pause()
                                isPlaying = false
                                notice = "Sleep timer finished — playback paused"
                            }
                            notice = "Sleep timer set for $minutes minutes"
                            showSleepTimer = false
                        }) { Text("$minutes minutes") }
                    }
                    TextButton(onClick = {
                        sleepTimerJob?.cancel()
                        sleepTimerJob = null
                        notice = "Sleep timer cancelled"
                        showSleepTimer = false
                    }) { Text("Cancel active timer") }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepTimer = false }) { Text("Close") } }
        )
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false; playlistName = "" },
            title = { Text("Create playlist") },
            text = { OutlinedTextField(value = playlistName, onValueChange = { playlistName = it }, label = { Text("Playlist name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val name = playlistName.trim()
                    if (name.isNotEmpty()) scope.launch {
                        val created = repository.createPlaylist(name, UUID.randomUUID().toString())
                        notice = if (created) "Playlist created" else "Playlist name is blank, too long (max 40 characters), or already exists"
                        if (created) {
                            showCreatePlaylist = false
                            playlistName = ""
                        }
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") } }
        )
    }
    renamingPlaylist?.let { playlist ->
        AlertDialog(
            onDismissRequest = { renamingPlaylist = null },
            title = { Text("Rename playlist") },
            text = { OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, label = { Text("Playlist name") }, singleLine = true) },
            confirmButton = { TextButton(onClick = {
                val newName = renameValue.trim()
                if (newName.isNotEmpty()) scope.launch {
                    val renamed = repository.renamePlaylist(playlist.id, newName)
                    notice = if (renamed) "Playlist renamed" else "Choose a unique name of up to 40 characters"
                    if (renamed) renamingPlaylist = null
                }
            }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renamingPlaylist = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TrackArtwork(artworkBytes: ByteArray?, modifier: Modifier = Modifier) {
    val bitmap = remember(artworkBytes) {
        artworkBytes?.let { bytes -> runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull() }
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = "Track artwork", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                Text("♫", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    track: RecentlyPlayedEntity,
    artworkBytes: ByteArray?,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TrackArtwork(artworkBytes, Modifier.size(44.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, maxLines = 1, fontWeight = FontWeight.SemiBold)
                Text(track.artist ?: "Unknown artist", maxLines = 1, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onTogglePlay) { Text(if (isPlaying) "Ⅱ" else "▶", color = MaterialTheme.colorScheme.primary) }
            TextButton(onClick = onNext) { Text("▶|", color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
private fun DiscoverContent(
    localTracks: List<LocalAudioTrack>,
    recentTracks: List<RecentlyPlayedEntity>,
    favouriteTracks: List<FavouriteEntity>,
    onPlayLocal: (LocalAudioTrack) -> Unit,
    onPlayRecent: (RecentlyPlayedEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val matchingLocal = localTracks.filter { track ->
        search.isBlank() || listOfNotNull(track.title, track.artist, track.album, track.genre)
            .any { it.contains(search, ignoreCase = true) }
    }
    val matchingRecent = recentTracks.filter { track ->
        search.isBlank() || listOfNotNull(track.title, track.artist).any { it.contains(search, ignoreCase = true) }
    }
    val matchingFavourites = favouriteTracks.filter { track ->
        search.isBlank() || listOfNotNull(track.title, track.artist).any { it.contains(search, ignoreCase = true) }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("DISCOVER YOUR MUSIC", color = Muted, style = MaterialTheme.typography.labelMedium)
        Text("Find your next favourite", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Search songs, artists, albums or genres") }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DiscoveryStat("${localTracks.size}", "In your library")
            DiscoveryStat("${recentTracks.size}", "Recently played")
            DiscoveryStat("${favouriteTracks.size}", "Favourites")
        }
        Text("Recently played", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (matchingRecent.isEmpty()) Text("Play a few tracks and your listening history will appear here.", color = Muted)
        matchingRecent.take(6).forEach { track ->
            DiscoveryTrackRow(track.title, track.artist ?: "Unknown artist", "Recently played", onClick = { onPlayRecent(track) })
        }
        Text("Your favourites", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (matchingFavourites.isEmpty()) Text("Favourite songs will be collected here.", color = Muted)
        matchingFavourites.take(5).forEach { track ->
            DiscoveryTrackRow(track.title, track.artist ?: "Unknown artist", "Favourite", onClick = {
                onPlayRecent(RecentlyPlayedEntity(track.trackId, track.title, track.artist, track.artworkUri, track.mediaUri))
            })
        }
        Text("From your library", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (matchingLocal.isEmpty()) Text("Import audio files in Library to start discovering music.", color = Muted)
        matchingLocal.take(8).forEach { track ->
            DiscoveryTrackRow(track.title, track.artist ?: "Unknown artist", track.genre ?: track.album ?: "Your library", onClick = { onPlayLocal(track) })
        }
        Text("Recommendations use your own imported music and listening activity. No online catalogue is connected yet.", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DiscoveryStat(value: String, label: String) {
    Card(Modifier.width(108.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DiscoveryTrackRow(title: String, artist: String, detail: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Text("♫", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(artist, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                Text(detail, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
            }
            Text("PLAY  ›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun HomeContent(
    localTracks: List<LocalAudioTrack>, recentTracks: List<RecentlyPlayedEntity>,
    onPlayRecommended: (LocalAudioTrack) -> Unit,
    selectedTrack: RecentlyPlayedEntity?, artworkBytes: ByteArray?, albumTitle: String?, queueCount: Int,
    queuePreview: List<QueueTrack>, onOpenQueue: () -> Unit, onPlayQueuedTrack: (Int) -> Unit,
    isPlaying: Boolean, currentPosition: Float, duration: Float,
    isFavourite: Boolean, onChoose: () -> Unit, onTogglePlay: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit,
    onSeekStart: () -> Unit, onSeek: (Float) -> Unit, onSeekEnd: () -> Unit, onSeekBy: (Long) -> Unit,
    playbackSpeed: Float, onPlaybackSpeed: (Float) -> Unit, onFavourite: () -> Unit,
    shuffle: Boolean, repeatOne: Boolean, onShuffle: () -> Unit, onRepeat: () -> Unit, onSleepTimer: () -> Unit,
    vibeAutoplayEnabled: Boolean, onVibeAutoplay: () -> Unit,
    equalizerPreset: String, onEqualizerPreset: (String) -> Unit
) {
    var showRemainingTime by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text("YOUR MUSIC, YOUR WAY", color = Muted, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onChoose, modifier = Modifier.fillMaxWidth()) { Text("＋  Choose music from device") }
        val recommendations = remember(localTracks, recentTracks, selectedTrack?.trackId) {
            buildSmartRecommendations(localTracks, recentTracks, selectedTrack?.trackId)
        }
        if (recommendations.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("MADE FOR YOUR VIBE", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Text("Picked from your listening", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text("${recommendations.size} picks", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                recommendations.forEach { recommendation ->
                    Card(
                        Modifier.width(176.dp).clickable { onPlayRecommended(recommendation) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("♫", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium)
                            Text(recommendation.title, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(recommendation.artist ?: "Unknown artist", color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            Text(recommendation.genre?.takeIf { it.isNotBlank() } ?: recommendation.album?.takeIf { it.isNotBlank() } ?: "From your library", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            Text("▶  Play", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Text("Add a few songs to your library to get personal recommendations here.", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(18.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text("NOW PLAYING", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TrackArtwork(artworkBytes = artworkBytes, modifier = Modifier.size(148.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(selectedTrack?.title ?: "Nothing playing yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 3)
                        Text(selectedTrack?.artist ?: "Choose a local audio file to begin", color = Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                        albumTitle?.let { Text(it, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 2) }
                        Text(if (isPlaying) "●  PLAYING" else if (selectedTrack != null) "Ⅱ  PAUSED" else "FEEL EVERY BEAT", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                        if (queueCount > 1) Text("$queueCount tracks in queue", color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Slider(value = if (duration > 0) currentPosition.coerceIn(0f, duration) else 0f, onValueChange = { onSeekStart(); onSeek(it) }, onValueChangeFinished = onSeekEnd, valueRange = 0f..(duration.coerceAtLeast(1f)), enabled = duration > 0)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTime(currentPosition), color = Muted, style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = { showRemainingTime = !showRemainingTime }, enabled = duration > 0, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                        Text(if (showRemainingTime) "-${formatTime((duration - currentPosition).coerceAtLeast(0f))}" else formatTime(duration), color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onSeekBy(-10_000L) }, enabled = duration > 0) { Text("↶ 10s", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = { onSeekBy(10_000L) }, enabled = duration > 0) { Text("10s ↷", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = { onPlaybackSpeed(PlaybackSpeedPolicy.next(playbackSpeed)) }) {
                        Text("${playbackSpeed}x", color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onShuffle) { Text(if (shuffle) "🔀 ON" else "🔀", color = if (shuffle) MaterialTheme.colorScheme.primary else Muted) }
                    TextButton(onClick = onPrevious) { Text("|◀", color = Color.White) }
                    Button(onClick = onTogglePlay, enabled = selectedTrack != null) { Text(if (isPlaying) "Ⅱ" else "▶", style = MaterialTheme.typography.titleLarge) }
                    TextButton(onClick = onNext) { Text("▶|", color = Color.White) }
                    TextButton(onClick = onRepeat) { Text(if (repeatOne) "🔁 1" else "🔁", color = if (repeatOne) MaterialTheme.colorScheme.primary else Muted) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onSleepTimer) { Text("◷ Sleep timer", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = onFavourite, enabled = selectedTrack != null) { Text(if (isFavourite) "♥ Saved" else "♡ Add favourite", color = MaterialTheme.colorScheme.primary) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Vibe Match Autoplay", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text("Play a similar song when this one ends", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = onVibeAutoplay) {
                        Text(if (vibeAutoplayEnabled) "ON" else "OFF", color = if (vibeAutoplayEnabled) MaterialTheme.colorScheme.primary else Muted)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Equalizer", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        Text("Device-supported audio presets", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { showEqualizerDialog = true }) { Text(equalizerPreset) }
                }
            }
        }
        if (queueCount > 1) {
            Spacer(Modifier.height(14.dp))
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("UP NEXT", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            Text("${queuePreview.size} upcoming preview${if (queuePreview.size == 1) "" else "s"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onOpenQueue) { Text("View queue  ›") }
                    }
                    if (queuePreview.isEmpty()) {
                        Text("No upcoming tracks. Add songs to your queue to keep listening.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    } else {
                        queuePreview.forEach { queued ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onPlayQueuedTrack(queued.index) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(Modifier.size(34.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                                    Text("♫", color = MaterialTheme.colorScheme.primary)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(queued.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(queued.artist, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                                Text("PLAY", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("A simple local-first player", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text("Your playlists, favourites and listening history are saved on this device. Background playback is handled by Android Media3.", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
    if (showEqualizerDialog) {
        AlertDialog(
            onDismissRequest = { showEqualizerDialog = false },
            title = { Text("Audio equalizer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Choose a sound profile. Availability depends on your Android device.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    listOf("Flat", "Bass Boost", "Vocal", "Treble", "Rock").forEach { preset ->
                        TextButton(onClick = { onEqualizerPreset(preset); showEqualizerDialog = false }) {
                            Text(if (equalizerPreset == preset) "✓  $preset" else preset)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEqualizerDialog = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun LibraryContent(
    tracks: List<LocalAudioTrack>,
    playCounts: Map<String, Int>,
    query: String,
    onQueryChanged: (String) -> Unit,
    onImport: () -> Unit,
    scanStatuses: Map<String, String>,
    isScanning: Boolean,
    isRefreshingMetadata: Boolean,
    onRefreshMetadata: () -> Unit,
    onScan: () -> Unit,
    onPlay: (LocalAudioTrack) -> Unit,
    onEnqueue: (LocalAudioTrack) -> Unit,
    onPlayNext: (LocalAudioTrack) -> Unit,
    onRemove: (LocalAudioTrack) -> Unit,
    onRemoveSelected: (List<LocalAudioTrack>) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var browseMode by remember { mutableStateOf("Songs") }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf("Recently added") }
    var metadataFilter by remember { mutableStateOf("All tracks") }
    var groupSortByCount by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmBulkRemove by remember { mutableStateOf(false) }
    val selectedTracks = tracks.filter { it.id in selectedIds }
    val currentScanStatuses = scanStatuses.filterKeys { id -> tracks.any { it.id == id } }
    val searchable = tracks.filter { track ->
        LibrarySearchPolicy.matches(query, track.title, track.artist, track.album, track.genre)
    }
    val metadataFiltered = searchable.filter { track ->
        LibraryMetadataPolicy.matches(metadataFilter, track.artist, track.album, track.genre)
    }
    val sortedTracks = when (sortMode) {
        "Title A–Z" -> metadataFiltered.sortedBy { it.title.localeSafeLowercase() }
        "Artist A–Z" -> metadataFiltered.sortedBy { (it.artist ?: "Unknown artist").localeSafeLowercase() }
        "Album A–Z" -> metadataFiltered.sortedBy { (it.album ?: "Unknown album").localeSafeLowercase() }
        "Most played" -> metadataFiltered.sortedWith(
            compareByDescending<LocalAudioTrack> { playCounts[it.id] ?: 0 }
                .thenBy { it.title.localeSafeLowercase() }
        )
        else -> metadataFiltered // Room supplies newest-added first.
    }
    val groupFor: (LocalAudioTrack) -> String = { track ->
        when (browseMode) {
            "Artists" -> track.artist?.takeIf { it.isNotBlank() } ?: "Unknown artist"
            "Albums" -> track.album?.takeIf { it.isNotBlank() } ?: "Unknown album"
            else -> track.genre?.takeIf { it.isNotBlank() } ?: "Unknown genre"
        }
    }
    val groupedTracks = sortedTracks.groupBy(groupFor)
    val groups = if (groupSortByCount) groupedTracks.keys.sortedWith(compareByDescending<String> { groupedTracks[it]?.size ?: 0 }.thenBy { it.localeSafeLowercase() })
        else groupedTracks.keys.sortedWith(String.CASE_INSENSITIVE_ORDER)
    val visibleTracks = if (browseMode == "Songs" || selectedGroup != null) {
        if (selectedGroup == null) sortedTracks else sortedTracks.filter { groupFor(it) == selectedGroup }
    } else emptyList()
    val visibleIds = visibleTracks.map { it.id }.toSet()

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Your music", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onScan, enabled = tracks.isNotEmpty() && !isScanning && !isRefreshingMetadata) {
                    Text(if (isScanning) "Checking…" else "Check files")
                }
                OutlinedButton(onClick = onRefreshMetadata, enabled = tracks.isNotEmpty() && !isRefreshingMetadata && !isScanning) {
                    Text(if (isRefreshingMetadata) "Refreshing…" else "Refresh tags")
                }
                Button(onClick = onImport, enabled = !isScanning && !isRefreshingMetadata) { Text("＋ Import") }
            }
        }
        if (currentScanStatuses.isNotEmpty()) {
            val availableCount = currentScanStatuses.values.count { it == "Available" }
            Text("Last check: $availableCount/${currentScanStatuses.size} files available. Unavailable entries are kept; re-import them if needed.", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { onQueryChanged(it); selectedGroup = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search songs, artists, albums or genres") }
        )
        Text("${tracks.size} local track(s) · Play a song to queue the imported library", color = Muted, style = MaterialTheme.typography.bodySmall)
        Text("Sort songs", color = Muted, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Recently added", "Title A–Z", "Artist A–Z", "Album A–Z", "Most played").forEach { option ->
                if (sortMode == option) Button(onClick = { sortMode = option }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(option) }
                else OutlinedButton(onClick = { sortMode = option }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(option) }
            }
        }
        val completeTagCount = tracks.count { !it.artist.isNullOrBlank() && !it.album.isNullOrBlank() && !it.genre.isNullOrBlank() }
        Text("Metadata · $completeTagCount complete · ${tracks.size - completeTagCount} need details", color = Muted, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All tracks", "Complete tags", "Missing tags").forEach { option ->
                if (metadataFilter == option) Button(onClick = { metadataFilter = option; selectedGroup = null }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(option) }
                else OutlinedButton(onClick = { metadataFilter = option; selectedGroup = null }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(option) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (selectionMode) "${selectedIds.size} selected" else "Manage library", color = Muted, style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selectionMode) {
                    TextButton(onClick = {
                        selectedIds = if (visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }) selectedIds - visibleIds else selectedIds + visibleIds
                    }, enabled = visibleTracks.isNotEmpty()) { Text(if (visibleIds.isNotEmpty() && visibleIds.all { it in selectedIds }) "Deselect all" else "Select all") }
                    TextButton(onClick = { confirmBulkRemove = true }, enabled = selectedIds.isNotEmpty()) { Text("Remove selected") }
                    TextButton(onClick = { selectedIds = emptySet(); selectionMode = false }) { Text("Done") }
                } else {
                    TextButton(onClick = { selectionMode = true; selectedIds = emptySet() }, enabled = tracks.isNotEmpty()) { Text("Select multiple") }
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Songs", "Artists", "Albums", "Genres").forEach { mode ->
                if (browseMode == mode) Button(onClick = { browseMode = mode; selectedGroup = null }) { Text(mode) }
                else OutlinedButton(onClick = { browseMode = mode; selectedGroup = null }) { Text(mode) }
            }
        }
        if (browseMode != "Songs" && selectedGroup == null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Browse ${browseMode.localeSafeLowercase()} · ${groups.size} groups", color = Muted, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { groupSortByCount = !groupSortByCount }) {
                    Text(if (groupSortByCount) "Most songs first" else "A–Z")
                }
            }
            if (groups.isEmpty()) {
                Text("No ${browseMode.localeSafeLowercase()} found. Import audio with metadata to build this view.", color = Muted)
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(groups, key = { it }) { group ->
                        val count = groupedTracks[group]?.size ?: 0
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth().clickable { selectedGroup = group }) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(group, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("$count song(s)", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("View songs  ›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        } else {
            if (selectedGroup != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { selectedGroup = null }) { Text("‹ All ${browseMode}") }
                    Text(selectedGroup ?: "", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            if (visibleTracks.isEmpty()) {
                Text(if (tracks.isEmpty()) "Your library is empty. Import audio files stored on your device." else "No matching songs found.", color = Muted)
            } else {
                Text("${visibleTracks.size} song(s) · ${metadataFilter.localeSafeLowercase()}", color = Muted, style = MaterialTheme.typography.bodySmall)
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(visibleTracks, key = { it.id }) { track ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().clickable {
                                if (selectionMode) selectedIds = if (track.id in selectedIds) selectedIds - track.id else selectedIds + track.id
                                else onPlay(track)
                            }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (selectionMode) {
                                    Text(if (track.id in selectedIds) "☑" else "□", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 10.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(listOfNotNull(track.artist, track.album, track.genre).joinToString(" · ").ifBlank { "Local audio · metadata unavailable" } + " · ${playCounts[track.id] ?: 0} plays", color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    currentScanStatuses[track.id]?.let { status ->
                                        Text(status, color = if (status == "Available") Color(0xFF72C98B) else Color(0xFFFFB36B), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                }
                                if (selectionMode) {
                                    Text(if (track.id in selectedIds) "Selected" else "Select", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                } else {
                                    TextButton(onClick = { onPlay(track) }) { Text("Play") }
                                    TextButton(onClick = { onPlayNext(track) }) { Text("Next") }
                                    TextButton(onClick = { onEnqueue(track) }) { Text("＋ Queue") }
                                    TextButton(onClick = { onRemove(track) }) { Text("Remove") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (confirmBulkRemove) {
        AlertDialog(
            onDismissRequest = { confirmBulkRemove = false },
            title = { Text("Remove selected tracks?") },
            text = { Text("${selectedTracks.size} track(s) will be removed from your Melodix library. The original audio files on your device will not be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    val toRemove = selectedTracks
                    confirmBulkRemove = false
                    onRemoveSelected(toRemove)
                    selectedIds = emptySet()
                    selectionMode = false
                }) { Text("Remove from library") }
            },
            dismissButton = { TextButton(onClick = { confirmBulkRemove = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PlaylistContent(
    playlists: List<PlaylistEntity>,
    recentTrack: RecentlyPlayedEntity?,
    selectedPlaylistId: String?,
    selectedTracks: List<PlaylistTrackEntity>,
    onCreate: () -> Unit,
    onOpen: (PlaylistEntity) -> Unit,
    onAddTrack: (PlaylistEntity) -> Unit,
    onRemoveTrack: (PlaylistTrackEntity) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onRename: (PlaylistEntity) -> Unit,
    onChangeCover: (PlaylistEntity) -> Unit,
    onPlayTrack: (PlaylistTrackEntity) -> Unit,
    onPlayPlaylist: (List<PlaylistTrackEntity>, Boolean) -> Unit,
    onDelete: (PlaylistEntity) -> Unit
) {
    var playlistQuery by remember { mutableStateOf("") }
    var playlistSort by remember { mutableStateOf("Recently updated") }
    var trackQuery by remember(selectedPlaylistId) { mutableStateOf("") }
    val visiblePlaylists = playlists.filter { it.name.contains(playlistQuery, ignoreCase = true) }.let { filtered ->
        when (playlistSort) {
            "Name A–Z" -> filtered.sortedBy { it.name.localeSafeLowercase() }
            "Oldest first" -> filtered.sortedBy { it.createdAt }
            else -> filtered.sortedByDescending { it.updatedAt }
        }
    }
    val visiblePlaylistTracks = selectedTracks.filter { track ->
        trackQuery.isBlank() || track.title.contains(trackQuery, ignoreCase = true) ||
            (track.artist?.contains(trackQuery, ignoreCase = true) == true)
    }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Your playlists", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Button(onClick = onCreate) { Text("＋ New") }
        }
        if (recentTrack != null) Text("Tap ＋ on a playlist to add ‘${recentTrack.title}’", color = Muted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(10.dp))
        if (playlists.isNotEmpty()) {
            OutlinedTextField(
                value = playlistQuery, onValueChange = { playlistQuery = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search your playlists") }, placeholder = { Text("Playlist name") }
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Recently updated", "Name A–Z", "Oldest first").forEach { option ->
                    if (playlistSort == option) Button(onClick = { playlistSort = option }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(option) }
                    else OutlinedButton(onClick = { playlistSort = option }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text(option) }
                }
            }
            Text("${visiblePlaylists.size} of ${playlists.size} playlists", color = Muted, style = MaterialTheme.typography.labelSmall)
        }
        if (playlists.isEmpty()) Text("No playlists yet. Create your first playlist.", color = Muted)
        else if (visiblePlaylists.isEmpty()) Text("No playlists match ‘$playlistQuery’.", color = Muted)
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visiblePlaylists, key = { it.id }) { playlist ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        if (playlist.coverUri != null) {
                            AsyncImage(model = playlist.coverUri, contentDescription = "${playlist.name} cover", modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                        } else {
                            Surface(modifier = Modifier.size(56.dp), shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Box(contentAlignment = Alignment.Center) { Text("♫", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer) }
                            }
                        }
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(playlist.name, fontWeight = FontWeight.SemiBold)
                            Text(if (selectedPlaylistId == playlist.id) "Opened · ${selectedTracks.size} tracks" else "Playlist", color = Muted, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { onChangeCover(playlist) }, contentPadding = PaddingValues(0.dp)) { Text(if (playlist.coverUri == null) "Add cover" else "Change cover") }
                        }
                        TextButton(onClick = { onOpen(playlist) }) { Text("Open", color = MaterialTheme.colorScheme.primary) }
                        TextButton(onClick = { onRename(playlist) }) { Text("Rename") }
                        TextButton(onClick = { onAddTrack(playlist) }, enabled = recentTrack != null) { Text("＋") }
                        TextButton(onClick = { onDelete(playlist) }) { Text("Delete", color = MaterialTheme.colorScheme.primary) }
                    }
                }
            }
        }
        if (selectedPlaylistId != null) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Playlist tracks · ${selectedTracks.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onPlayPlaylist(selectedTracks, true) }, enabled = selectedTracks.isNotEmpty(), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) { Text("Shuffle") }
                    Button(onClick = { onPlayPlaylist(selectedTracks, false) }, enabled = selectedTracks.isNotEmpty(), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) { Text("Play all") }
                }
            }
            if (selectedTracks.isNotEmpty()) {
                OutlinedTextField(
                    value = trackQuery, onValueChange = { trackQuery = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Search inside playlist") }
                )
            }
            if (selectedTracks.isEmpty()) Text("This playlist is empty", color = Muted)
            else if (visiblePlaylistTracks.isEmpty()) Text("No tracks match ‘$trackQuery’. ", color = Muted)
            visiblePlaylistTracks.forEach { track ->
                val index = selectedTracks.indexOfFirst { it.trackId == track.trackId }
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { onPlayTrack(track) }) {
                        Text(track.title)
                        Text(track.artist ?: "Unknown artist", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onMoveTrack(index, index - 1) }, enabled = index > 0) { Text("↑") }
                    TextButton(onClick = { onMoveTrack(index, index + 1) }, enabled = index < selectedTracks.lastIndex) { Text("↓") }
                    TextButton(onClick = { onPlayTrack(track) }) { Text("Play", color = MaterialTheme.colorScheme.primary) }
                    TextButton(onClick = { onRemoveTrack(track) }) { Text("Remove", color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
}

@Composable
private fun QueueContent(
    tracks: List<QueueTrack>, onMoveUp: (Int) -> Unit, onMoveDown: (Int) -> Unit,
    onRemove: (Int) -> Unit, onClear: () -> Unit, onPlay: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val visibleTracks = tracks.filter { track ->
        query.isBlank() || track.title.contains(query, ignoreCase = true) || track.artist.contains(query, ignoreCase = true)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Up next", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${tracks.size} tracks · ${tracks.count { it.isCurrent }} currently playing", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(enabled = tracks.isNotEmpty(), onClick = { query = ""; onClear() }) { Text("Clear all") }
        }
        if (tracks.isNotEmpty()) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search this queue") },
                placeholder = { Text("Song or artist") }
            )
            if (query.isNotBlank()) Text("${visibleTracks.size} matching track(s)", color = Muted, style = MaterialTheme.typography.labelSmall)
        }
        if (tracks.isEmpty()) Text("Your queue is empty. Play a track from your library to get started.", color = Muted)
        else if (visibleTracks.isEmpty()) Text("No queue tracks match ‘$query’.", color = Muted)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visibleTracks, key = { it.index }) { track ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (track.isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { onPlay(track.index) }) {
                            Text((if (track.isCurrent) "NOW PLAYING · " else "") + track.title, fontWeight = if (track.isCurrent) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
                            Text(track.artist, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        TextButton(onClick = { onPlay(track.index) }) { Text("Play") }
                        TextButton(onClick = { onMoveUp(track.index) }, enabled = track.index > 0) { Text("↑") }
                        TextButton(onClick = { onMoveDown(track.index) }, enabled = track.index < tracks.lastIndex) { Text("↓") }
                        TextButton(onClick = { onRemove(track.index) }) { Text("✕") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackList(title: String, tracks: List<Pair<String, String>>, emptyMessage: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        if (tracks.isEmpty()) Text(emptyMessage, color = Muted)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tracks) { (name, artist) ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(name, fontWeight = FontWeight.SemiBold)
                        Text(artist, color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}


@Composable
private fun HistoryContent(
    tracks: List<RecentlyPlayedEntity>,
    onPlay: (RecentlyPlayedEntity) -> Unit,
    onClear: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showClearConfirmation by remember { mutableStateOf(false) }
    val filtered = HistoryOrderPolicy.newestFirst(
        tracks.filter { track -> HistorySearchPolicy.matches(query, track.title, track.artist) }
    ) { it.playedAt }
    val dayFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val displayFormatter = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
    val today = remember { Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis }
    val yesterday = today - 24L * 60L * 60L * 1000L
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Listening history", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${tracks.size} unique tracks · ${HistoryStatsPolicy.totalPlays(tracks.map { it.playCount })} plays", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(enabled = tracks.isNotEmpty(), onClick = { showClearConfirmation = true }) { Text("Clear history") }
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Search listening history") },
            placeholder = { Text("Song or artist") }
        )
        if (filtered.isEmpty()) {
            Text(if (tracks.isEmpty()) "Your listening history will appear here after you play music." else "No history matches ‘$query’. ", color = Muted)
        } else {
            val grouped = filtered.groupBy { dayFormatter.format(Date(it.playedAt)) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                grouped.forEach { (dayKey, dayTracks) ->
                    val dayStart = runCatching { dayFormatter.parse(dayKey)?.time ?: 0L }.getOrDefault(0L)
                    val heading = when (dayStart) {
                        today -> "Today"
                        yesterday -> "Yesterday"
                        else -> displayFormatter.format(Date(dayStart))
                    }
                    item(key = "history-header-$dayKey") {
                        Text(heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    }
                    items(dayTracks, key = { it.trackId }) { track ->
                        Card(Modifier.fillMaxWidth().clickable { onPlay(track) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(track.artist ?: "Unknown artist", color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    Text("${timeFormatter.format(Date(track.playedAt))} · Played ${track.playCount} ${if (track.playCount == 1) "time" else "times"}", color = Muted, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { onPlay(track) }) { Text("Play") }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("Clear listening history?") },
            text = { Text("This removes your recently played list from this device. Your music files and playlists will not be deleted.") },
            confirmButton = { TextButton(onClick = { showClearConfirmation = false; onClear() }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { showClearConfirmation = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ThemeContent(selectedTheme: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Choose your look", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Your selected appearance is saved on this device.", color = Muted, style = MaterialTheme.typography.bodySmall)
        ThemeStore.BUILT_IN_THEMES.forEach { name ->
            val palette = themePalette(name)
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelect(name) },
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(Modifier.height(28.dp).fillMaxWidth(0.12f), color = palette.accent, shape = RoundedCornerShape(8.dp)) {}
                        Column {
                            Text(name, color = if (name == "Minimal White") Color(0xFF202020) else Color.White, fontWeight = FontWeight.SemiBold)
                            Text(if (name == "AMOLED Dark") "Deep black" else "${name} palette", color = if (name == "Minimal White") Color.DarkGray else Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (selectedTheme == name) Text("APPLIED", color = palette.accent, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private data class ThemePalette(val background: Color, val surface: Color, val accent: Color)

private fun themePalette(name: String): ThemePalette = when (name) {
    "Retro Vintage" -> ThemePalette(Color(0xFF211B16), Color(0xFF392D23), Color(0xFFD5A66D))
    "AMOLED Dark" -> ThemePalette(Color.Black, Color(0xFF101010), Color(0xFFB7B7B7))
    "Minimal White" -> ThemePalette(Color(0xFFF4F2ED), Color.White, Color(0xFF6B6255))
    "Luxury Gold" -> ThemePalette(Color(0xFF101010), Color(0xFF1D1D1D), Color(0xFFD9A441))
    "Nature Green" -> ThemePalette(Color(0xFF101F19), Color(0xFF1C3429), Color(0xFF8BC49A))
    "Synthwave" -> ThemePalette(Color(0xFF21152B), Color(0xFF392342), Color(0xFFD49AE8))
    "Ocean Blue" -> ThemePalette(Color(0xFF101C2C), Color(0xFF192B42), Color(0xFF65B9E8))
    else -> ThemePalette(Color(0xFF101010), Color(0xFF1D1D1D), Color(0xFFD9A441))
}

@Composable
private fun AccountContent(
    authRepository: AuthRepository?,
    email: String?,
    onEmailChanged: (String?) -> Unit,
    onNotice: (String) -> Unit
) {
    var inputEmail by remember { mutableStateOf(email.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Your account", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (authRepository == null) {
            Text("Firebase is not configured yet. Add app/google-services.json from your Firebase project and enable Email/Password sign-in.", color = Muted)
        } else if (email != null) {
            Text("Signed in as $email", color = MaterialTheme.colorScheme.primary)
            Text("Your local library remains available on this device. Cloud playlist sync is not connected yet.", color = Muted)
            OutlinedButton(onClick = { authRepository.signOut(); onEmailChanged(null); onNotice("Signed out") }) { Text("Sign out") }
        } else {
            OutlinedTextField(value = inputEmail, onValueChange = { inputEmail = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password (8+ characters for sign up)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy, onClick = {
                    busy = true
                    authRepository.signIn(inputEmail, password) { result ->
                        busy = false
                        result.onSuccess { onEmailChanged(it.email); onNotice("Welcome back") }
                            .onFailure { onNotice(it.localizedMessage ?: "Sign-in failed") }
                    }
                }) { Text("Sign in") }
                OutlinedButton(enabled = !busy, onClick = {
                    busy = true
                    authRepository.signUp(inputEmail, password) { result ->
                        busy = false
                        result.onSuccess {
                            onEmailChanged(null)
                            password = ""
                            onNotice("Account created. Verify your email, then sign in.")
                        }.onFailure { onNotice(it.localizedMessage ?: "Sign-up failed") }
                    }
                }) { Text("Create account") }
            }
            TextButton(enabled = !busy, onClick = {
                busy = true
                authRepository.resendVerificationEmail(inputEmail, password) { result ->
                    busy = false
                    result.onSuccess { onNotice("Verification email sent again. Check your inbox.") }
                        .onFailure { onNotice(it.localizedMessage ?: "Could not resend verification email") }
                }
            }) { Text("Resend verification email") }
            TextButton(enabled = !busy, onClick = {
                busy = true
                authRepository.sendPasswordReset(inputEmail) { result ->
                    busy = false
                    result.onSuccess { onNotice("Password reset email sent") }
                        .onFailure { onNotice(it.localizedMessage ?: "Could not send reset email") }
                }
            }) { Text("Forgot password?") }
            Text("Guest listening is limited to 15 distinct tracks. Registered accounts can continue listening without that guest cap.", color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun buildSmartRecommendations(
    tracks: List<LocalAudioTrack>,
    history: List<RecentlyPlayedEntity>,
    currentId: String?
): List<LocalAudioTrack> {
    if (tracks.isEmpty()) return emptyList()
    val historyById = history.associateBy { it.trackId }
    val current = tracks.firstOrNull { it.id == currentId }
    val currentGenre = current?.genre?.trim()?.takeIf { it.isNotEmpty() }
    val currentArtist = current?.artist?.trim()?.takeIf { it.isNotEmpty() }
    val recentIds = history.sortedByDescending { it.playedAt }.take(8).map { it.trackId }.toSet()
    return tracks.asSequence().filter { it.id != currentId }.sortedWith(
        compareByDescending<LocalAudioTrack> { track ->
            val played = historyById[track.id]
            val genreMatch = currentGenre != null && track.genre.equals(currentGenre, ignoreCase = true)
            val artistMatch = currentArtist != null && track.artist.equals(currentArtist, ignoreCase = true)
            (if (genreMatch) 100 else 0) + (if (artistMatch) 35 else 0) +
                ((played?.playCount ?: 0).coerceAtMost(20) * 2) +
                (if (track.genre.isNullOrBlank()) 0 else 5) +
                (if (track.id in recentIds) -18 else 12)
        }.thenBy { it.title.localeSafeLowercase() }
    ).take(8).toList()
}

private fun chooseVibeMatch(
    tracks: List<LocalAudioTrack>,
    currentUri: String?,
    recentlyPlayedIds: Set<String> = emptySet()
): LocalAudioTrack? {
    // The player supplies a content URI, while LocalAudioTrack.id is a database ID.
    // Compare like-for-like so autoplay never selects the track that just ended.
    val allAlternatives = tracks.filter { it.uri.toString() != currentUri }
    if (allAlternatives.isEmpty()) return null
    // Prefer tracks not heard recently; fall back to all alternatives when the library is small.
    val freshAlternatives = allAlternatives.filterNot { it.id in recentlyPlayedIds }
    val candidates = freshAlternatives.ifEmpty { allAlternatives }
    val moodWords = setOf(
        "sad", "sorrow", "heartbreak", "broken", "love", "romantic", "romance", "lofi", "chill",
        "calm", "peace", "relax", "happy", "party", "dance", "edm", "workout", "motivational",
        "devotional", "bhajan", "sufi", "acoustic", "instrumental", "piano", "rock", "pop", "rap",
        "hiphop", "jazz", "classical", "folk", "indie", "slow", "night", "rain", "travel"
    )
    fun words(track: LocalAudioTrack): Set<String> = listOfNotNull(track.title, track.artist, track.album, track.genre)
        .joinToString(" ").localeSafeLowercase()
        .replace(Regex("[^a-z0-9]+"), " ").split(' ')
        .filter { it.length > 2 }.toSet()
    val current = tracks.firstOrNull { it.uri.toString() == currentUri }
    val currentWords = current?.let(::words).orEmpty()
    val currentMoods = currentWords.intersect(moodWords)
    return candidates.maxWithOrNull(compareBy<LocalAudioTrack> { candidate ->
        val candidateWords = words(candidate)
        val sharedWords = currentWords.intersect(candidateWords).size
        val sharedMood = currentMoods.intersect(candidateWords).size
        // Shared mood/genre terms outrank generic title overlap; stable tie-break by title.
        val sameGenre = !candidate.genre.isNullOrBlank() && candidate.genre.equals(current?.genre, ignoreCase = true)
        val sameArtist = !candidate.artist.isNullOrBlank() && candidate.artist.equals(current?.artist, ignoreCase = true)
        (if (sameGenre) 12 else 0) + (if (sameArtist) 3 else 0) + sharedMood * 5 + sharedWords
    }.thenBy { it.title.localeSafeLowercase() })
        ?.takeIf { candidate ->
            val score = (currentWords.intersect(words(candidate))).size
            // If metadata gives no clue, choose a different local track rather than stopping.
            score > 0 || candidates.size == 1 || currentMoods.isEmpty()
        } ?: candidates.randomOrNull()
}

private fun formatTime(milliseconds: Float): String {
    val totalSeconds = (milliseconds / 1000).toInt().coerceAtLeast(0)
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}