package org.maocide.undeadwallpaper.event

import org.maocide.undeadwallpaper.model.WallpaperTarget

/**
 * In-memory event hierarchy representing internal configuration and state signals.
 * Used by [WallpaperEventBus] to securely communicate between UI and Service without
 * passing through Android OS Broadcast IPC.
 */
sealed interface WallpaperEvent {
    data class VideoUriChanged(val target: WallpaperTarget = WallpaperTarget.HOME) : WallpaperEvent
    data class PlaybackModeChanged(val target: WallpaperTarget = WallpaperTarget.HOME) : WallpaperEvent
    data object PlaylistReordered : WallpaperEvent
    data class VideoSettingsChanged(val fileName: String) : WallpaperEvent
    data class ParallaxChanged(val target: WallpaperTarget = WallpaperTarget.HOME) : WallpaperEvent
    data class KineticSettingsChanged(val target: WallpaperTarget = WallpaperTarget.HOME) : WallpaperEvent
    data class StatusBarColorChanged(val target: WallpaperTarget = WallpaperTarget.HOME) : WallpaperEvent
    data class WallpaperApplied(val target: WallpaperTarget, val isSplit: Boolean) : WallpaperEvent
    data object LockScreenModeChanged : WallpaperEvent
}
