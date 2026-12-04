package org.maocide.undeadwallpaper.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import org.maocide.undeadwallpaper.data.PreferencesManager
import org.maocide.undeadwallpaper.model.KineticEffectType
import org.maocide.undeadwallpaper.model.PlaybackMode
import org.maocide.undeadwallpaper.model.StartTime
import org.maocide.undeadwallpaper.model.StatusBarColor
import org.maocide.undeadwallpaper.model.WallpaperScreenConfig
import org.maocide.undeadwallpaper.model.WallpaperTarget

class SettingsViewModel : ViewModel() {
    var selectedVideoUri: Uri? = null
    var isLaunchingWallpaperPicker: Boolean = false

    var draftPlaybackMode: PlaybackMode? = null
    var draftStartTime: StartTime? = null
    var draftStatusBarColor: StatusBarColor? = null
    var draftParallaxEnabled: Boolean? = null
    var draftParallaxStrength: Float? = null
    var draftKineticEffectType: KineticEffectType? = null
    var draftKineticIntensity: Float? = null
    var draftKineticHapticsEnabled: Boolean? = null

    fun loadDraftFrom(prefs: PreferencesManager, target: WallpaperTarget) {
        draftPlaybackMode = prefs.getPlaybackMode(target)
        draftStartTime = prefs.getStartTime(target)
        draftStatusBarColor = prefs.getStatusBarColor(target)
        draftParallaxEnabled = prefs.isParallaxEnabled(target)
        draftParallaxStrength = prefs.getParallaxStrength(target)
        draftKineticEffectType = prefs.getKineticEffectType(target)
        draftKineticIntensity = prefs.getKineticIntensity(target)
        draftKineticHapticsEnabled = prefs.isKineticHapticsEnabled(target)
    }

    fun clearDrafts() {
        draftPlaybackMode = null
        draftStartTime = null
        draftStatusBarColor = null
        draftParallaxEnabled = null
        draftParallaxStrength = null
        draftKineticEffectType = null
        draftKineticIntensity = null
        draftKineticHapticsEnabled = null
    }

    fun buildStagedConfig(prefs: PreferencesManager, uri: Uri): WallpaperScreenConfig {
        val uriStr = uri.toString()
        return WallpaperScreenConfig(
            videoUri = uriStr,
            anchorUri = uriStr,
            playbackMode = draftPlaybackMode ?: prefs.getPlaybackMode(WallpaperTarget.HOME),
            startTime = draftStartTime ?: prefs.getStartTime(WallpaperTarget.HOME),
            statusBarColor = draftStatusBarColor ?: prefs.getStatusBarColor(WallpaperTarget.HOME),
            parallaxEnabled = draftParallaxEnabled ?: prefs.isParallaxEnabled(WallpaperTarget.HOME),
            parallaxStrength = draftParallaxStrength ?: prefs.getParallaxStrength(WallpaperTarget.HOME),
            kineticEffectType = draftKineticEffectType ?: prefs.getKineticEffectType(WallpaperTarget.HOME),
            kineticIntensity = draftKineticIntensity ?: prefs.getKineticIntensity(WallpaperTarget.HOME),
            kineticHapticsEnabled = draftKineticHapticsEnabled ?: prefs.isKineticHapticsEnabled(WallpaperTarget.HOME)
        )
    }
}
