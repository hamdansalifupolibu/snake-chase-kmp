package com.snakechase.app

import com.russhwolf.settings.MapSettings
import com.snakechase.app.domain.repository.SettingsRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The one-time helpers (tour, first-run tips, the Dash hint) stay dismissed across restarts. */
class OnboardingFlagsTest {
    @Test
    fun theDashHint_isShownUntilTheFirstDash_andStaysGoneAfterARestart() {
        val storage = MapSettings()
        val repo = SettingsRepositoryImpl(storage)
        assertFalse(repo.settings.value.dashLearned, "a new player hasn't dashed yet: the hint can show")

        repo.updateSettings { it.copy(dashLearned = true, tourSeen = true, firstRunTipsSeen = true) }

        val reopened = SettingsRepositoryImpl(storage).settings.value
        assertTrue(reopened.dashLearned && reopened.tourSeen && reopened.firstRunTipsSeen)
    }
}
