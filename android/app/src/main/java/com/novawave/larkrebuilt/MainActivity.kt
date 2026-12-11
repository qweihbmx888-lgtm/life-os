package com.novawave.larkrebuilt

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

private data class Track(val id: Long, val title: String, val artist: String, val album: String, val uri: Uri, val duration: Long)
private data class VideoFile(val id: Long, val title: String, val uri: Uri, val duration: Long)
private enum class LibraryTab(val label: String) { SONGS("Songs"), ALBUMS("Albums"), ARTISTS("Artists"), VIDEOS("Videos") }

class MainActivity : ComponentActivity() {
    private lateinit var player: ExoPlayer
    private var tracks by mutableStateOf<List<Track>>(emptyList())
    private var videos by mutableStateOf<List<VideoFile>>(emptyList())
    private var permissionGranted by mutableStateOf(false)
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permissionGranted = if (Build.VERSION.SDK_INT >= 33) result[Manifest.permission.READ_MEDIA_AUDIO] == true else result[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        if (permissionGranted) loadLibrary()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(), true
            )
        }
        val audioPermission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        permissionGranted = ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED
        if (permissionGranted) loadLibrary() else {
            val permissions = if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            permissionLauncher.launch(permissions)
        }
        setContent { NovaPlayerApp(tracks, videos, player, permissionGranted, { requestMediaPermissions() }) }
    }

    private fun requestMediaPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        permissionLauncher.launch(permissions)
    }

    private fun loadLibrary() {
        val audio = mutableListOf<Track>()
        val audioUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION)
        contentResolver.query(audioUri, projection, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                audio += Track(id, c.getString(titleCol) ?: "Unknown title", c.getString(artistCol) ?: "Unknown artist", c.getString(albumCol) ?: "Unknown album", ContentUris.withAppendedId(audioUri, id), c.getLong(durationCol))
            }
        }
        val video = mutableListOf<VideoFile>()
        val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val canReadVideo = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        if (canReadVideo) {
            contentResolver.query(videoUri, arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.TITLE, MediaStore.Video.Media.DURATION), null, null, MediaStore.Video.Media.DATE_ADDED + " DESC")?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val durationCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    video += VideoFile(id, c.getString(titleCol) ?: "Video", ContentUris.withAppendedId(videoUri, id), c.getLong(durationCol))
                }
            }
        }
        tracks = audio
        videos = video
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}

@Composable
private fun NovaPlayerApp(tracks: List<Track>, videos: List<VideoFile>, player: ExoPlayer, hasPermission: Boolean, requestPermission: () -> Unit) {
    val bg = Color(0xFF090B12)
    val panel = Color(0xFF151925)
    val accent = Color(0xFF9B7BFF)
    var tab by remember { mutableStateOf(LibraryTab.SONGS) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Track?>(null) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    var showPlayer by remember { mutableStateOf(false) }
    var shuffle by remember { mutableStateOf(false) }
    var repeat by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var dark by remember { mutableStateOf(true) }
    val filtered = tracks.filter { it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    MaterialTheme(colorScheme = darkColorScheme(background = bg, surface = panel, primary = accent, onBackground = Color.White, onSurface = Color.White)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF17142A), bg, bg)))) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("NOVA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                        Text("Your sound. Your space.", color = Color(0xFF9298AA), fontSize = 12.sp)
                    }
                    IconButton(onClick = { dark = !dark }) { Icon(Icons.Default.DarkMode, null, tint = Color.White) }
                    IconButton(onClick = requestPermission) { Icon(Icons.Default.Refresh, "Refresh library", tint = Color.White) }
                }
                Spacer(Modifier.height(22.dp))
                Text("Your library", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                Text("${tracks.size} songs  •  ${videos.size} videos", color = Color(0xFF9BA1B4), fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Search your library…", color = Color(0xFF7F879B)) }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, shape = RoundedCornerShape(18.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFF30364A), focusedBorderColor = accent))
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LibraryTab.entries.forEach { item ->
                        val active = tab == item
                        Surface(onClick = { tab = item }, color = if (active) accent.copy(alpha = .22f) else panel, shape = RoundedCornerShape(30.dp), border = if (active) androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = .65f)) else null) {
                            Text(item.label, Modifier.padding(horizontal = 15.dp, vertical = 10.dp), color = if (active) Color.White else Color(0xFF9BA1B4), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (!hasPermission) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.LibraryMusic, null, tint = accent, modifier = Modifier.size(52.dp))
                        Text("Allow media access", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Nova needs access to find music and videos on your phone.", color = Color(0xFF9BA1B4))
                        Button(onClick = requestPermission) { Text("Grant access") }
                    } }
                } else {
                    when (tab) {
                        LibraryTab.SONGS -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            itemsIndexed(filtered, key = { _, t -> t.id }) { index, track ->
                                TrackRow(track, index, selected?.id == track.id && playing, panel) {
                                    selected = track; showPlayer = true
                                    player.setMediaItems(filtered.map { MediaItem.fromUri(it.uri) }, index, 0); player.prepare(); player.play()
                                }
                            }
                        }
                        LibraryTab.ALBUMS -> LazyColumn(Modifier.weight(1f)) {
                            itemsIndexed(tracks.map { it.album }.distinct().filter { it.contains(query, true) }) { _, album ->
                                SimpleRow(Icons.Default.Album, album, "${tracks.count { it.album == album }} tracks", panel) { tab = LibraryTab.SONGS; query = album }
                            }
                        }
                        LibraryTab.ARTISTS -> LazyColumn(Modifier.weight(1f)) {
                            itemsIndexed(tracks.map { it.artist }.distinct().filter { it.contains(query, true) }) { _, artist ->
                                SimpleRow(Icons.Default.Person, artist, "${tracks.count { it.artist == artist }} tracks", panel) { tab = LibraryTab.SONGS; query = artist }
                            }
                        }
                        LibraryTab.VIDEOS -> LazyColumn(Modifier.weight(1f)) {
                            itemsIndexed(videos.filter { it.title.contains(query, true) }) { _, video ->
                                SimpleRow(Icons.Default.Movie, video.title, duration(video.duration), panel) {
                                    player.setMediaItem(MediaItem.fromUri(video.uri)); player.prepare(); player.play(); showPlayer = true
                                }
                            }
                        }
                    }
                }
                if (selected != null || player.mediaItemCount > 0) {
                    MiniPlayer(selected?.title ?: "Now playing", selected?.artist ?: "Local media", playing, accent, panel, { player.seekToPreviousMediaItem() }, { if (player.isPlaying) player.pause() else player.play() }, { player.seekToNextMediaItem() }, { showPlayer = true })
                }
                Spacer(Modifier.height(12.dp))
            }
            if (showPlayer) {
                PlayerSheet(player, selected, accent, panel, { showPlayer = false }, { shuffle = !shuffle; player.shuffleModeEnabled = shuffle }, shuffle, { repeat = (repeat + 1) % 3; player.repeatMode = repeat }, repeat)
            }
        }
    }
}

