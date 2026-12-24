package com.panoplia.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.app.navigation.PanopliaApp
import com.panoplia.core.ui.theme.PanopliaTheme
import com.panoplia.platform.blocker.BlockedApp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    /** App que el Modo Monje acaba de bloquear, hasta que se muestra su pantalla. */
    private val blockedApp = MutableStateFlow<BlockedApp?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // El sistema de diseño es siempre oscuro: íconos claros en las barras del sistema.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        if (savedInstanceState == null) blockedApp.value = BlockedApp.from(intent)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val locked by viewModel.locked.collectAsStateWithLifecycle()
            val blocked by blockedApp.collectAsStateWithLifecycle()
            PanopliaTheme {
                when (val current = state) {
                    MainUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    is MainUiState.Ready -> PanopliaApp(
                        showOnboarding = current.showOnboarding,
                        locked = locked,
                        blockedApp = blocked,
                        onBlockedAppShown = { blockedApp.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        BlockedApp.from(intent)?.let { blockedApp.value = it }
    }
}
