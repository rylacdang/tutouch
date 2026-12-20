package com.tutouch.app.ui.components

import android.app.Activity
import android.content.ClipboardManager
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.KeyCodeMapper
import com.tutouch.app.hid.QuickShortcut
import com.tutouch.app.hid.RemoteAction
import com.tutouch.app.ui.theme.TuTouchTokens
import kotlinx.coroutines.delay

private enum class KeyboardEntryMode(val label: String) {
    LIVE("Live"),
    BATCH("Batch"),
    NUMPAD("Numpad"),
}

private data class InputFeedback(
    val message: String,
    val isError: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyboardSheet(
    hapticsEnabled: Boolean,
    quickShortcuts: List<QuickShortcut>,
    onTapKey: (keyCode: Int, modifiers: Int) -> Unit,
    onTapRemoteAction: (RemoteAction) -> Unit,
    onSendTextBatch: (text: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    var mode by rememberSaveable { mutableStateOf(KeyboardEntryMode.LIVE) }
    var batchText by rememberSaveable { mutableStateOf("") }
    var lastSentPreview by rememberSaveable { mutableStateOf("") }
    var inputFeedback by remember { mutableStateOf<InputFeedback?>(null) }
    var liveFieldValue by remember {
        mutableStateOf(TextFieldValue(text = LIVE_ANCHOR, selection = TextRange(LIVE_ANCHOR.length)))
    }

    fun triggerHaptic() {
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            return@rememberLauncherForActivityResult
        }
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        if (spoken.isEmpty()) {
            inputFeedback = InputFeedback(
                message = "No speech recognized. Try speaking again.",
                isError = true,
            )
            return@rememberLauncherForActivityResult
        }

        if (mode == KeyboardEntryMode.BATCH) {
            batchText = if (batchText.isBlank()) spoken else "$batchText $spoken"
            inputFeedback = InputFeedback(
                message = "Added dictated text — review or tap Send.",
                isError = false,
            )
        } else {
            val strokes = KeyCodeMapper.mapText(spoken)
            if (strokes.isEmpty()) {
                inputFeedback = InputFeedback(
                    message = "Dictated text has no supported characters to type.",
                    isError = true,
                )
                return@rememberLauncherForActivityResult
            }
            val skippedCount = spoken.length - strokes.size
            onSendTextBatch(spoken)
            val charLabel = if (strokes.size == 1) "character" else "characters"
            lastSentPreview = spoken
            inputFeedback = InputFeedback(
                message = if (skippedCount > 0) {
                    "Dictated ${strokes.size} $charLabel ($skippedCount unsupported skipped)."
                } else {
                    "Dictated ${strokes.size} $charLabel to connected device."
                },
                isError = false,
            )
        }
    }

    fun startVoiceDictation() {
        triggerHaptic()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to type on connected device")
        }
        val canResolve = context.packageManager.resolveActivity(intent, 0) != null
        if (!canResolve) {
            inputFeedback = InputFeedback(
                message = "Voice typing is unavailable — no speech service installed on this phone.",
                isError = true,
            )
            return
        }
        runCatching {
            speechLauncher.launch(intent)
        }.onFailure {
            inputFeedback = InputFeedback(
                message = "Could not launch voice typing on this device.",
                isError = true,
            )
        }
    }

    fun pastePhoneClipboard() {
        triggerHaptic()
        val clipboardManager = context.getSystemService(ClipboardManager::class.java)
        val rawText = clipboardManager
            ?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
            .orEmpty()
        val normalized = rawText.replace("\r\n", "\n")

        if (normalized.isEmpty()) {
            inputFeedback = InputFeedback(
                message = "Phone clipboard is empty.",
                isError = true,
            )
            return
        }

        val wasTruncated = normalized.length > MAX_CLIPBOARD_PASTE_CHARS
        val textToSend = if (wasTruncated) {
            normalized.take(MAX_CLIPBOARD_PASTE_CHARS)
        } else {
            normalized
        }
        val strokes = KeyCodeMapper.mapText(textToSend)
        if (strokes.isEmpty()) {
            inputFeedback = InputFeedback(
                message = "Clipboard has no supported text characters to type.",
                isError = true,
            )
            return
        }

        val skippedCount = textToSend.length - strokes.size
        onSendTextBatch(textToSend)
        val charLabel = if (strokes.size == 1) "character" else "characters"
        lastSentPreview = "Clipboard (${strokes.size} $charLabel)"
        inputFeedback = InputFeedback(
            message = when {
                wasTruncated -> "Pasting first ${strokes.size} $charLabel (max $MAX_CLIPBOARD_PASTE_CHARS)."
                skippedCount > 0 -> "Pasting ${strokes.size} $charLabel ($skippedCount unsupported skipped)."
                else -> "Pasting ${strokes.size} $charLabel to connected device."
            },
            isError = false,
        )
    }

    LaunchedEffect(mode) {
        if (mode == KeyboardEntryMode.NUMPAD) {
            keyboardController?.hide()
        } else {
            delay(120L)
            runCatching { focusRequester.requestFocus() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Sheet header with close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Keyboard",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close keyboard",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Sculpted recessed Live / Batch / Numpad mode switch matching v2 hardware language
            SkeuoRecessedContainer(
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val hw = TuTouchTokens.colors
                    KeyboardEntryMode.entries.forEach { option ->
                        val isSelected = mode == option
                        val pillShape = RoundedCornerShape(999.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .shadow(
                                                elevation = 3.dp,
                                                shape = pillShape,
                                                ambientColor = hw.keycapShadow,
                                                spotColor = hw.keycapShadow,
                                                clip = false,
                                            )
                                            .clip(pillShape)
                                            .drawWithCache {
                                                val fill = Brush.verticalGradient(
                                                    colors = listOf(hw.vermilionTop, hw.vermilionBottom),
                                                )
                                                onDrawBehind { drawRect(brush = fill) }
                                            }
                                            .border(
                                                BorderStroke(1.dp, hw.vermilionRim.copy(alpha = 0.7f)),
                                                shape = pillShape,
                                            )
                                    } else {
                                        Modifier.clip(pillShape)
                                    },
                                )
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .clickable {
                                    triggerHaptic()
                                    mode = option
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            when (mode) {
                KeyboardEntryMode.LIVE -> {
                    OutlinedTextField(
                        value = liveFieldValue,
                        onValueChange = { updated ->
                            val cleanNew = updated.text.replace(LIVE_ANCHOR, "")
                            when {
                                updated.text.isEmpty() -> {
                                    onTapKey(HidConstants.KEY_BACKSPACE, HidConstants.MOD_NONE)
                                    lastSentPreview = "Backspace"
                                }

                                cleanNew.isNotEmpty() -> {
                                    onSendTextBatch(cleanNew)
                                    lastSentPreview = cleanNew.replace("\n", "Enter")
                                }
                            }
                            liveFieldValue = TextFieldValue(
                                text = LIVE_ANCHOR,
                                selection = TextRange(LIVE_ANCHOR.length),
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        shape = MaterialTheme.shapes.medium,
                        label = { Text(text = "Type directly to connected device") },
                        supportingText = if (lastSentPreview.isNotEmpty()) {
                            {
                                Text(
                                    text = "Sent: $lastSentPreview",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        } else {
                            null
                        },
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
                                lastSentPreview = "Enter"
                            },
                        ),
                    )
                }

                KeyboardEntryMode.BATCH -> {
                    OutlinedTextField(
                        value = batchText,
                        onValueChange = { batchText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        shape = MaterialTheme.shapes.medium,
                        minLines = 2,
                        maxLines = 4,
                        label = { Text(text = "Compose text, search query, or URL") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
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
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear text",
                                modifier = Modifier.size(18.dp),
                            )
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
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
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
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Send & Enter")
                        }
                    }
                }

                KeyboardEntryMode.NUMPAD -> {
                    NumpadGrid(
                        lastSentPreview = lastSentPreview,
                        onDigitClick = { digit ->
                            triggerHaptic()
                            KeyCodeMapper.mapDigit(digit)?.let { code ->
                                onTapKey(code, HidConstants.MOD_NONE)
                                lastSentPreview = digit.toString()
                            }
                        },
                        onBackspaceClick = {
                            triggerHaptic()
                            onTapKey(HidConstants.KEY_BACKSPACE, HidConstants.MOD_NONE)
                            lastSentPreview = "Backspace"
                        },
                        onEnterClick = {
                            triggerHaptic()
                            onTapKey(HidConstants.KEY_ENTER, HidConstants.MOD_NONE)
                            lastSentPreview = "Enter"
                        },
                    )
                }
            }

            if (mode != KeyboardEntryMode.NUMPAD) {
                // Quick phone-assist row: Voice Dictation + Paste Phone Clipboard
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val hw = TuTouchTokens.colors
                    SkeuoActionButton(
                        contentDescriptionText = "Voice dictation",
                        shape = RoundedCornerShape(999.dp),
                        topColor = if (hw.isLight) hw.keycapTop else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                        bottomColor = if (hw.isLight) hw.keycapBottom else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        rimColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        borderBottomColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        shadowElevation = 3.dp,
                        onClick = ::startVoiceDictation,
                        modifier = Modifier
                            .weight(0.88f)
                            .height(48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Dictate",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (hw.isLight) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    SkeuoActionButton(
                        contentDescriptionText = "Paste phone clipboard",
                        shape = RoundedCornerShape(999.dp),
                        topColor = if (hw.isLight) hw.keycapTop else MaterialTheme.colorScheme.secondaryContainer,
                        bottomColor = if (hw.isLight) hw.keycapBottom else hw.keycapBottom,
                        rimColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
                        borderBottomColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                        shadowElevation = 3.dp,
                        onClick = ::pastePhoneClipboard,
                        modifier = Modifier
                            .weight(1.12f)
                            .height(48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Paste Clipboard",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (hw.isLight) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                inputFeedback?.let { feedback ->
                    Text(
                        text = feedback.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (feedback.isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Quick utility keys row 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SheetKeycap(
                    label = "Esc",
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_ESCAPE, HidConstants.MOD_NONE)
                    },
                    modifier = Modifier.weight(1f),
                )
                SheetKeycap(
                    label = "Tab",
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_TAB, HidConstants.MOD_NONE)
                    },
                    modifier = Modifier.weight(1f),
                )
                SheetKeycap(
                    label = "Super",
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_NONE, HidConstants.MOD_LEFT_GUI)
                    },
                    modifier = Modifier.weight(1f),
                )
                SheetKeycap(
                    label = "Del",
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_DELETE, HidConstants.MOD_NONE)
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // Quick utility keys row 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SheetKeycap(
                    label = "Space",
                    icon = Icons.Rounded.SpaceBar,
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_SPACE, HidConstants.MOD_NONE)
                    },
                    modifier = Modifier.weight(1.3f),
                )
                SheetKeycap(
                    label = "Back",
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_BACKSPACE, HidConstants.MOD_NONE)
                    },
                    modifier = Modifier.weight(1f),
                )
                SheetKeycap(
                    label = "Enter",
                    icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                    emphasized = true,
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_ENTER, HidConstants.MOD_NONE)
                    },
                    modifier = Modifier.weight(1.1f),
                )
            }

            // Search & clipboard shortcuts row 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SheetKeycap(
                    label = "Search",
                    icon = Icons.Rounded.Search,
                    onClick = {
                        triggerHaptic()
                        onTapRemoteAction(RemoteAction.SEARCH)
                    },
                    modifier = Modifier.weight(1.2f),
                )
                SheetKeycap(
                    label = "All",
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_A, HidConstants.MOD_LEFT_CTRL)
                    },
                    modifier = Modifier.weight(0.9f),
                )
                SheetKeycap(
                    label = "Copy",
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_A + ('c' - 'a'), HidConstants.MOD_LEFT_CTRL)
                    },
                    modifier = Modifier.weight(0.95f),
                )
                SheetKeycap(
                    label = "Paste",
                    onClick = {
                        triggerHaptic()
                        onTapKey(HidConstants.KEY_A + ('v' - 'a'), HidConstants.MOD_LEFT_CTRL)
                    },
                    modifier = Modifier.weight(0.95f),
                )
            }

            // Customizable quick PC & media shortcuts row 4
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val activeShortcuts = if (quickShortcuts.size >= QuickShortcut.SLOT_COUNT) {
                    quickShortcuts.take(QuickShortcut.SLOT_COUNT)
                } else {
                    QuickShortcut.DEFAULT_SLOTS
                }
                activeShortcuts.forEach { shortcut ->
                    SheetKeycap(
                        label = shortcut.label,
                        onClick = {
                            triggerHaptic()
                            onTapKey(shortcut.keyCode, shortcut.modifiers)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun NumpadGrid(
    lastSentPreview: String,
    onDigitClick: (Int) -> Unit,
    onBackspaceClick: () -> Unit,
    onEnterClick: () -> Unit,
) {
    val digitRows = remember {
        listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6),
            listOf(7, 8, 9),
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = if (lastSentPreview.isNotEmpty()) {
                "Channels, PINs, or numeric codes · Last: $lastSentPreview"
            } else {
                "Large digits for TV channels, PINs, and numeric passwords"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        digitRows.forEach { rowDigits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowDigits.forEach { digit ->
                    NumpadKey(
                        label = digit.toString(),
                        subLabel = NUMPAD_SUBLABELS[digit],
                        onClick = { onDigitClick(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NumpadKey(
                label = "Back",
                icon = Icons.AutoMirrored.Rounded.Backspace,
                onClick = onBackspaceClick,
                modifier = Modifier.weight(1f),
            )
            NumpadKey(
                label = "0",
                onClick = { onDigitClick(0) },
                modifier = Modifier.weight(1f),
            )
            NumpadKey(
                label = "Enter",
                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                emphasized = true,
                onClick = onEnterClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NumpadKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    icon: ImageVector? = null,
    emphasized: Boolean = false,
) {
    val hw = TuTouchTokens.colors
    SkeuoActionButton(
        contentDescriptionText = label,
        shape = RoundedCornerShape(14.dp),
        topColor = if (emphasized) hw.vermilionTop else hw.keycapTop,
        bottomColor = if (emphasized) hw.vermilionBottom else hw.keycapBottom,
        rimColor = if (emphasized) hw.vermilionRim else hw.keycapRimLight,
        borderBottomColor = if (emphasized) hw.vermilionBottom else MaterialTheme.colorScheme.outlineVariant,
        shadowElevation = if (emphasized) 6.dp else 4.dp,
        onClick = onClick,
        modifier = modifier.height(60.dp),
    ) {
        if (icon != null) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (emphasized) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
                    color = if (emphasized) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (!subLabel.isNullOrEmpty()) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            letterSpacing = 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetKeycap(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    emphasized: Boolean = false,
) {
    val hw = TuTouchTokens.colors
    SkeuoActionButton(
        contentDescriptionText = label,
        shape = RoundedCornerShape(12.dp),
        topColor = if (emphasized) hw.vermilionTop else hw.keycapTop,
        bottomColor = if (emphasized) hw.vermilionBottom else hw.keycapBottom,
        rimColor = if (emphasized) hw.vermilionRim else hw.keycapRimLight,
        borderBottomColor = if (emphasized) hw.vermilionBottom else MaterialTheme.colorScheme.outlineVariant,
        shadowElevation = if (emphasized) 5.dp else 3.dp,
        onClick = onClick,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = if (emphasized) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
                color = if (emphasized) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val NUMPAD_SUBLABELS = mapOf(
    2 to "ABC",
    3 to "DEF",
    4 to "GHI",
    5 to "JKL",
    6 to "MNO",
    7 to "PQRS",
    8 to "TUV",
    9 to "WXYZ",
)

private const val LIVE_ANCHOR = "\u200B"
private const val MAX_CLIPBOARD_PASTE_CHARS = 500
