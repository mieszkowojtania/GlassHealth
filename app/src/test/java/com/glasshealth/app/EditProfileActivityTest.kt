package com.glasshealth.app

import com.glasshealth.app.data.UserProfileConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class EditProfileActivityTest {

    @Test
    fun titlePresetsCycleCorrectly() {
        val presets = EditProfileActivity.TITLE_PRESETS
        val defaultTitle = UserProfileConfig.DEFAULT_SUBJECT_TITLE
        assertEquals(defaultTitle, presets[0])
        assertEquals("SUBJECT-A", EditProfileActivity.cyclePreset(defaultTitle, presets))
        assertEquals("SUBJECT-B", EditProfileActivity.cyclePreset("SUBJECT-A", presets))
        assertEquals("PATIENT-01", EditProfileActivity.cyclePreset("SUBJECT-B", presets))
        assertEquals("VAULT-HUD", EditProfileActivity.cyclePreset("PATIENT-01", presets))
        assertEquals("CYBORG-01", EditProfileActivity.cyclePreset("VAULT-HUD", presets))
        assertEquals(defaultTitle, EditProfileActivity.cyclePreset("CYBORG-01", presets))
        assertEquals(defaultTitle, EditProfileActivity.cyclePreset("UNKNOWN", presets))
    }

    @Test
    fun heightAdjustmentsWorkCorrectly() {
        assertEquals("156cm", EditProfileActivity.adjustHeight("151cm", 5))
        assertEquals("146cm", EditProfileActivity.adjustHeight("151cm", -5))
        assertEquals("0cm", EditProfileActivity.adjustHeight("3cm", -5))
    }

    @Test
    fun heightPresetsCycleCorrectly() {
        val presets = EditProfileActivity.HEIGHT_PRESETS
        assertEquals("150cm", EditProfileActivity.cyclePreset("140cm", presets))
        assertEquals(UserProfileConfig.DEFAULT_HEIGHT, EditProfileActivity.cyclePreset("150cm", presets))
        assertEquals("140cm", EditProfileActivity.cyclePreset("185cm", presets))
    }

    @Test
    fun ageAdjustmentsWorkCorrectly() {
        assertEquals("12y", EditProfileActivity.adjustAge("11y", 1))
        assertEquals("10y", EditProfileActivity.adjustAge("11y", -1))
        assertEquals("0y", EditProfileActivity.adjustAge("0y", -1))
    }

    @Test
    fun agePresetsCycleCorrectly() {
        val presets = EditProfileActivity.AGE_PRESETS
        assertEquals(UserProfileConfig.DEFAULT_AGE, EditProfileActivity.cyclePreset("10y", presets))
        assertEquals("10y", EditProfileActivity.cyclePreset("50y", presets))
    }

    @Test
    fun badgeIdAdjustmentsWorkCorrectly() {
        assertEquals("#62100", EditProfileActivity.adjustBadgeId("#62000", 100))
        assertEquals("#61900", EditProfileActivity.adjustBadgeId("#62000", -100))
        assertEquals("#0", EditProfileActivity.adjustBadgeId("#50", -100))
    }

    @Test
    fun badgeIdPresetsCycleCorrectly() {
        val presets = EditProfileActivity.BADGE_ID_PRESETS
        assertEquals("#62001", EditProfileActivity.cyclePreset(UserProfileConfig.DEFAULT_BADGE_ID, presets))
        assertEquals(UserProfileConfig.DEFAULT_BADGE_ID, EditProfileActivity.cyclePreset("#99999", presets))
    }
}
