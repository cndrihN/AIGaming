package com.cndrih.aigaming

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cndrih.aigaming.ui.redesign.MaterialAIGamingApp

/**
 * The redesigned Material 3 experience is the only application UI.
 * Legacy four-tab screens have been removed; prediction engines and data
 * repositories remain in their dedicated domain and data packages.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialAIGamingApp()
        }
    }
}
