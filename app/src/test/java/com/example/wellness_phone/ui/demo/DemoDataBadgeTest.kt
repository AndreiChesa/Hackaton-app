package com.example.wellness_phone.ui.demo

import com.example.wellness_phone.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DemoDataBadgeTest {

    @Test
    fun noBadgeOnRealDataAndRealTime() {
        assertNull(demoBadgeText(demoDataLoaded = false, timeTravelling = false))
    }

    @Test
    fun seededDataShowsTheDemoDataBadge() {
        assertEquals(R.string.demo_badge_data, demoBadgeText(demoDataLoaded = true, timeTravelling = false))
    }

    @Test
    fun aMovedClockIsFlaggedWithOrWithoutSeededData() {
        assertEquals(R.string.demo_badge_time_travel, demoBadgeText(demoDataLoaded = false, timeTravelling = true))
        assertEquals(
            R.string.demo_badge_data_and_time_travel,
            demoBadgeText(demoDataLoaded = true, timeTravelling = true),
        )
    }
}
