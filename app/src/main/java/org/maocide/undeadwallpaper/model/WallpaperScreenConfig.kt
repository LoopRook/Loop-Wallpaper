package org.maocide.undeadwallpaper.model

/**
 * Complete snapshot of per-screen wallpaper media and playback/interaction settings
 * for either the Home or Lock screen.
 */
data class WallpaperScreenConfig(
    val videoUri: String,
    val anchorUri: String = videoUri,
    val playbackMode: PlaybackMode = PlaybackMode.LOOP,
    val startTime: StartTime = StartTime.RESUME,
    val statusBarColor: StatusBarColor = StatusBarColor.AUTO,
    val parallaxEnabled: Boolean = false,
    val parallaxStrength: Float = 0.4f,
    val kineticEffectType: KineticEffectType = KineticEffectType.NONE,
    val kineticIntensity: Float = 1.0f,
    val kineticHapticsEnabled: Boolean = false
)
