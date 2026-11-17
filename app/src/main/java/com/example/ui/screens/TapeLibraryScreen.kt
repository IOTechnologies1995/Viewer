package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.TapeEntity
import com.example.player.formatVcrTimecode
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.BrushedGrey
import com.example.ui.theme.ButtonSurfaceGrey
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.DeckSurfaceGrey
import com.example.ui.theme.EngravedSilver
import com.example.ui.theme.VfdCyan
import com.example.ui.theme.VfdCyanContainer
import com.example.ui.theme.VfdGlassBlack

@Composable
fun TapeLibraryScreen(
    tapes: List<TapeEntity>,
    activeVideoId: String?,
    onSelectTape: (TapeEntity) -> Unit,
    onToggleFavorite: (TapeEntity) -> Unit,
    onDeleteTape: (String) -> Unit,
    onOpenLoadLink: () -> Unit,
    onOpenTuner: () -> Unit,
    onBackToDeck: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBackToDeck()
    }

    var starredOnly by remember { mutableStateOf(false) }
    val filteredTapes = remember(tapes, starredOnly) {
        if (starredOnly) tapes.filter { it.isFavorite } else tapes
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChassisBlack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cassette Rack Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterPill(
                    label = "ALL TAPES (${tapes.size})",
                    selected = !starredOnly,
                    onClick = { starredOnly = false }
                )
                FilterPill(
                    label = "STARRED",
                    selected = starredOnly,
                    onClick = { starredOnly = true }
                )
            }
            Button(
                onClick = onOpenLoadLink,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VfdCyan,
                    contentColor = ChassisBlack
                ),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("library_load_url_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("LOAD URL", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (filteredTapes.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeckPanelDark)
                    .border(1.5.dp, BezelGrey, RoundedCornerShape(12.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = VfdCyan,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = if (starredOnly) "NO STARRED CASSETTES" else "TAPE RACK EMPTY",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = "Every YouTube video you insert into the VCR deck is indexed here with your playback position, speed, and cue markers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EngravedSilver,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenTuner,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VfdCyan,
                                contentColor = ChassisBlack
                            ),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("BROWSE YOUTUBE", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onOpenLoadLink,
                            border = androidx.compose.foundation.BorderStroke(1.dp, CrispSilver),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispWhite),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PASTE LINK", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(filteredTapes, key = { it.videoId }) { tape ->
                    CassetteTapeCard(
                        tape = tape,
                        isLoadedInDeck = tape.videoId == activeVideoId,
                        onInsert = { onSelectTape(tape) },
                        onToggleFavorite = { onToggleFavorite(tape) },
                        onDelete = { onDeleteTape(tape.videoId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) VfdCyanContainer else ButtonSurfaceGrey)
            .border(1.dp, if (selected) VfdCyan else BezelGrey, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) VfdCyan else CrispSilver
        )
    }
}

@Composable
private fun CassetteTapeCard(
    tape: TapeEntity,
    isLoadedInDeck: Boolean,
    onInsert: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DeckPanelDark)
            .border(
                width = if (isLoadedInDeck) 1.5.dp else 1.dp,
                color = if (isLoadedInDeck) VfdCyan else BezelGrey,
                shape = shape
            )
            .clickable { onInsert() }
            .padding(10.dp)
            .testTag("tape_card_${tape.videoId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 112.dp, height = 64.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(VfdGlassBlack)
                    .border(1.dp, BrushedGrey, RoundedCornerShape(6.dp))
            ) {
                AsyncImage(
                    model = tape.thumbnailUrl,
                    contentDescription = tape.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isLoadedInDeck) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(VfdCyan, RoundedCornerShape(bottomEnd = 4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "IN DECK",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChassisBlack
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = tape.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tape.channelName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EngravedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val posText = formatVcrTimecode(tape.lastPositionSeconds)
                    val durText = if (tape.durationSeconds > 0) formatVcrTimecode(tape.durationSeconds) else "--:--"
                    Text(
                        text = "$posText / $durText",
                        style = MaterialTheme.typography.labelSmall,
                        color = VfdCyan
                    )
                    if (tape.playbackSpeed != 1.0f) {
                        Text(
                            text = "${tape.playbackSpeed}X",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrispSilver
                        )
                    }
                    if (tape.loopStartSeconds != null && tape.loopEndSeconds != null) {
                        Text(
                            text = "A↔B",
                            style = MaterialTheme.typography.labelSmall,
                            color = VfdCyan
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (tape.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite Tape",
                        tint = if (tape.isFavorite) VfdCyan else EngravedSilver
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove Tape",
                        tint = EngravedSilver
                    )
                }
            }
        }

        if (tape.durationSeconds > 0.0) {
            val frac = (tape.lastPositionSeconds / tape.durationSeconds).toFloat().coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { frac },
                color = VfdCyan,
                trackColor = DeckSurfaceGrey,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}
