package com.tutouch.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.tutouch.app.hid.HidConstants

private enum class KeyboardInputMode(val label: String) {
    LIVE("Live Typing"),
    BATCH("Batch Send"),
}

@Composable
fun KeyboardScreen(
    hapticsEnabled: Boolean,
    onTapKey: (keyCode: Int, modifiers: Int) -> Unit,
    onSendTextBatch: (text: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var mode by rememberSaveable { mutableStateOf(KeyboardInputMode.LIVE) }
    var batchText by rememberSaveable { mutableStateOf("") }
    var lastSentPreview by rememberSaveable { mutableStateOf("") }

    // Sentinel anchor lets Live Mode detect Backspace even when the visible field looks empty.
    var liveFieldValue by remember {
        mutableStateOf(TextFieldValue(text = LIVE_ANCHOR, selection = TextRange(LIVE_ANCHOR.length)))
    }

    fun triggerHaptic() {
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            KeyboardInputMode.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = mode == option,
                    onClick = {
                        triggerHaptic()
                        mode = option
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = KeyboardInputMode.entries.size,
                    ),
                ) {
                    Text(text = option.label)
                }
            }
        }

        if (mode == KeyboardInputMode.LIVE) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Keystrokes are sent to your connected device immediately as you type.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = liveFieldValue,
                        onValueChange = { updated ->
                            val cleanNew = updated.text.replace(LIVE_ANCHOR, "")
                            when {
                                updated.text.isEmpty() -> {
                                    onTapKey(HidConstants.KEY_BACKSPACE, HidConstants.MOD_NONE)
                                    lastSentPreview = "⌫ Backspace"
                                }

                                cleanNew.isNotEmpty() -> {
                                    onSendTextBatch(cleanNew)
                                    lastSentPreview = cleanNew.replace("\n", "↵")
                                }
                            }
                            liveFieldValue = TextFieldValue(
                                text = LIVE_ANCHOR,
                                selection = TextRange(LIVE_ANCHOR.length),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = "Tap here to type live") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                triggerHaptic()
                                onTapKey(HidConstants.KEY_ENTER, HidConstants.MOD_NONE)
                                lastSentPreview = "↵ Enter"
                            },
                        ),
                    )

                    if (lastSentPreview.isNotEmpty()) {
                        Text(
                            text = "Last sent: $lastSentPreview",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Compose a full search query, URL, or login text, then send it all at once.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = batchText,
                        onValueChange = { batchText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        label = { Text(text = "Text to send") },
                        placeholder = { Text(text = "e.g., https://youtube.com or movie title") },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send,
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (batchText.isNotEmpty()) {
                                    triggerHaptic()
                                    onSendTextBatch(batchText + "\n")
                                    batchText = ""
                                }
                            },
                        ),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                triggerHaptic()
                                batchText = ""
                            },
                            enabled = batchText.isNotEmpty(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Clear")
                        }

                        FilledTonalButton(
                            onClick = {
                                if (batchText.isNotEmpty()) {
                                    triggerHaptic()
                                    onSendTextBatch(batchText)
                                    batchText = ""
                                }
                            },
                            enabled = batchText.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = "Send")
                        }

                        Button(
                            onClick = {
                                if (batchText.isNotEmpty()) {
                                    triggerHaptic()
                                    onSendTextBatch(batchText + "\n")
                                    batchText = ""
                                }
                            },
                            enabled = batchText.isNotEmpty(),
                            modifier = Modifier.weight(1.2f),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Send + ↵")
                        }
                    }
                }
            }
        }

        // Quick Utility Keys
        Text(
            text = "Quick Keys",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UtilityKeyButton(
                label = "Esc",
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_ESCAPE, HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1f),
            )
            UtilityKeyButton(
                label = "Tab",
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_TAB, HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1f),
            )
            UtilityKeyButton(
                label = "Super",
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_NONE, HidConstants.MOD_LEFT_GUI)
                },
                modifier = Modifier.weight(1f),
            )
            UtilityKeyButton(
                label = "Del",
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_DELETE, HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UtilityKeyButton(
                label = "Space",
                icon = Icons.Rounded.SpaceBar,
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_SPACE, HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1.4f),
            )
            UtilityKeyButton(
                label = "Backspace",
                icon = Icons.AutoMirrored.Rounded.Backspace,
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_BACKSPACE, HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1.1f),
            )
            UtilityKeyButton(
                label = "Enter",
                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                accent = true,
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_ENTER, HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            UtilityKeyButton(
                label = "Select All",
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_A, HidConstants.MOD_LEFT_CTRL)
                },
                modifier = Modifier.weight(1f),
            )
            UtilityKeyButton(
                label = "Copy",
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_A + 2, HidConstants.MOD_LEFT_CTRL)
                },
                modifier = Modifier.weight(1f),
            )
            UtilityKeyButton(
                label = "Paste",
                onClick = {
                    triggerHaptic()
                    onTapKey(HidConstants.KEY_A + 21, HidConstants.MOD_LEFT_CTRL)
                },
                modifier = Modifier.weight(1f),
            )
            UtilityKeyButton(
                label = "Clear",
                onClick = {
                    triggerHaptic()
                    batchText = ""
                    lastSentPreview = ""
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun UtilityKeyButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    accent: Boolean = false,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (accent) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            1.dp,
            if (accent) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier.height(50.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(18.dp),
                    tint = if (accent) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (accent) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )
        }
    }
}

private const val LIVE_ANCHOR = "\u200B"
