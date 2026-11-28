package st.misa.nfceditor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import st.misa.nfceditor.ui.theme.Card
import st.misa.nfceditor.ui.theme.Earth
import st.misa.nfceditor.ui.theme.Hairline
import st.misa.nfceditor.ui.theme.Ink
import st.misa.nfceditor.ui.theme.Muted
import st.misa.nfceditor.ui.theme.Sand

/** One of the white, hairline-bordered planes the interface is built from. */
@Composable
internal fun Plane(
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 16,
    verticalPadding: Int = 16,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Card,
        border = BorderStroke(1.dp, Hairline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = horizontalPadding.dp, vertical = verticalPadding.dp),
            content = content,
        )
    }
}

@Composable
internal fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = Muted,
        modifier = modifier,
    )
}

@Composable
internal fun SettingsButton(onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Card.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Hairline),
        modifier = Modifier.size(44.dp),
    ) {
        IconButton(onClick = onClick) {
            Icon(
                Icons.Outlined.Settings,
                contentDescription = "Settings",
                tint = Ink,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun ScreenHeader(
    title: String,
    subtitle: String,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 26.dp, end = 18.dp, top = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, color = Ink)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Spacer(Modifier.width(12.dp))
        SettingsButton(onOpenSettings)
    }
}

/** Slim, quiet rows that carry the result of the last read or write. */
@Composable
internal fun StatusSection(
    state: CardUiState,
    onDismissNotice: () -> Unit,
    onCancelWrite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pending = state.pending
    val notice = state.notice
    if (pending == null && notice == null) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (pending != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Card,
                border = BorderStroke(1.dp, Hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Ink),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Write armed", style = MaterialTheme.typography.titleSmall, color = Ink)
                        Text(
                            "${pending.bytes.size} bytes at 0x${pending.offset.toString(16).uppercase()} " +
                                "· hold the tag",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                    TextButton(onClick = onCancelWrite) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge, color = Muted)
                    }
                }
            }
        }
        if (notice != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (notice.isError) Earth else Ink),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    notice.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (notice.isError) Earth else Muted,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismissNotice, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Dismiss",
                        tint = Muted,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

/** Ink filled / quiet hairline switch used to read a panel as bytes or as text. */
@Composable
internal fun ModeSwitch(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(Sand)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) Ink else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) Card else Muted,
                )
            }
        }
    }
}

@Composable
internal fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Ink,
    unfocusedBorderColor = Hairline,
    focusedLabelColor = Muted,
    unfocusedLabelColor = Muted,
    focusedContainerColor = Card,
    unfocusedContainerColor = Card,
    cursorColor = Ink,
    focusedTextColor = Ink,
    unfocusedTextColor = Ink,
    focusedSupportingTextColor = Muted,
    unfocusedSupportingTextColor = Muted,
)
