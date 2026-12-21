package com.panoplia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.panoplia.app.navigation.PanopliaNavHost
import com.panoplia.core.ui.theme.PanopliaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PanopliaTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    PanopliaNavHost(modifier = Modifier.padding(padding))
                }
            }
        }
    }
}
