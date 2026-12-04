package org.maocide.undeadwallpaper.event

import org.maocide.undeadwallpaper.model.WallpaperTarget

/**
 * In-memory event hierarchy representing internal configuration and state signals.
 * Used by [WallpaperEventBus] to securely communicate between UI and Service without
 * passing through Android OS Broadcast IPC.
 */
sealed interface WallpaperEvent {
    data class VideoUriChanged(val target: WallpaperTarget = WallpaperTarget.HOME) : WallpaperEvent
    data object PlaybackModeChanged : WallpaperEvent
    data object PlaylistReordered : WallpaperEvent
    data class VideoSettingsChanged(val fileName: String) : WallpaperEvent
    data object ParallaxChanged : WallpaperEvent
    data object KineticSettingsChanged : WallpaperEvent
    data object StatusBarColorChanged : WallpaperEvent
    data class WallpaperApplied(val target: WallpaperTarget, val isSplit: Boolean) : WallpaperEvent
    data object LockScreenModeChanged : WallpaperEvent
}
