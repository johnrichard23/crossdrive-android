package com.crossdrivemissions.crossdrive.features.profile

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.MemberProfile
import com.crossdrivemissions.crossdrive.models.MemberProfileError
import com.crossdrivemissions.crossdrive.models.MemberProfileField
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditProfileAndPrivacyTest {
    private fun testDispatchers(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }

    @Test
    fun `member profile validates name and half-filled emergency contact`() {
        val invalid =
            MemberProfile(
                name = "  ",
                mobile = "123",
                email = "joy@example.com",
                emergencyName = "Liza",
                emergencyMobile = "0917",
            )

        assertEquals(MemberProfileError.NameRequired, invalid.errors[MemberProfileField.Name])
        assertEquals(MemberProfileError.InvalidMobile, invalid.errors[MemberProfileField.Mobile])
        assertEquals(
            MemberProfileError.InvalidMobile,
            invalid.errors[MemberProfileField.EmergencyMobile],
        )
    }

    @Test
    fun `member profile normalizes philippine mobile numbers`() {
        val profile =
            MemberProfile(
                name = "  Joy Bañares ",
                mobile = "+63 917 555 0142",
                email = "joy@example.com",
                emergencyName = "",
                emergencyMobile = "",
            )

        assertEquals("Joy Bañares", profile.normalized.name)
        assertEquals("09175550142", profile.normalized.mobile)
        assertTrue(profile.errors.isEmpty())
    }

    @Test
    fun `edit profile view model loads, detects changes, and saves`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            Dispatchers.setMain(dispatcher)
            try {
                val initial =
                    MemberProfile(
                        name = "Joy Bañares",
                        mobile = "09175550142",
                        email = "joy@example.com",
                        emergencyName = "",
                        emergencyMobile = "",
                    )
                var savedName: String? = null
                val vm =
                    EditProfileViewModel(
                        fetch = { initial },
                        update = {},
                        onSaved = { savedName = it.name },
                        dispatchers = testDispatchers(dispatcher),
                    )

                vm.load()
                advanceUntilIdle()
                assertFalse(vm.uiState.value.hasChanges)

                vm.updateDraft { it.copy(name = "Joy B.") }
                assertTrue(vm.uiState.value.hasChanges)

                vm.save()
                advanceUntilIdle()
                assertTrue(vm.uiState.value.savedSuccessfully)
                assertEquals("Joy B.", savedName)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `privacy data view model builds mailto and sets deleteFailed on error`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            Dispatchers.setMain(dispatcher)
            try {
                val mailto = PrivacyDataViewModel.dataRequestMailto("hello@crossdrive.example")
                assertEquals("mailto:hello@crossdrive.example?subject=Data%20request", mailto)
                assertNull(PrivacyDataViewModel.dataRequestMailto("bad"))

                val vm =
                    PrivacyDataViewModel(
                        deleteAccountAction = { throw NetworkError.Offline() },
                        dispatchers = testDispatchers(dispatcher),
                    )
                vm.deleteAccount()
                advanceUntilIdle()

                assertFalse(vm.uiState.value.isDeleting)
                assertTrue(vm.uiState.value.deleteFailed)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `edit profile view model maps offline error on load`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            Dispatchers.setMain(dispatcher)
            try {
                val vm =
                    EditProfileViewModel(
                        fetch = { throw NetworkError.Offline() },
                        update = {},
                        onSaved = {},
                        dispatchers = testDispatchers(dispatcher),
                    )
                vm.load()
                advanceUntilIdle()

                assertEquals(LoadState.Offline, vm.uiState.value.loadState)
            } finally {
                Dispatchers.resetMain()
            }
        }
}
