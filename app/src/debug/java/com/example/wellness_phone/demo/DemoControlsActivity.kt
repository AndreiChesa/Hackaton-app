package com.example.wellness_phone.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.wellness_phone.ui.theme.WellnessphoneTheme

class DemoControlsActivity : ComponentActivity() {
    private var refreshCount by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WellnessphoneTheme {
                // The Surface gives the text the theme's content colour over the dark window background.
                Surface(color = MaterialTheme.colorScheme.background) {
                    DemoControlsScreen(refreshCount = refreshCount, onRefresh = { refreshCount++ })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshCount++
    }
}
