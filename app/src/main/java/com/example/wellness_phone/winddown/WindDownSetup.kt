package com.example.wellness_phone.winddown

import android.content.Context
import com.example.wellness_phone.AppContainer

fun createWindDownController(context: Context, container: AppContainer): WindDownController {
    val prefs = context.getSharedPreferences("wind_down", Context.MODE_PRIVATE)
    return WindDownController(
        clock = container.clock,
        nudgeSettings = container.nudgeSettings,
        settings = StoredWindDownSettings(container.settingsRepository),
        riskyWindows = container.learnedRiskyWindows::current,
        memory = PrefsWindDownMemory(prefs),
        grayscale = SystemGrayscale(context),
        dnd = SystemDndRules(context, prefs),
        notice = WindDownNotifier(context),
    )
}
