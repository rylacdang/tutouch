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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.KeyCodeMapper
import com.tutouch.app.hid.QuickShortcut
import com.tutouch.app.hid.RemoteAction
import com.tutouch.app.ui.theme.TuTouchTokens
import kotlinx.coroutines.flow.first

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
    var sheetOpenedOnce by remember { mutableStateOf(false) }

    val triggerHaptic = remember(haptics, hapticsEnabled) {
        {
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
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

    val startVoiceDictation = remember<() -> Unit>(context, speechLauncher, triggerHaptic) {
        {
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
            } else {
                runCatching {
                    speechLauncher.launch(intent)
                }.onFailure {
                    inputFeedback = InputFeedback(
                        message = "Could not launch voice typing on this device.",
                        isError = true,
                    )
                }
            }
            Unit
        }
    }

    val pastePhoneClipboard = remember<() -> Unit>(context, triggerHaptic, onSendTextBatch) {
        {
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
            } else {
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
                } else {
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
            }
        }
    }

    // Wait for the initial bottom-sheet reveal to settle before focusing the IME (avoids mid-slide jank);
    // subsequent Live <-> Batch switches focus immediately with zero artificial delay.
    LaunchedEffect(mode) {
        if (mode == KeyboardEntryMode.NUMPAD) {
            keyboardController?.hide()
            sheetOpenedOnce = true
        } else {
            if (!sheetOpenedOnce) {
                snapshotFlow { sheetState.currentValue == SheetValue.Expanded }.first { it }
                sheetOpenedOnce = true
            }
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

            // Sculpted recessed Live / Batch / Numpad mode switch (zero shadow layers for smooth transitions)
            KeyboardModeSwitch(
                mode = mode,
                onSelectMode = { next ->
                    if (mode != next) {
                        triggerHaptic()
                        mode = next
                    }
                },
            )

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
                    val batchInteractionSource = remember { MutableInteractionSource() }
                    val batchFieldColors = OutlinedTextFieldDefaults.colors()
                    val batchTextStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    BasicTextField(
                        value = batchText,
                        onValueChange = { batchText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .defaultMinSize(
                                minWidth = OutlinedTextFieldDefaults.MinWidth,
                                minHeight = OutlinedTextFieldDefaults.MinHeight,
                            )
                            .focusRequester(focusRequester),
                        textStyle = batchTextStyle,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        interactionSource = batchInteractionSource,
                        minLines = 1,
                        maxLines = 3,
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
                        decorationBox = { innerTextField ->
                            OutlinedTextFieldDefaults.DecorationBox(
                                // Pass non-empty sentinel so the outline label stays pinned at the top like Live
                                value = batchText.ifEmpty { " " },
                                visualTransformation = VisualTransformation.None,
                                innerTextField = innerTextField,
                                label = { Text(text = "Compose text, search query, or URL") },
                                singleLine = false,
                                enabled = true,
                                isError = false,
                                interactionSource = batchInteractionSource,
                                colors = batchFieldColors,
                                container = {
                                    OutlinedTextFieldDefaults.Container(
                                        enabled = true,
                                        isError = false,
                                        interactionSource = batchInteractionSource,
                                        colors = batchFieldColors,
                                        shape = MaterialTheme.shapes.medium,
                                    )
                                },
                            )
                        },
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
                            IconLabelContent(
                                label = "Send & Enter",
                                icon = Icons.AutoMirrored.Rounded.Send,
                                iconSize = 16.dp,
                                iconTint = MaterialTheme.colorScheme.onPrimary,
                                textColor = MaterialTheme.colorScheme.onPrimary,
                                textStyle = MaterialTheme.typography.labelLarge,
                                iconOpticalOffsetY = 0.5.dp,
                            )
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

    val handleTapKey = remember(triggerHaptic, onTapKey) {
        { keyCode: Int, mods: Int ->
            triggerHaptic()
            onTapKey(keyCode, mods)
        }
    }

    val handleTapRemoteAction = remember(triggerHaptic, onTapRemoteAction) {
        { action: RemoteAction ->
            triggerHaptic()
            onTapRemoteAction(action)
        }
    }

    if (mode != KeyboardEntryMode.NUMPAD) {
                KeyboardQuickKeysDeck(
                    quickShortcuts = quickShortcuts,
                    inputFeedback = inputFeedback,
                    onStartVoiceDictation = startVoiceDictation,
                    onPastePhoneClipboard = pastePhoneClipboard,
                    onTapKey = handleTapKey,
                    onTapRemoteAction = handleTapRemoteAction,
                )
            }
        }
    }
}

@Composable
private fun KeyboardModeSwitch(
    mode: KeyboardEntryMode,
    onSelectMode: (KeyboardEntryMode) -> Unit,
) {
    val hw = TuTouchTokens.colors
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
            KeyboardEntryMode.entries.forEach { option ->
                val isSelected = mode == option
                val pillShape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .then(
                            if (isSelected) {
                                Modifier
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
                                Modifier
                            },
                        )
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = "${option.label} keyboard mode"
                        }
                        .clickable { onSelectMode(option) },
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
}

/**
 * Isolated composable scope for quick keys so typing in Live/Batch never recomposes the 17 keycaps below.
 * Uses shadowElevation = 0.dp (bevel gradient + specular rim only) for 60/120fps sheet & IME motion.
 */
@Composable
private fun KeyboardQuickKeysDeck(
    quickShortcuts: List<QuickShortcut>,
    inputFeedback: InputFeedback?,
    onStartVoiceDictation: () -> Unit,
    onPastePhoneClipboard: () -> Unit,
    onTapKey: (keyCode: Int, modifiers: Int) -> Unit,
    onTapRemoteAction: (RemoteAction) -> Unit,
) {
    val hw = TuTouchTokens.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Quick phone-assist row: Voice Dictation + Paste Phone Clipboard
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeuoActionButton(
                    contentDescriptionText = "Voice dictation",
                    shape = RoundedCornerShape(999.dp),
                    topColor = if (hw.isLight) hw.keycapTop else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    bottomColor = if (hw.isLight) hw.keycapBottom else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    rimColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    borderBottomColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    shadowElevation = 0.dp,
                    onClick = onStartVoiceDictation,
                    modifier = Modifier
                        .weight(0.88f)
                        .height(48.dp),
                ) {
                    IconLabelContent(
                        label = "Dictate",
                        icon = Icons.Rounded.Mic,
                        iconSize = 18.dp,
                        iconTint = MaterialTheme.colorScheme.primary,
                        textColor = if (hw.isLight) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        textStyle = MaterialTheme.typography.titleSmall,
                        spacing = 6.dp,
                        iconOpticalOffsetY = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }

                SkeuoActionButton(
                    contentDescriptionText = "Paste phone clipboard",
                    shape = RoundedCornerShape(999.dp),
                    topColor = if (hw.isLight) hw.keycapTop else MaterialTheme.colorScheme.secondaryContainer,
                    bottomColor = hw.keycapBottom,
                    rimColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
                    borderBottomColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                    shadowElevation = 0.dp,
                    onClick = onPastePhoneClipboard,
                    modifier = Modifier
                        .weight(1.12f)
                        .height(48.dp),
                ) {
                    IconLabelContent(
                        label = "Paste Clipboard",
                        icon = Icons.Rounded.ContentPaste,
                        iconSize = 17.dp,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        textColor = if (hw.isLight) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        textStyle = MaterialTheme.typography.titleSmall,
                        spacing = 6.dp,
                        iconOpticalOffsetY = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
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
                onClick = { onTapKey(HidConstants.KEY_ESCAPE, HidConstants.MOD_NONE) },
                modifier = Modifier.weight(1f),
            )
            SheetKeycap(
                label = "Tab",
                onClick = { onTapKey(HidConstants.KEY_TAB, HidConstants.MOD_NONE) },
                modifier = Modifier.weight(1f),
            )
            SheetKeycap(
                label = "Super",
                onClick = { onTapKey(HidConstants.KEY_NONE, HidConstants.MOD_LEFT_GUI) },
                modifier = Modifier.weight(1f),
            )
            SheetKeycap(
                label = "Del",
                onClick = { onTapKey(HidConstants.KEY_DELETE, HidConstants.MOD_NONE) },
                modifier = Modifier.weight(1f),
            )
        }

        // Quick utility keys row 2 (custom per-glyph optical offsets keep Space, Back, Enter dead-level)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SheetKeycap(
                label = "Space",
                icon = Icons.Rounded.SpaceBar,
                iconOpticalOffsetY = 1.5.dp,
                onClick = { onTapKey(HidConstants.KEY_SPACE, HidConstants.MOD_NONE) },
                modifier = Modifier.weight(1.3f),
            )
            SheetKeycap(
                label = "Back",
                icon = Icons.AutoMirrored.Rounded.Backspace,
                iconOpticalOffsetY = 1.dp,
                onClick = { onTapKey(HidConstants.KEY_BACKSPACE, HidConstants.MOD_NONE) },
                modifier = Modifier.weight(1f),
            )
            SheetKeycap(
                label = "Enter",
                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                iconOpticalOffsetY = 1.dp,
                emphasized = true,
                onClick = { onTapKey(HidConstants.KEY_ENTER, HidConstants.MOD_NONE) },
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
                iconOpticalOffsetY = 1.dp,
                onClick = { onTapRemoteAction(RemoteAction.SEARCH) },
                modifier = Modifier.weight(1.2f),
            )
            SheetKeycap(
                label = "All",
                onClick = { onTapKey(HidConstants.KEY_A, HidConstants.MOD_LEFT_CTRL) },
                modifier = Modifier.weight(0.9f),
            )
            SheetKeycap(
                label = "Copy",
                onClick = { onTapKey(HidConstants.KEY_A + ('c' - 'a'), HidConstants.MOD_LEFT_CTRL) },
                modifier = Modifier.weight(0.95f),
            )
            SheetKeycap(
                label = "Paste",
                onClick = { onTapKey(HidConstants.KEY_A + ('v' - 'a'), HidConstants.MOD_LEFT_CTRL) },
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
                    onClick = { onTapKey(shortcut.keyCode, shortcut.modifiers) },
                    modifier = Modifier.weight(1f),
                )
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
                iconOpticalOffsetY = 1.dp,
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
                iconOpticalOffsetY = 1.dp,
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
    iconOpticalOffsetY: Dp = 0.dp,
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
        shadowElevation = 0.dp,
        onClick = onClick,
        modifier = modifier.height(60.dp),
    ) {
        if (icon != null) {
            IconLabelContent(
                label = label,
                icon = icon,
                iconSize = 19.dp,
                iconTint = if (emphasized) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textColor = if (emphasized) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textStyle = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
                ),
                spacing = 6.dp,
                iconOpticalOffsetY = iconOpticalOffsetY,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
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
    iconOpticalOffsetY: Dp = 0.dp,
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
        shadowElevation = 0.dp,
        onClick = onClick,
        modifier = modifier.height(48.dp),
    ) {
        if (icon != null) {
            IconLabelContent(
                label = label,
                icon = icon,
                iconSize = 17.dp,
                iconTint = if (emphasized) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textColor = if (emphasized) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textStyle = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
                ),
                spacing = 5.dp,
                iconOpticalOffsetY = iconOpticalOffsetY,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        } else {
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
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

/**
 * Horizontally and optically centers an icon alongside Plus Jakarta Sans text,
 * compensating for glyph-specific viewBox weight (e.g. SpaceBar vs Backspace/Return).
 */
@Composable
private fun IconLabelContent(
    label: String,
    icon: ImageVector,
    iconSize: Dp,
    iconTint: Color,
    textColor: Color,
    textStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
    spacing: Dp = 6.dp,
    iconOpticalOffsetY: Dp = 0.dp,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .size(iconSize)
                .offset(y = iconOpticalOffsetY),
            tint = iconTint,
        )
        Spacer(modifier = Modifier.width(spacing))
        Text(
            text = label,
            style = textStyle.copy(lineHeight = textStyle.fontSize),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
