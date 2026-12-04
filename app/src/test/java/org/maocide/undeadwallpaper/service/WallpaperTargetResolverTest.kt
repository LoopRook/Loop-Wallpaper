package org.maocide.undeadwallpaper.service

import android.app.WallpaperManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.maocide.undeadwallpaper.model.WallpaperTarget

class WallpaperTargetResolverTest {

    @Test
    fun parseDescriptionTarget_mapsKnownIds() {
        assertEquals(WallpaperTarget.HOME, WallpaperTargetResolver.parseDescriptionTarget(WallpaperTargetResolver.DESC_ID_HOME))
        assertEquals(WallpaperTarget.LOCK, WallpaperTargetResolver.parseDescriptionTarget(WallpaperTargetResolver.DESC_ID_LOCK))
        assertNull(WallpaperTargetResolver.parseDescriptionTarget(WallpaperTargetResolver.DESC_ID_SHARED))
        assertNull(WallpaperTargetResolver.parseDescriptionTarget(null))
        assertNull(WallpaperTargetResolver.parseDescriptionTarget("unknown"))
    }

    @Test
    fun resolveEngineRole_prefersDescriptionTargetOverFlags() {
        assertEquals(
            EngineScreenRole.DEDICATED_HOME,
            WallpaperTargetResolver.resolveEngineRole(WallpaperTarget.HOME, WallpaperManager.FLAG_LOCK)
        )
        assertEquals(
            EngineScreenRole.DEDICATED_LOCK,
            WallpaperTargetResolver.resolveEngineRole(WallpaperTarget.LOCK, WallpaperManager.FLAG_SYSTEM)
        )
    }

    @Test
    fun resolveEngineRole_mapsWallpaperFlagsWhenNoDescription() {
        assertEquals(
            EngineScreenRole.DEDICATED_HOME,
            WallpaperTargetResolver.resolveEngineRole(null, WallpaperManager.FLAG_SYSTEM)
        )
        assertEquals(
            EngineScreenRole.DEDICATED_LOCK,
            WallpaperTargetResolver.resolveEngineRole(null, WallpaperManager.FLAG_LOCK)
        )
        assertEquals(
            EngineScreenRole.SHARED,
            WallpaperTargetResolver.resolveEngineRole(null, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        )
        assertEquals(
            EngineScreenRole.SHARED,
            WallpaperTargetResolver.resolveEngineRole(null, 0)
        )
    }

    @Test
    fun resolvePlaybackTarget_mapsEngineRoleAndLockAvailability() {
        assertEquals(
            WallpaperTarget.LOCK,
            WallpaperTargetResolver.resolvePlaybackTarget(
                role = EngineScreenRole.DEDICATED_LOCK,
                hasValidLockVideo = true
            )
        )
        assertEquals(
            WallpaperTarget.HOME,
            WallpaperTargetResolver.resolvePlaybackTarget(
                role = EngineScreenRole.DEDICATED_LOCK,
                hasValidLockVideo = false
            )
        )
        assertEquals(
            WallpaperTarget.HOME,
            WallpaperTargetResolver.resolvePlaybackTarget(
                role = EngineScreenRole.DEDICATED_HOME,
                hasValidLockVideo = true
            )
        )
        assertEquals(
            WallpaperTarget.HOME,
            WallpaperTargetResolver.resolvePlaybackTarget(
                role = EngineScreenRole.SHARED,
                hasValidLockVideo = true
            )
        )
    }

    @Test
    fun resolveColorTarget_anchorsSharedAndHomeToHomeAndAllowsDedicatedLock() {
        assertEquals(
            WallpaperTarget.HOME,
            WallpaperTargetResolver.resolveColorTarget(
                role = EngineScreenRole.SHARED,
                hasValidLockVideo = true
            )
        )
        assertEquals(
            WallpaperTarget.HOME,
            WallpaperTargetResolver.resolveColorTarget(
                role = EngineScreenRole.DEDICATED_HOME,
                hasValidLockVideo = true
            )
        )
        assertEquals(
            WallpaperTarget.LOCK,
            WallpaperTargetResolver.resolveColorTarget(
                role = EngineScreenRole.DEDICATED_LOCK,
                hasValidLockVideo = true
            )
        )
        assertEquals(
            WallpaperTarget.HOME,
            WallpaperTargetResolver.resolveColorTarget(
                role = EngineScreenRole.DEDICATED_LOCK,
                hasValidLockVideo = false
            )
        )
    }

    @Test
    fun resolveApplyOutcome_mapsAllFlagCombinations() {
        assertEquals(
            ApplyOutcome.APPLY_HOME_ONLY,
            WallpaperTargetResolver.resolveApplyOutcome(WallpaperManager.FLAG_SYSTEM)
        )
        assertEquals(
            ApplyOutcome.APPLY_LOCK_ONLY,
            WallpaperTargetResolver.resolveApplyOutcome(WallpaperManager.FLAG_LOCK)
        )
        assertEquals(
            ApplyOutcome.APPLY_BOTH,
            WallpaperTargetResolver.resolveApplyOutcome(
                WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            )
        )
        assertEquals(
            ApplyOutcome.APPLY_BOTH,
            WallpaperTargetResolver.resolveApplyOutcome(0)
        )
    }

    @Test
    fun descriptionIdForApplyFlags_mapsAllFlagCombinations() {
        assertEquals(
            WallpaperTargetResolver.DESC_ID_HOME,
            WallpaperTargetResolver.descriptionIdForApplyFlags(WallpaperManager.FLAG_SYSTEM)
        )
        assertEquals(
            WallpaperTargetResolver.DESC_ID_LOCK,
            WallpaperTargetResolver.descriptionIdForApplyFlags(WallpaperManager.FLAG_LOCK)
        )
        assertEquals(
            WallpaperTargetResolver.DESC_ID_SHARED,
            WallpaperTargetResolver.descriptionIdForApplyFlags(
                WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            )
        )
        assertEquals(
            WallpaperTargetResolver.DESC_ID_SHARED,
            WallpaperTargetResolver.descriptionIdForApplyFlags(0)
        )
    }

    @Test
    fun shouldConsumeStagedOnFlagsChanged_onlyConsumesWhenGrowingToBoth() {
        val both = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        org.junit.Assert.assertTrue(
            WallpaperTargetResolver.shouldConsumeStagedOnFlagsChanged(WallpaperManager.FLAG_SYSTEM, both)
        )
        org.junit.Assert.assertTrue(
            WallpaperTargetResolver.shouldConsumeStagedOnFlagsChanged(WallpaperManager.FLAG_LOCK, both)
        )
        org.junit.Assert.assertTrue(
            WallpaperTargetResolver.shouldConsumeStagedOnFlagsChanged(0, both)
        )

        org.junit.Assert.assertFalse(
            WallpaperTargetResolver.shouldConsumeStagedOnFlagsChanged(both, WallpaperManager.FLAG_SYSTEM)
        )
        org.junit.Assert.assertFalse(
            WallpaperTargetResolver.shouldConsumeStagedOnFlagsChanged(both, WallpaperManager.FLAG_LOCK)
        )
        org.junit.Assert.assertFalse(
            WallpaperTargetResolver.shouldConsumeStagedOnFlagsChanged(both, both)
        )
        org.junit.Assert.assertFalse(
            WallpaperTargetResolver.shouldConsumeStagedOnFlagsChanged(
                WallpaperManager.FLAG_SYSTEM,
                WallpaperManager.FLAG_LOCK
            )
        )
    }
}
