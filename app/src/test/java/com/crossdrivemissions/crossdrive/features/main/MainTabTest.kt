package com.crossdrivemissions.crossdrive.features.main

import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import org.junit.Assert.assertEquals
import org.junit.Test

class MainTabTest {
    @Test
    fun `tabs appear in exact five-tab order with matching icons and string resources`() {
        val tabs = MainTab.entries

        assertEquals(
            listOf(MainTab.Home, MainTab.Events, MainTab.Ministries, MainTab.Pray, MainTab.Profile),
            tabs,
        )
        assertEquals(CDIcon.Home, MainTab.Home.icon)
        assertEquals(CDIcon.Mission, MainTab.Events.icon)
        assertEquals(CDIcon.People, MainTab.Ministries.icon)
        assertEquals(CDIcon.Pray, MainTab.Pray.icon)
        assertEquals(CDIcon.User, MainTab.Profile.icon)
        assertEquals(R.string.tab_home, MainTab.Home.titleRes)
        assertEquals(35, CDIcon.entries.size)
    }
}
