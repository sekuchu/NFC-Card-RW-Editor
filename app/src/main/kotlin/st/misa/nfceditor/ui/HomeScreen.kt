package st.misa.nfceditor.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import st.misa.nfceditor.R
import st.misa.nfceditor.desfire.CardDump
import st.misa.nfceditor.ui.theme.Card
import st.misa.nfceditor.ui.theme.Hairline
import st.misa.nfceditor.ui.theme.Ink
import st.misa.nfceditor.ui.theme.Muted
import st.misa.nfceditor.ui.theme.Sand

@Composable
fun HomeScreen(
    state: CardUiState,
    onOpenSettings: () -> Unit,
    onDismissNotice: () -> Unit,
    onCancelWrite: () -> Unit,
    onRead: () -> Unit,
    onEdit: () -> Unit,
    onWrite: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 6.dp),
    ) {
        item { HomeHeader(onOpenSettings) }
        item { Scanner(state) }
        item { TagPanel(state.dump) }
        item {
            StatusSection(
                state = state,
                onDismissNotice = onDismissNotice,
                onCancelWrite = onCancelWrite,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
        item { ActionsSection(onRead, onEdit, onWrite) }
        item { FooterMist() }
    }
}

@Composable
private fun HomeHeader(onOpenSettings: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
        Image(
            painter = painterResource(R.drawable.ink_landscape),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopEnd,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxWidth(0.94f)
                .height(222.dp)
                .offset(x = 38.dp, y = (-12).dp),
        )
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 18.dp)) {
            SettingsButton(onOpenSettings)
        }
        Column(
            modifier = Modifier.padding(start = 26.dp, top = 76.dp, end = 26.dp, bottom = 2.dp),
        ) {
            Text(
                "NFC",
                style = MaterialTheme.typography.displayLarge,
                color = Ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Reader & Editor",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    letterSpacing = 3.2.sp,
                ),
                color = Muted,
            )
        }
    }
}

@Composable
private fun Scanner(state: CardUiState) {
    val busy = state.busy
    val transition = rememberInfiniteTransition(label = "scanner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (busy != null) 1400 else 12000,
                easing = LinearEasing,
            ),
        ),
        label = "sweep",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(160.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .shadow(elevation = 16.dp, shape = CircleShape, clip = false)
                    .background(Card, CircleShape),
            )
            Canvas(modifier = Modifier.matchParentSize()) {
                val radius = size.minDimension / 2f
                drawCircle(
                    color = Hairline,
                    radius = radius - 1f,
                    style = Stroke(width = 1f),
                )
                rotate(angle) {
                    drawArc(
                        color = Ink.copy(alpha = if (busy != null) 0.32f else 0.55f),
                        startAngle = -90f,
                        sweepAngle = 88f,
                        useCenter = false,
                        topLeft = Offset(2f, 2f),
                        size = Size(radius * 2f - 4f, radius * 2f - 4f),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round),
                    )
                }
            }
            WaveGlyph(modifier = Modifier.size(74.dp), color = Ink)
        }

        Spacer(Modifier.height(22.dp))
        Text(
            text = busy ?: if (state.dump == null) "Tap an NFC tag" else "Tag in memory",
            style = MaterialTheme.typography.headlineSmall,
            color = Ink,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = when {
                busy != null -> "hold the tag still"
                state.dump == null -> "to start scanning"
                else -> "tap again to read another tag"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
    }
}

@Composable
internal fun WaveGlyph(modifier: Modifier = Modifier, color: Color = Ink) {
    Canvas(modifier = modifier) {
        val side = size.minDimension
        val strokeWidth = side * 0.085f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        val centerX = side * 0.2f
        val centerY = size.height / 2f
        for (index in 0..3) {
            val radius = side * 0.16f + side * 0.17f * index
            drawArc(
                color = color,
                startAngle = -44f,
                sweepAngle = 88f,
                useCenter = false,
                topLeft = Offset(centerX - radius, centerY - radius),
                size = Size(radius * 2f, radius * 2f),
                style = stroke,
            )
        }
    }
}

@Composable
private fun TagPanel(dump: CardDump?) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val apps = dump?.apps
    val files = apps?.sumOf { it.files.size }

    Plane(
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalPadding = 16,
        verticalPadding = 16,
    ) {
        Row {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF4A4A4A), Color(0xFF1C1C1C)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                WaveGlyph(modifier = Modifier.size(26.dp), color = Card)
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tag Information",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                    )
                    Spacer(Modifier.weight(1f))
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Hide details" else "Show details",
                        tint = Muted,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { expanded = !expanded },
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (expanded) {
                    DetailRow("Type", dump?.version?.let { "MIFARE DESFire ${it.generation}" } ?: "—")
                    DetailRow("UID", dump?.uid ?: "—", mono = true)
                    DetailRow(
                        "Applications",
                        apps?.size?.toString() ?: "—",
                    )
                    DetailRow(
                        "Files",
                        files?.toString() ?: "—",
                    )
                } else {
                    Text(
                        dump?.uid ?: "No tag read yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            modifier = Modifier.width(94.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = Ink,
            fontFamily = if (mono) FontFamily.Monospace else null,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ActionsSection(onRead: () -> Unit, onEdit: () -> Unit, onWrite: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Eyebrow("Actions", modifier = Modifier.padding(start = 4.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionCard(
                label = "Read",
                icon = Icons.Outlined.MenuBook,
                onClick = onRead,
                modifier = Modifier.weight(1f),
            )
            ActionCard(
                label = "Edit",
                icon = Icons.Outlined.Edit,
                onClick = onEdit,
                modifier = Modifier.weight(1f),
            )
            ActionCard(
                label = "Write",
                icon = Icons.Outlined.Upload,
                onClick = onWrite,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ActionCard(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Card,
        border = BorderStroke(1.dp, Hairline),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .height(76.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(21.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = Ink,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = Muted,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun FooterMist() {
    Image(
        painter = painterResource(R.drawable.ink_mist),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.BottomCenter,
        modifier = Modifier
            .padding(top = 22.dp)
            .fillMaxWidth()
            .height(92.dp),
    )
}
