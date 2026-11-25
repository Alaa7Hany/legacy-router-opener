package com.alaa.legacyrouteropener

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.alaa.legacyrouteropener.presentation.home.view.HomeScreen
import com.alaa.legacyrouteropener.presentation.home.viewmodel.HomeViewModel

class MainActivity : ComponentActivity() {
    private val container get() = (application as LegacyRouterApplication).container
    private val viewModel: HomeViewModel by viewModels { container.homeViewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HomeScreen(
                viewModel = viewModel,
                msg = container.messages::get
            )
        }
    }
}
