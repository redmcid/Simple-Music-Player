package com.redmcid.musicplayer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.redmcid.musicplayer.R
import com.redmcid.musicplayer.data.AppPreferences
import com.redmcid.musicplayer.data.PlayerSettings
import com.redmcid.musicplayer.data.Song
import kotlinx.coroutines.delay
import kotlin.math.max

@Composable
fun NowPlayingSheet(
    song: Song,
    playing: Boolean,
    position: Long,
    duration: Long,
    onDismiss: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    val settings by preferences.settings.collectAsState(initial = PlayerSettings())

    var hasArtwork by remember(song.artworkUri) { mutableStateOf(false) }
    var fit by remember(song.artworkUri) {
        mutableStateOf(CoverFitCache.get(song.artworkUri) ?: CoverFit())
    }
    var frameWidthPx by remember { mutableStateOf(0f) }

    LaunchedEffect(song.artworkUri) {
        fit = getOrAnalyzeCover(context, song.artworkUri)
    }

    // Posisi saat jari menggeser, dan posisi sementara setelah dilepas
    // sampai pemutar menyusul, supaya thumb tidak melompat balik
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    var pendingFraction by remember { mutableStateOf<Float?>(null) }
    val playbackFraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val shownFraction = scrubFraction ?: pendingFraction ?: playbackFraction
    val shownMs = if (duration > 0) (shownFraction * duration).toLong() else position

    LaunchedEffect(pendingFraction) {
        if (pendingFraction != null) {
            delay(1200)
            pendingFraction = null
        }
    }

    BackHandler(onBack = onDismiss)

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close_player),
                            tint = Color.White
                        )
                    }
                }
                Text(
                    stringResource(R.string.now_playing),
                    modifier = Modifier.weight(1f).padding(end = 52.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.weight(0.6f))

            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .onSizeChanged { frameWidthPx = it.width.toFloat() }
                    .shadow(
                        elevation = 15.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = Color.Black.copy(alpha = 0.4f),
                        spotColor = Color.Black.copy(alpha = 0.4f)
                    )
                    .clip(RoundedCornerShape(28.dp))
            ) {
                // Tanpa cover: tampilkan Rosette yang berputar sesuai pengaturan Visualizer
                if (!hasArtwork) {
                    RosetteVinyl(
                        playing = playing,
                        spinEnabled = settings.enableRosetteSpin,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                AsyncImage(
                    model = song.artworkUri,
                    contentDescription = song.album.ifBlank { song.title },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = fit.zoom
                            scaleX = s
                            scaleY = s
                            // Geser agar area isi berada tepat di tengah kotak
                            translationX = -s * (fit.centerX - 0.5f) * frameWidthPx * max(1f, fit.aspect)
                            translationY = -s * (fit.centerY - 0.5f) * frameWidthPx * max(1f, 1f / fit.aspect)
                        },
                    contentScale = ContentScale.Crop,
                    onSuccess = { hasArtwork = true },
                    onError = { hasArtwork = false }
                )
            }

            Spacer(Modifier.height(24.dp))
            Column(Modifier.fillMaxWidth()) {
                Text(
                    song.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    artistLabel(song.artist),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                )
            }

            Spacer(Modifier.height(20.dp))
            WavySeekBar(
                shownFraction = shownFraction,
                isPlaying = playing,
                isScrubbing = scrubFraction != null,
                onScrubChange = { scrubFraction = it },
                onScrubEnd = { fraction ->
                    scrubFraction = null
                    pendingFraction = fraction
                    if (duration > 0) onSeek((duration * fraction).toLong())
                }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TimeChip(formatPlayerTime(shownMs))
                TimeChip(formatPlayerTime(duration))
            }

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SideButton(
                    icon = Icons.Rounded.SkipPrevious,
                    label = stringResource(R.string.previous),
                    shape = RoundedCornerShape(topStart = 40.dp, bottomStart = 40.dp, topEnd = 16.dp, bottomEnd = 16.dp),
                    onClick = onPrevious
                )
                Surface(
                    onClick = onToggle,
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(width = 120.dp, height = 88.dp)
                        .shadow(
                            elevation = 15.dp,
                            shape = RoundedCornerShape(32.dp),
                            ambientColor = Color.Black.copy(alpha = 0.4f),
                            spotColor = Color.Black.copy(alpha = 0.4f)
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                SideButton(
                    icon = Icons.Rounded.SkipNext,
                    label = stringResource(R.string.next),
                    shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 40.dp, bottomEnd = 40.dp),
                    onClick = onNext
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TimeChip(text: String) {
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SideButton(icon: ImageVector, label: String, shape: Shape, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier
            .size(width = 72.dp, height = 68.dp)
            .shadow(
                elevation = 15.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.4f),
                spotColor = Color.Black.copy(alpha = 0.4f)
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }
}

private fun formatPlayerTime(milliseconds: Long): String {
    if (milliseconds <= 0) return "0:00"
    val seconds = milliseconds / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
