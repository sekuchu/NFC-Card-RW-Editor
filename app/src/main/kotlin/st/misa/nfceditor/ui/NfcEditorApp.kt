package st.misa.nfceditor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import st.misa.nfceditor.desfire.CardVersion
import st.misa.nfceditor.desfire.KeyScheme
import st.misa.nfceditor.desfire.hex
import st.misa.nfceditor.ui.theme.Card
import st.misa.nfceditor.ui.theme.Earth
import st.misa.nfceditor.ui.theme.Hairline
import st.misa.nfceditor.ui.theme.Ink
import st.misa.nfceditor.ui.theme.Muted
import st.misa.nfceditor.ui.theme.NfcEditorTheme
import st.misa.nfceditor.ui.theme.Paper
import st.misa.nfceditor.ui.theme.Sand

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcEditorApp(viewModel: CardViewModel) {
    val state by viewModel.state.collectAsState()
    var showKeySheet by rememberSaveable { mutableStateOf(false) }

    NfcEditorTheme {
        Scaffold(
            containerColor = Paper,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = { BottomBar(state.tab, viewModel::selectTab) },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (state.tab) {
                    AppTab.Home -> HomeScreen(
                        state = state,
                        onOpenSettings = { showKeySheet = true },
                        onDismissNotice = viewModel::dismissNotice,
                        onCancelWrite = viewModel::cancelPending,
                        onRead = { viewModel.selectTab(AppTab.Read) },
                        onEdit = { viewModel.selectTab(AppTab.Write) },
                        onWrite = {
                            if (state.editor != null) {
                                viewModel.requestWrite()
                            } else {
                                viewModel.selectTab(AppTab.Write)
                            }
                        },
                    )

                    AppTab.Read -> ReadScreen(
                        state = state,
                        onFileSelected = viewModel::selectFile,
                        onOpenSettings = { showKeySheet = true },
                        onDismissNotice = viewModel::dismissNotice,
                        onCancelWrite = viewModel::cancelPending,
                    )

                    AppTab.Write -> WriteScreen(
                        state = state,
                        onOffsetChange = viewModel::updateOffset,
                        onHexChange = viewModel::updateHex,
                        onUseWholeFile = viewModel::useWholeFile,
                        onRequestWrite = viewModel::requestWrite,
                        onOpenRead = { viewModel.selectTab(AppTab.Read) },
                        onOpenSettings = { showKeySheet = true },
                        onDismissNotice = viewModel::dismissNotice,
                        onCancelWrite = viewModel::cancelPending,
                    )

                    AppTab.About -> AboutScreen(onOpenSettings = { showKeySheet = true })
                }
            }
        }

        if (state.showConfirm) {
            WriteConfirmDialog(
                editor = state.editor,
                onConfirm = viewModel::confirmWrite,
                onDismiss = viewModel::dismissConfirm,
            )
        }

        if (showKeySheet) {
            KeySheet(
                key = state.key,
                version = state.dump?.version,
                onHexChange = viewModel::updateKeyHex,
                onSchemeChange = viewModel::updateKeyScheme,
                onKeyNumberChange = viewModel::updateKeyNumber,
                onDefaultKey = viewModel::useDefaultKey,
                onDismiss = { showKeySheet = false },
            )
        }
    }
}

@Composable
private fun BottomBar(selected: AppTab, onSelect: (AppTab) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(Card)) {
        HorizontalDivider(color = Hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
        ) {
            BottomItem(
                label = "Home",
                icon = Icons.Rounded.Nfc,
                selected = selected == AppTab.Home,
                onClick = { onSelect(AppTab.Home) },
                modifier = Modifier.weight(1f),
            )
            BottomItem(
                label = "Read",
                icon = Icons.Outlined.MenuBook,
                selected = selected == AppTab.Read,
                onClick = { onSelect(AppTab.Read) },
                modifier = Modifier.weight(1f),
            )
            BottomItem(
                label = "Write",
                icon = Icons.Outlined.Edit,
                selected = selected == AppTab.Write,
                onClick = { onSelect(AppTab.Write) },
                modifier = Modifier.weight(1f),
            )
            BottomItem(
                label = "About",
                icon = Icons.Outlined.Info,
                selected = selected == AppTab.About,
                onClick = { onSelect(AppTab.About) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (selected) Ink else Muted
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (selected) Ink else Color.Transparent),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KeySheet(
    key: KeyState,
    version: CardVersion?,
    onHexChange: (String) -> Unit,
    onSchemeChange: (KeyScheme) -> Unit,
    onKeyNumberChange: (String) -> Unit,
    onDefaultKey: () -> Unit,
    onDismiss: () -> Unit,
) {
    val plan = key.plan()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Card,
        scrimColor = Color.Black.copy(alpha = 0.22f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Hairline),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
        ) {
            Text("Card key", style = MaterialTheme.typography.headlineSmall, color = Ink)
            Spacer(Modifier.height(4.dp))
            Text(
                "Authenticates in each application before a file is read or written. " +
                    "The factory default is all zeros.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
            Spacer(Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeyScheme.entries.forEach { scheme ->
                    SchemeChip(
                        label = scheme.shortLabel,
                        selected = key.scheme == scheme,
                        onClick = { onSchemeChange(scheme) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = key.hex,
                onValueChange = onHexChange,
                label = { Text("Key bytes (hex)") },
                placeholder = { Text("00 00 00 00 00 00 00 00") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                isError = plan.isFailure,
                supportingText = {
                    Text("AES keys are 16 bytes; 3DES keys 8, 16 or 24.")
                },
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            plan.exceptionOrNull()?.message?.let { problem ->
                Spacer(Modifier.height(4.dp))
                Text(
                    problem,
                    style = MaterialTheme.typography.bodySmall,
                    color = Earth,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = key.keyNo,
                    onValueChange = onKeyNumberChange,
                    label = { Text("Key no.") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors(),
                    modifier = Modifier.width(120.dp),
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDefaultKey) {
                    Text("Default key", style = MaterialTheme.typography.labelLarge, color = Ink)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                (version?.let { "${it.label}. " } ?: "") +
                    "A wrong key counts as a failed attempt on the card, so check the cipher and " +
                    "the key number before tapping a tag.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
    }
}

@Composable
private fun SchemeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) Ink else Sand)
            .border(
                BorderStroke(1.dp, if (selected) Color.Transparent else Hairline),
                RoundedCornerShape(11.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Card else Muted,
        )
    }
}

@Composable
private fun WriteConfirmDialog(
    editor: EditorState?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (editor == null) return
    val plan = editor.planWrite().getOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = Card,
        icon = {
            Icon(
                Icons.Outlined.Warning,
                contentDescription = null,
                tint = Ink,
                modifier = Modifier.size(22.dp),
            )
        },
        title = {
            Text(
                "Write to tag?",
                style = MaterialTheme.typography.headlineSmall,
                color = Ink,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Application ${editor.key.aid} · file 0x${editor.key.fileId.hex(2)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
                plan?.let {
                    Text(
                        "${it.bytes.size} bytes at offset 0x${it.offset.toString(16).uppercase()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                    )
                }
                Text(
                    "This changes the tag directly and cannot be undone from the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Write", style = MaterialTheme.typography.labelLarge, color = Ink)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge, color = Muted)
            }
        },
    )
}
