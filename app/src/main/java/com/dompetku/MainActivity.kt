package com.dompetku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dompetku.navigation.DompetKuAppShell
import com.dompetku.ui.MainViewModel
import com.dompetku.ui.components.PinLockScreen
import com.dompetku.ui.theme.DompetKuTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as DompetKuApp
        MainViewModel.Factory(app.repository, app.userPreferences)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()

            DompetKuTheme(darkTheme = state.settings.isDarkMode) {
                if (state.settings.isPinEnabled && !isUnlocked) {
                    PinLockScreen(onVerifyPin = viewModel::unlockWithPin)
                } else {
                    DompetKuAppShell(viewModel = viewModel, state = state)
                }
            }
        }
    }
}
