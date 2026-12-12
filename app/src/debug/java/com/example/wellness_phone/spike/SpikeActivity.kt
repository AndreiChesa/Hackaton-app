package com.example.wellness_phone.spike

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.wellness_phone.ui.theme.WellnessphoneTheme

class SpikeActivity : ComponentActivity() {
    private var refreshCount by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WellnessphoneTheme {
                SpikeScreen(refreshCount = refreshCount, onRefresh = { refreshCount++ })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshCount++
    }
}
