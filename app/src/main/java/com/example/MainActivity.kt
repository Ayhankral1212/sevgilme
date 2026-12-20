package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.DengeApp
import com.example.ui.DengeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as DengeApplication
        val factory = DengeViewModel.Factory(app.repository, app.preferencesRepository)
        val viewModel = ViewModelProvider(this, factory)[DengeViewModel::class.java]

        setContent {
            DengeApp(viewModel = viewModel)
        }
    }
}
