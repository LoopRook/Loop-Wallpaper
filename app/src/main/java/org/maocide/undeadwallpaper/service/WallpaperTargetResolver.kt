package org.maocide.undeadwallpaper.service

import android.app.WallpaperManager
import org.maocide.undeadwallpaper.model.WallpaperTarget

enum class EngineScreenRole {
    DEDICATED_HOME,
    DEDICATED_LOCK,
    SHARED
}

enum class ApplyOutcome {
    APPLY_HOME_ONLY,
    APPLY_LOCK_ONLY,
    APPLY_BOTH
}

/**
 * Pure policy functions resolving engine screen roles, active playback targets,
 * Material You color targets, and Android 16+ [android.app.wallpaper.WallpaperDescription] IDs.
 */
object WallpaperTargetResolver {
    const val DESC_ID_HOME = "home"
    const val DESC_ID_LOCK = "lock"
    const val DESC_ID_SHARED = "shared"

    fun parseDescriptionTarget(descriptionId: String?): WallpaperTarget? {
        return when (descriptionId) {
            DESC_ID_HOME -> WallpaperTarget.HOME
            DESC_ID_LOCK -> WallpaperTarget.LOCK
            else -> null
        }
    }

    fun resolveEngineRole(
        descriptionTarget: WallpaperTarget?,
        wallpaperFlags: Int
    ): EngineScreenRole {
        if (descriptionTarget == WallpaperTarget.HOME) return EngineScreenRole.DEDICATED_HOME
        if (descriptionTarget == WallpaperTarget.LOCK) return EngineScreenRole.DEDICATED_LOCK

        val hasSystem = (wallpaperFlags and WallpaperManager.FLAG_SYSTEM) != 0
        val hasLock = (wallpaperFlags and WallpaperManager.FLAG_LOCK) != 0

        return when {
            hasLock && !hasSystem -> EngineScreenRole.DEDICATED_LOCK
            hasSystem && !hasLock -> EngineScreenRole.DEDICATED_HOME
            else -> EngineScreenRole.SHARED
        }
    }

    fun resolvePlaybackTarget(
        role: EngineScreenRole,
        hasValidLockVideo: Boolean
    ): WallpaperTarget {
        return if (role == EngineScreenRole.DEDICATED_LOCK && hasValidLockVideo) {
            WallpaperTarget.LOCK
        } else {
            WallpaperTarget.HOME
        }
    }

    fun resolveColorTarget(
        role: EngineScreenRole,
        hasValidLockVideo: Boolean
    ): WallpaperTarget {
        return if (role == EngineScreenRole.DEDICATED_LOCK && hasValidLockVideo) {
            WallpaperTarget.LOCK
        } else {
            WallpaperTarget.HOME
        }
    }

    fun resolveApplyOutcome(which: Int): ApplyOutcome {
        val hasSystem = (which and WallpaperManager.FLAG_SYSTEM) != 0
        val hasLock = (which and WallpaperManager.FLAG_LOCK) != 0
        return when {
            hasLock && !hasSystem -> ApplyOutcome.APPLY_LOCK_ONLY
            hasSystem && !hasLock -> ApplyOutcome.APPLY_HOME_ONLY
            else -> ApplyOutcome.APPLY_BOTH
        }
    }

    fun descriptionIdForApplyFlags(which: Int): String {
        return when (resolveApplyOutcome(which)) {
            ApplyOutcome.APPLY_LOCK_ONLY -> DESC_ID_LOCK
            ApplyOutcome.APPLY_HOME_ONLY -> DESC_ID_HOME
            ApplyOutcome.APPLY_BOTH -> DESC_ID_SHARED
        }
    }

    fun shouldConsumeStagedOnFlagsChanged(oldFlags: Int, newFlags: Int): Boolean {
        val both = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        return newFlags == both && oldFlags != both
    }
}
