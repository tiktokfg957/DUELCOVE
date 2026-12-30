package com.duelcove.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.duelcove.app.ui.DuelcoveRoot
import com.duelcove.app.ui.MainViewModel
import com.duelcove.app.ui.theme.DuelcoveTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DuelcoveTheme {
                DuelcoveRoot(viewModel)
            }
        }
    }
}
