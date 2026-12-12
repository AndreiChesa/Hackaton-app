package com.example.wellness_phone.ui.screens

import android.content.res.Resources
import com.example.wellness_phone.data.PINNED_PLACE_NAME
import com.example.wellness_phone.data.TaskPlace
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TaskMetaTextTest {

    private val resources: Resources get() = RuntimeEnvironment.getApplication().resources

    @Test
    fun aTaskWithoutAPlaceShowsItsDuration() {
        assertEquals("15 min", taskMetaText(resources, 15, place = null))
    }

    @Test
    fun aNamedPlaceIsShownByName() {
        val gym = TaskPlace("Gheorgheni gym", 46.77, 23.62)

        assertEquals("45 min at Gheorgheni gym", taskMetaText(resources, 45, gym))
    }

    @Test
    fun aSpotPinnedOnTheMapReadsAsASentence() {
        val pinned = TaskPlace(PINNED_PLACE_NAME, 46.77, 23.62)

        assertEquals("15 min, pinned on the map", taskMetaText(resources, 15, pinned))
    }
}
