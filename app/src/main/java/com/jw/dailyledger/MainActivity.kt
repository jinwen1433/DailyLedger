package com.jw.dailyledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jw.dailyledger.ui.DailyLedgerApp
import com.jw.dailyledger.ui.LedgerViewModel
import com.jw.dailyledger.ui.theme.DailyLedgerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DailyLedgerTheme {
                val application = application as DailyLedgerApplication
                val ledgerViewModel: LedgerViewModel = viewModel(
                    factory = LedgerViewModel.Factory(application.container),
                )
                DailyLedgerApp(ledgerViewModel)
            }
        }
    }
}
