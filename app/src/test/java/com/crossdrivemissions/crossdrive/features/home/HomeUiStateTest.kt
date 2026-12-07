package com.crossdrivemissions.crossdrive.features.home

import com.crossdrivemissions.crossdrive.core.LoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiStateTest {
    @Test
    fun `guest sample feed provides next trip and latest story for UI verification`() {
        val feed = HomeSampleData.guestFeed

        assertNotNull(feed.nextTrip)
        assertEquals("behia", feed.nextTrip?.eventId)
        assertEquals("Behia Mission Trip", feed.nextTrip?.title)
        assertNotNull(feed.latestStory)
        assertTrue(feed.latestStory?.hasFilm == true)
    }

    @Test
    fun `default HomeUiState starts in loading state`() {
        val state = HomeUiState()

        assertEquals(LoadState.Loading, state.loadState)
    }
}
