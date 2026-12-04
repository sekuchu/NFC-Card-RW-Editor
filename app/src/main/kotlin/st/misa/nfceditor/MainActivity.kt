package st.misa.nfceditor

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import st.misa.nfceditor.ui.CardViewModel
import st.misa.nfceditor.ui.NfcEditorApp

class MainActivity : ComponentActivity() {

    private val viewModel: CardViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as NfcEditorApplication
                CardViewModel(app.nfcReader, app.keyStore)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Paper-light interface: dark status and navigation icons everywhere.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            NfcEditorApp(viewModel)
        }
    }

    // Reader mode only works while this activity is in the foreground.
    override fun onResume() {
        super.onResume()
        (application as NfcEditorApplication).nfcReader.enable(this)
    }

    override fun onPause() {
        (application as NfcEditorApplication).nfcReader.disable(this)
        super.onPause()
    }
}
