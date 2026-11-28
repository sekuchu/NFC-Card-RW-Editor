package st.misa.nfceditor.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import st.misa.nfceditor.BuildConfig
import st.misa.nfceditor.R
import st.misa.nfceditor.ui.theme.Card
import st.misa.nfceditor.ui.theme.Ink
import st.misa.nfceditor.ui.theme.Muted
import st.misa.nfceditor.ui.theme.Sand

@Composable
fun AboutScreen(onOpenSettings: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "About",
            subtitle = "Reader & Editor",
            onOpenSettings = onOpenSettings,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Plane {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Sand),
                            contentAlignment = Alignment.Center,
                        ) {
                            WaveGlyph(modifier = Modifier.size(24.dp), color = Ink)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                "NFC Reader & Editor",
                                style = MaterialTheme.typography.titleLarge,
                                color = Ink,
                            )
                            Text(
                                "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "A quiet utility for looking inside a MIFARE DESFire tag and changing " +
                            "exact bytes on it. Nothing leaves the phone and nothing is stored.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }

            item {
                Plane {
                    Text("Reading", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Every application and file the tag allows is listed with its type, " +
                            "size and bytes. Panels can show those bytes as hex or as decoded text.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }

            item {
                Plane {
                    Text("Writing", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Standard and backup data files can be written at a chosen offset, as hex " +
                            "or as text. The bytes are read back and verified after each write, and " +
                            "a different tag cancels the pending write.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }

            item {
                Plane {
                    Text("Keys", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "The card key is set from the settings button and used to authenticate in " +
                            "each application. AES and 3DES keys are supported; the factory default " +
                            "is all zeros. A wrong key counts as a failed attempt on the tag.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                }
            }

            item {
                Image(
                    painter = painterResource(R.drawable.ink_mist),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .height(80.dp),
                )
            }
        }
    }
}
