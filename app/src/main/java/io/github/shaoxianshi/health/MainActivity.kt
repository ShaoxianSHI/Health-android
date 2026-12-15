package io.github.shaoxianshi.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import io.github.shaoxianshi.health.ui.HealthApp
import io.github.shaoxianshi.health.ui.HealthViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HealthApplication).container
        val viewModel = ViewModelProvider(this, HealthViewModel.Factory(container))[HealthViewModel::class.java]
        setContent {
            HealthApp(viewModel)
        }
    }
}
