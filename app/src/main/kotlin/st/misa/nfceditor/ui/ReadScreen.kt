package st.misa.nfceditor.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import st.misa.nfceditor.desfire.AppDump
import st.misa.nfceditor.desfire.RawFile
import st.misa.nfceditor.desfire.hex
import st.misa.nfceditor.ui.theme.Card
import st.misa.nfceditor.ui.theme.Earth
import st.misa.nfceditor.ui.theme.Hairline
import st.misa.nfceditor.ui.theme.Ink
import st.misa.nfceditor.ui.theme.Muted
import st.misa.nfceditor.ui.theme.Sand

@Composable
fun ReadScreen(
    state: CardUiState,
    onFileSelected: (AppDump, RawFile) -> Unit,
    onOpenSettings: () -> Unit,
    onDismissNotice: () -> Unit,
    onCancelWrite: () -> Unit,
) {
    var showText by rememberSaveable { mutableStateOf(false) }
    val dump = state.dump

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Read",
            subtitle = dump?.let { "UID ${it.uid}" } ?: "No tag read yet",
            onOpenSettings = onOpenSettings,
        )

        if (dump == null) {
            EmptyRead()
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                StatusSection(
                    state = state,
                    onDismissNotice = onDismissNotice,
                    onCancelWrite = onCancelWrite,
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("File preview")
                    Spacer(Modifier.weight(1f))
                    ModeSwitch(
                        options = listOf("Hex", "Text"),
                        selected = if (showText) 1 else 0,
                        onSelect = { showText = it == 1 },
                    )
                }
            }
            if (dump.apps.isEmpty()) {
                item {
                    Plane {
                        Text(
                            "No readable applications on this tag.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                }
            }
            items(dump.apps, key = { it.aid.value }) { app ->
                AppPlane(app = app, showText = showText, onFileSelected = onFileSelected)
            }
        }
    }
}

@Composable
private fun EmptyRead() {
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
                Icons.Rounded.Nfc,
                contentDescription = null,
                tint = Muted,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "Nothing read yet",
            style = MaterialTheme.typography.headlineSmall,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Hold a tag against the phone. Every readable application and file appears here.",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AppPlane(
    app: AppDump,
    showText: Boolean,
    onFileSelected: (AppDump, RawFile) -> Unit,
) {
    Plane(horizontalPadding = 16, verticalPadding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Application ${app.aid}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                )
                Text(
                    "${app.files.size} ${if (app.files.size == 1) "file" else "files"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
            StatusTag(
                label = when {
                    app.authenticated == true -> "Key accepted"
                    app.authError != null -> "Key refused"
                    else -> "No key"
                },
                highlight = app.authenticated == true,
                error = app.authError != null,
            )
        }

        app.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = Earth)
        }
        app.authError?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = Earth)
        }

        if (app.files.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            app.files.forEachIndexed { index, file ->
                if (index > 0) {
                    HorizontalDivider(color = Hairline)
                }
                FileRow(file = file, showText = showText, onClick = { onFileSelected(app, file) })
            }
        } else if (app.error == null) {
            Spacer(Modifier.height(6.dp))
            Text("No files", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

@Composable
private fun StatusTag(label: String, highlight: Boolean, error: Boolean) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = when {
            error -> Earth
            highlight -> Ink
            else -> Muted
        },
    )
}

@Composable
private fun FileRow(file: RawFile, showText: Boolean, onClick: () -> Unit) {
    val data = file.data
    val preview = when {
        data == null -> file.error ?: "Unreadable"
        data.isEmpty() -> "(empty)"
        showText -> data.textPreview().ifBlank { "(no readable text)" }
        else -> previewHex(data)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = data != null, onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Sand),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                file.id.hex(2),
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                color = Ink,
            )
        }
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "File 0x${file.id.hex(2)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    file.type?.label ?: "Unknown type",
                    style = MaterialTheme.typography.labelMedium,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                preview,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (data == null) Earth else Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${file.size ?: data?.size ?: 0} B",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (file.type?.isWritableData == true) "editable" else "read-only",
                style = MaterialTheme.typography.labelMedium,
                color = if (file.type?.isWritableData == true) Ink else Muted,
            )
        }
    }
}

private fun previewHex(bytes: ByteArray): String {
    val shown = bytes.take(8).joinToString(" ") { (it.toInt() and 0xFF).hex(2) }
    return if (bytes.size > 8) "$shown …" else shown
}
