package com.example.wellness_phone

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.wellness_phone.ui.navigation.AppNavHost
import com.example.wellness_phone.ui.theme.WellnessphoneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Harta e dark, deci barele de sistem au mereu iconițe deschise la culoare.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            WellnessphoneTheme(darkTheme = true) {
                AppNavHost()
            }
        }
    }
}
