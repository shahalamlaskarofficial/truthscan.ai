package com.truthscan.ai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.truthscan.ai.ui.navigation.TruthScanRoot
import com.truthscan.ai.ui.theme.TruthScanTheme
import com.truthscan.ai.ui.viewmodel.TruthScanViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TruthScanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShare(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            TruthScanTheme(darkTheme = uiState.isDarkMode) {
                TruthScanRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShare(intent)
    }

    private fun handleIncomingShare(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            if (shared.isNotBlank()) {
                viewModel.setSharedIncomingText(shared)
            }
        }
    }
}
