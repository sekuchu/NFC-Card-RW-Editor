package st.misa.nfceditor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import st.misa.nfceditor.desfire.hex
import st.misa.nfceditor.ui.theme.Card
import st.misa.nfceditor.ui.theme.Earth
import st.misa.nfceditor.ui.theme.Hairline
import st.misa.nfceditor.ui.theme.Ink
import st.misa.nfceditor.ui.theme.Muted
import st.misa.nfceditor.ui.theme.Sand

@Composable
fun WriteScreen(
    state: CardUiState,
    onOffsetChange: (String) -> Unit,
    onHexChange: (String) -> Unit,
    onUseWholeFile: () -> Unit,
    onRequestWrite: () -> Unit,
    onOpenRead: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissNotice: () -> Unit,
    onCancelWrite: () -> Unit,
) {
    val editor = state.editor

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Edit",
            subtitle = editor?.let { "File 0x${it.key.fileId.hex(2)} · ${it.size} bytes" }
                ?: "No file selected",
            onOpenSettings = onOpenSettings,
        )

        if (editor == null) {
            EmptyEditor(onOpenRead)
            return@Column
        }

        val plan = editor.planWrite()
        var showText by rememberSaveable { mutableStateOf(false) }
        var textInput by rememberSaveable(editor.key.aid.value, editor.key.fileId) {
            mutableStateOf(false)
        }
        var typedText by rememberSaveable(editor.key.aid.value, editor.key.fileId) {
            mutableStateOf("")
        }
        val originalBytes = remember(editor.originalHex) {
            parseHexBytes(editor.originalHex) ?: ByteArray(0)
        }
        val typedHex = typedText.encodeTextToHex()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                StatusSection(
                    state = state,
                    onDismissNotice = onDismissNotice,
                    onCancelWrite = onCancelWrite,
                )
            }

            item { FilePlane(editor) }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("On the tag")
                    Spacer(Modifier.weight(1f))
                    ModeSwitch(
                        options = listOf("Hex", "Text"),
                        selected = if (showText) 1 else 0,
                        onSelect = { showText = it == 1 },
                    )
                }
                Spacer(Modifier.height(8.dp))
                CardBytes(bytes = originalBytes, showText = showText)
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Change")
                    Spacer(Modifier.weight(1f))
                    ModeSwitch(
                        options = listOf("Hex", "Text"),
                        selected = if (textInput) 1 else 0,
                        onSelect = { index ->
                            textInput = index == 1
                            if (textInput) {
                                typedText = originalBytes
                                    .takeIf { it.looksLikeText() }
                                    ?.decodeText()
                                    .orEmpty()
                                if (typedText.isNotEmpty()) onHexChange(typedText.encodeTextToHex())
                            } else if (typedText.isNotEmpty()) {
                                onHexChange(typedText.encodeTextToHex())
                            }
                        },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editor.offset,
                        onValueChange = onOffsetChange,
                        label = { Text("Offset") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        supportingText = { Text("Decimal, or hex with a 0x prefix.") },
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (textInput) {
                        OutlinedTextField(
                            value = typedText,
                            onValueChange = { value ->
                                typedText = value
                                onHexChange(value.encodeTextToHex())
                            },
                            label = { Text("Text") },
                            placeholder = { Text("Type the text to write") },
                            minLines = 4,
                            maxLines = 10,
                            shape = RoundedCornerShape(16.dp),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            supportingText = {
                                Text(
                                    if (typedText.isEmpty()) {
                                        "Written as UTF-8 bytes at the offset above."
                                    } else {
                                        "${byteCount(typedText)} bytes as hex · ${typedHex.take(40)}"
                                    },
                                )
                            },
                            colors = fieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!originalBytes.looksLikeText()) {
                            Text(
                                "The bytes on the tag are not plain text, so this replaces them " +
                                    "with whatever you type.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = editor.hex,
                            onValueChange = onHexChange,
                            label = { Text("Bytes (hex)") },
                            placeholder = { Text("E.g. 05 4D 49 or 054D49") },
                            minLines = 5,
                            maxLines = 10,
                            shape = RoundedCornerShape(16.dp),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                            supportingText = {
                                val decoded = parseHexBytes(editor.hex)
                                    ?.takeIf { it.looksLikeText() }
                                    ?.textPreview(64)
                                Text(
                                    decoded?.let { "Reads as: $it" }
                                        ?: "Hex bytes, as they sit on the tag.",
                                )
                            },
                            colors = fieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                val summary = plan.fold(
                    onSuccess = { "${it.bytes.size} bytes at offset 0x${it.offset.toString(16).uppercase()}" },
                    onFailure = { it.message ?: "Check the offset and bytes." },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (plan.isSuccess) Ink else Earth),
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (plan.isSuccess) Muted else Earth,
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onUseWholeFile,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Hairline),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Whole file", color = Ink)
                    }
                    Button(
                        onClick = onRequestWrite,
                        enabled = editor.writable && plan.isSuccess,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Ink,
                            contentColor = Card,
                            disabledContainerColor = Sand,
                            disabledContentColor = Muted,
                        ),
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier.weight(1.25f),
                    ) {
                        Icon(Icons.Rounded.Nfc, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Write to tag")
                    }
                }
            }

            if (!editor.writable) {
                item {
                    Plane(verticalPadding = 14) {
                        Text(
                            "${editor.fileType?.label ?: "This file type"} files are read-only here. " +
                                "Pick a standard or backup data file to write raw bytes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Earth,
                        )
                    }
                }
            }

            item {
                Text(
                    "Writing is permanent. After you confirm, hold the tag on the phone: the bytes " +
                        "are written, read back and checked. The card key is used to authenticate " +
                        "first, so a file with a different write key answers \"permission denied\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun FilePlane(editor: EditorState) {
    Plane(horizontalPadding = 16, verticalPadding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Sand),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    editor.key.fileId.hex(2),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = FontFamily.Monospace,
                    color = Ink,
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Application ${editor.key.aid}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                )
                Text(
                    "File 0x${editor.key.fileId.hex(2)} · ${editor.fileType?.label ?: "Unknown type"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
            Text(
                if (editor.writable) "editable" else "read-only",
                style = MaterialTheme.typography.labelMedium,
                color = if (editor.writable) Ink else Muted,
            )
        }
    }
}

@Composable
private fun EmptyEditor(onOpenRead: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Card),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Edit,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "Nothing selected",
            style = MaterialTheme.typography.headlineSmall,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Choose a file in Read, then change the exact bytes you want to write.",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        OutlinedButton(
            onClick = onOpenRead,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Hairline),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Text("Open Read", color = Ink)
        }
    }
}

@Composable
private fun CardBytes(bytes: ByteArray, showText: Boolean) {
    Surface(
        color = Card,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .heightIn(max = 190.dp)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
        ) {
            Text(
                if (showText) bytes.decodeText().ifEmpty { "(empty)" } else formatHexDump(bytes),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = Muted,
                softWrap = showText,
                modifier = if (showText) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier.horizontalScroll(rememberScrollState())
                },
            )
        }
    }
}

private fun byteCount(text: String): Int = text.encodeTextToHex().let { hex ->
    if (hex.isBlank()) 0 else hex.count { it == ' ' } + 1
}
