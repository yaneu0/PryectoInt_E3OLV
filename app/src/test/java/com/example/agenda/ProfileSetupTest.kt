package com.example.agenda

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileSetupTest {
    private class FakeStore(var saved: UserProfile? = null) : ProfileStore {
        var saveCount = 0
        override fun load() = saved
        override fun save(profile: UserProfile) {
            saved = profile
            saveCount++
        }
    }

    private fun typed(name: String, city: String, store: FakeStore = FakeStore()): ProfileSetup {
        val setup = ProfileSetup(store)
        setup.onNameChange(name)
        setup.onCityChange(city)
        return setup
    }

    @Test fun firstLaunchHasNoProfile() = assertNull(ProfileSetup(FakeStore()).profile)

    @Test fun laterLaunchRestoresSavedProfile() {
        val existing = UserProfile("Ana", "Santa Ana")
        assertEquals(existing, ProfileSetup(FakeStore(existing)).profile)
    }

    @Test fun submitSavesCleanedValues() {
        val store = FakeStore()
        val setup = typed("  Ana   María ", " Santa  Ana ", store)
        assertTrue(setup.submit())
        assertEquals(UserProfile("Ana María", "Santa Ana"), store.saved)
        assertEquals(UserProfile("Ana María", "Santa Ana"), setup.profile)
    }

    @Test fun blankNameIsRejected() {
        val store = FakeStore()
        val setup = typed("   ", "Santa Ana", store)
        assertFalse(setup.submit())
        assertEquals(FieldError.Empty, setup.nameError)
        assertNull(setup.cityError)
        assertEquals(0, store.saveCount)
        assertNull(setup.profile)
    }

    @Test fun blankCityIsRejected() {
        val setup = typed("Ana", "")
        assertFalse(setup.submit())
        assertNull(setup.nameError)
        assertEquals(FieldError.Empty, setup.cityError)
    }

    @Test fun bothErrorsAreReportedTogether() {
        val setup = typed("", "")
        assertFalse(setup.submit())
        assertEquals(FieldError.Empty, setup.nameError)
        assertEquals(FieldError.Empty, setup.cityError)
    }

    @Test fun nameLengthLimit() {
        assertTrue(typed("a".repeat(ProfileRules.MAX_NAME), "X").submit())
        val tooLong = typed("a".repeat(ProfileRules.MAX_NAME + 1), "X")
        assertFalse(tooLong.submit())
        assertEquals(FieldError.TooLong, tooLong.nameError)
    }

    @Test fun cityLengthLimit() {
        assertTrue(typed("Ana", "c".repeat(ProfileRules.MAX_CITY)).submit())
        val tooLong = typed("Ana", "c".repeat(ProfileRules.MAX_CITY + 1))
        assertFalse(tooLong.submit())
        assertEquals(FieldError.TooLong, tooLong.cityError)
    }

    @Test fun lengthIsCheckedAfterCleaning() =
        assertTrue(typed("  " + "a".repeat(ProfileRules.MAX_NAME) + "  ", "X").submit())

    @Test fun typingClearsOnlyThatFieldsError() {
        val setup = typed("", "")
        setup.submit()
        setup.onNameChange("A")
        assertNull(setup.nameError)
        assertEquals(FieldError.Empty, setup.cityError)
    }

    @Test fun failedSubmitKeepsWhatWasTyped() {
        val setup = typed("", "Santa Ana")
        setup.submit()
        assertEquals("Santa Ana", setup.city)
    }
}
