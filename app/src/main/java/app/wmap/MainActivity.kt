package app.wmap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wmap.ui.WMapApp
import app.wmap.ui.theme.ThemeViewModel
import app.wmap.ui.theme.WMapTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val themes: ThemeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val theme by themes.theme.collectAsStateWithLifecycle()
            theme?.let { WMapTheme(it) { WMapApp(it, themes::select) } }
        }
    }
}
