package com.mymusic.app

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri,
    val durationMs: Long
)

fun loadSongs(context: Context): List<Song> {
    val list = mutableListOf<Song>()
    val collection = if (Build.VERSION.SDK_INT >= 29) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 30000"
    context.contentResolver.query(
        collection, projection, selection, null,
        "${MediaStore.Audio.Media.TITLE} ASC"
    )?.use { c ->
        val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        while (c.moveToNext()) {
            val id = c.getLong(idCol)
            list.add(
                Song(
                    id = id,
                    title = c.getString(titleCol) ?: "Unknown",
                    artist = c.getString(artistCol) ?: "Unknown artist",
                    uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                    ),
                    durationMs = c.getLong(durCol)
                )
            )
        }
    }
    return list
}

class PlayerState(private val context: Context) {
    private var mp: MediaPlayer? = null
    var songs by mutableStateOf<List<Song>>(emptyList())
    var currentIndex by mutableIntStateOf(-1)
    var isPlaying by mutableStateOf(false)
    var positionMs by mutableLongStateOf(0L)

    val current: Song? get() = songs.getOrNull(currentIndex)

    fun play(index: Int) {
        val song = songs.getOrNull(index) ?: return
        mp?.release()
        currentIndex = index
        positionMs = 0L
        isPlaying = false
        val p = MediaPlayer()
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build()
        )
        try {
            p.setDataSource(context, song.uri)
        } catch (e: Exception) {
            p.release()
            return
        }
        p.setOnPreparedListener {
            it.start()
            isPlaying = true
        }
        p.setOnCompletionListener { next() }
        p.setOnErrorListener { _, _, _ ->
            isPlaying = false
            true
        }
        p.prepareAsync()
        mp = p
    }

    fun toggle() {
        val p = mp ?: return
        try {
            if (p.isPlaying) {
                p.pause()
                isPlaying = false
            } else {
                p.start()
                isPlaying = true
            }
        } catch (e: IllegalStateException) {
            isPlaying = false
        }
    }

    fun next() {
        if (songs.isNotEmpty()) play((currentIndex + 1) % songs.size)
    }

    fun prev() {
        if (songs.isNotEmpty()) play((currentIndex - 1 + songs.size) % songs.size)
    }

    fun seekTo(ms: Long) {
        try {
            mp?.seekTo(ms.toInt())
            positionMs = ms
        } catch (e: IllegalStateException) {
        }
    }

    fun tick() {
        val p = mp ?: return
        if (isPlaying) {
            try {
                positionMs = p.currentPosition.toLong()
            } catch (e: IllegalStateException) {
            }
        }
    }

    fun release() {
        mp?.release()
        mp = null
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var player: PlayerState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = PlayerState(this)
        setContent {
            MusicTheme {
                MusicApp(player)
            }
        }
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}

@Composable
fun MusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF9B84FF),
            background = Color(0xFF0F0F13),
            surface = Color(0xFF1A1A21),
            onBackground = Color(0xFFF2F2F6),
            onSurface = Color(0xFFF2F2F6)
        ),
        content = content
    )
}

fun fmt(ms: Long): String {
    val totalSec = (ms / 1000).toInt()
    val m = totalSec / 60
    val s = totalSec % 60
    return "$m:${if (s < 10) "0" else ""}$s"
}

@Composable
fun MusicApp(player: PlayerState) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }

    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(permission)
    }
    LaunchedEffect(granted) {
        if (granted) player.songs = loadSongs(context)
    }
    LaunchedEffect(Unit) {
        while (true) {
            player.tick()
            delay(250)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Text(
                "My Music",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp)
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (!granted) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Allow access to your music to see your songs.",
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { launcher.launch(permission) },
                            modifier = Modifier.padding(top = 16.dp)
                        ) { Text("Allow") }
                    }
                } else if (player.songs.isEmpty()) {
                    Text(
                        "No songs found on this phone.",
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF9A9AA8)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        itemsIndexed(player.songs, key = { _, s -> s.id }) { i, s ->
                            SongRow(s, i == player.currentIndex) { player.play(i) }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = player.current != null,
                enter = slideInVertically(tween(350)) { it } + fadeIn(tween(350)),
                exit = slideOutVertically(tween(250)) { it } + fadeOut(tween(250))
            ) {
                MiniPlayer(player)
            }
        }
    }
}

@Composable
fun SongRow(song: Song, active: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (active) Color(0xFF2A2440) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(300),
        label = "rowBg"
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
            Text(
                song.artist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                color = Color(0xFF9A9AA8)
            )
        }
    }
}

@Composable
fun MiniPlayer(player: PlayerState) {
    val song = player.current ?: return
    val duration = song.durationMs.coerceAtLeast(1L)
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Text(
            song.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            song.artist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.sp,
            color = Color(0xFF9A9AA8)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Slider(
                value = player.positionMs.coerceIn(0L, duration).toFloat(),
                onValueChange = { player.seekTo(it.toLong()) },
                valueRange = 0f..duration.toFloat(),
                modifier = Modifier.weight(1f)
            )
            Text(
                "${fmt(player.positionMs)} / ${fmt(duration)}",
                fontSize = 12.sp,
                color = Color(0xFF9A9AA8),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { player.prev() }) {
                Text("⏮", fontSize = 24.sp)
            }
            Box(
                Modifier
                    .padding(horizontal = 12.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { player.toggle() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (player.isPlaying) "❚❚" else "▶",
                    color = Color.Black,
                    fontSize = 20.sp
                )
            }
            TextButton(onClick = { player.next() }) {
                Text("⏭", fontSize = 24.sp)
            }
        }
    }
}
