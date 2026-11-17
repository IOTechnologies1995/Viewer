package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.remote.YouTubeUrlParser
import com.example.player.formatVcrTimecode
import com.example.ui.theme.BezelGrey
import com.example.ui.theme.ButtonSurfaceGrey
import com.example.ui.theme.ChassisBlack
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeckPanelDark
import com.example.ui.theme.EngravedSilver
import com.example.ui.theme.VfdCyan
import com.example.ui.theme.VfdCyanContainer
import com.example.ui.theme.VfdGlassBlack

@Composable
fun LoadTapeDialog(
    onDismiss: () -> Unit,
    onInsertVideoId: (String) -> Unit,
    onSearchYouTube: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var inputText by remember { mutableStateOf("") }
    val extractedId = remember(inputText) { YouTubeUrlParser.extractVideoId(inputText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeckPanelDark,
        titleContentColor = CrispWhite,
        textContentColor = CrispSilver,
        title = {
            Text(
                text = "INSERT YOUTUBE TAPE",
                style = MaterialTheme.typography.titleLarge,
                color = VfdCyan
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste any YouTube URL or 11-character video ID to load directly into the VCR deck, or type a search query to browse YouTube.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrispSilver
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text("https://youtu.be/... or search query", color = EngravedSilver)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VfdCyan,
                        unfocusedBorderColor = BezelGrey,
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        focusedContainerColor = VfdGlassBlack,
                        unfocusedContainerColor = VfdGlassBlack,
                        cursorColor = VfdCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("load_link_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) inputText = clip
                        },
                        border = androidx.compose.foundation.BorderStroke(1.dp, BezelGrey),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispWhite),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(
                            Icons.Default.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("PASTE CLIPBOARD", style = MaterialTheme.typography.labelSmall)
                    }

                    if (extractedId != null) {
                        Text(
                            text = "ID: $extractedId",
                            style = MaterialTheme.typography.labelMedium,
                            color = VfdCyan
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = inputText.trim()
                    if (extractedId != null) {
                        onInsertVideoId(extractedId)
                        onDismiss()
                    } else if (trimmed.isNotEmpty()) {
                        onSearchYouTube(trimmed)
                    }
                },
                enabled = inputText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VfdCyan,
                    contentColor = ChassisBlack
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("confirm_load_link_button")
            ) {
                Text(
                    text = if (extractedId != null) "INSERT TAPE" else "SEARCH YOUTUBE",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = CrispSilver, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
fun AddCueMarkerDialog(
    currentTimeSeconds: Double,
    onDismiss: () -> Unit,
    onSaveCue: (String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    val presets = listOf("INTRO", "CHORUS", "SOLO", "KEY TIP")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeckPanelDark,
        titleContentColor = CrispWhite,
        textContentColor = CrispSilver,
        title = {
            Text(
                text = "STAMP CUE @ ${formatVcrTimecode(currentTimeSeconds)}",
                style = MaterialTheme.typography.titleLarge,
                color = VfdCyan
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    placeholder = { Text("Cue label (e.g. Bridge, Demo)", color = EngravedSilver) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VfdCyan,
                        unfocusedBorderColor = BezelGrey,
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                        focusedContainerColor = VfdGlassBlack,
                        unfocusedContainerColor = VfdGlassBlack,
                        cursorColor = VfdCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cue_label_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (label == preset) VfdCyanContainer else ButtonSurfaceGrey)
                                .border(
                                    1.dp,
                                    if (label == preset) VfdCyan else BezelGrey,
                                    RoundedCornerShape(5.dp)
                                )
                                .clickable { label = preset }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (label == preset) VfdCyan else CrispWhite
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveCue(label.ifBlank { "CUE" }) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VfdCyan,
                    contentColor = ChassisBlack
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("confirm_add_cue_button")
            ) {
                Text("STAMP CUE", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = CrispSilver, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
