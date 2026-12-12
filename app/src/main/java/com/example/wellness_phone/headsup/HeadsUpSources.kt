package com.example.wellness_phone.headsup

fun interface TaggedAppsSource {
    fun tagged(): Set<String>
}

fun interface HeadsUpSettingsSource {
    fun enabled(): Boolean
}

fun interface TaskSource {
    fun titles(): List<String>
}

// Temporary until settings (tagged apps) and the task list exist.
object DefaultTaggedApps : TaggedAppsSource {
    override fun tagged() = setOf(
        "com.zhiliaoapp.musically", "com.instagram.android", "com.google.android.youtube",
        "com.facebook.katana", "com.reddit.frontpage",
    )
}

object HardcodedTasks : TaskSource {
    override fun titles() = listOf("Citește 10 pagini", "Fă o plimbare de 10 minute", "Scrie în jurnal")
}

// Issue #8: off by default, as warning notifications alone did not change behaviour (#1). Profile (#5) turns it on.
object DefaultHeadsUpSettings : HeadsUpSettingsSource {
    override fun enabled() = false
}