@Composable private fun TrackRow(track: Track, index: Int, active: Boolean, panel: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (active) Color(0xFF29213E) else panel).clickable(onClick = onClick).padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF5E4A91), Color(0xFF242B43)))), contentAlignment = Alignment.Center) { Icon(Icons.Default.MusicNote, null, tint = Color.White) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(track.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = Color(0xFF9299AC), fontSize = 12.sp, maxLines = 1)
        }
        Text(duration(track.duration), color = Color(0xFF9299AC), fontSize = 11.sp)
        Icon(Icons.Default.MoreVert, null, tint = Color(0xFF8F96A9))
    }
}
@Composable private fun SimpleRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, panel: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(panel), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color(0xFFBBA8FF)) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) { Text(title, color = Color.White, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Color(0xFF9299AC), fontSize = 12.sp) }
        Icon(Icons.Default.ChevronRight, null, tint = Color.Gray)
    }
}
@Composable private fun MiniPlayer(title: String, artist: String, playing: Boolean, accent: Color, panel: Color, previous: () -> Unit, toggle: () -> Unit, next: () -> Unit, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF24243A)).clickable(onClick = open).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = .25f)), contentAlignment = Alignment.Center) { Icon(Icons.Default.GraphicEq, null, tint = accent) }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1); Text(artist, color = Color(0xFF9BA1B4), fontSize = 11.sp) }
        IconButton(onClick = previous) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White) }
        IconButton(onClick = toggle) { Icon(if (playing) Icons.Default.PauseCircle else Icons.Default.PlayCircle, null, tint = accent, modifier = Modifier.size(34.dp)) }
        IconButton(onClick = next) { Icon(Icons.Default.SkipNext, null, tint = Color.White) }
    }
}
@Composable private fun PlayerSheet(player: ExoPlayer, selected: Track?, accent: Color, panel: Color, close: () -> Unit, onShuffle: () -> Unit, shuffle: Boolean, onRepeat: () -> Unit, repeat: Int) {
    val position by remember { derivedStateOf { player.currentPosition } }
    val durationMs by remember { derivedStateOf { player.duration.coerceAtLeast(0L) } }
    var slider by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Color(0xF5090B12)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = close) { Icon(Icons.Default.KeyboardArrowDown, null, tint = Color.White) }
            Text("NOW PLAYING", color = Color(0xFFAAA2C8), fontSize = 11.sp, letterSpacing = 3.sp, modifier = Modifier.padding(top = 14.dp))
            IconButton(onClick = {}) { Icon(Icons.Default.MoreHoriz, null, tint = Color.White) }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(listOf(Color(0xFF7860B8), Color(0xFF252E49), Color(0xFF141827)))), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.GraphicEq, null, tint = Color.White.copy(alpha = .9f), modifier = Modifier.size(116.dp))
        }
        Spacer(Modifier.height(34.dp))
        Text(selected?.title ?: "Your music", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(selected?.artist ?: "Nova Player", color = Color(0xFF9BA1B4), fontSize = 14.sp)
        Spacer(Modifier.height(26.dp))
        Slider(value = if (dragging) slider else if (durationMs > 0) position.toFloat() / durationMs else 0f, onValueChange = { dragging = true; slider = it }, onValueChangeFinished = { player.seekTo((slider * durationMs).toLong()); dragging = false }, colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(duration(player.currentPosition), color = Color.Gray, fontSize = 11.sp); Text(duration(durationMs), color = Color.Gray, fontSize = 11.sp) }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onShuffle) { Icon(Icons.Default.Shuffle, null, tint = if (shuffle) accent else Color.LightGray) }
            IconButton(onClick = { player.seekToPreviousMediaItem() }) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(42.dp)) }
            FilledIconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }, modifier = Modifier.size(70.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent)) { Icon(if (player.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(36.dp)) }
            IconButton(onClick = { player.seekToNextMediaItem() }) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(42.dp)) }
            IconButton(onClick = onRepeat) { Icon(Icons.Default.Repeat, null, tint = if (repeat == Player.REPEAT_MODE_OFF) Color.LightGray else accent) }
        }
        Spacer(Modifier.weight(1f))
        Text("LOCAL MUSIC • PRIVATE BY DESIGN", color = Color(0xFF626A7D), fontSize = 10.sp, letterSpacing = 2.sp)
    }
}
private fun duration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
