package org.maocide.undeadwallpaper.service

import android.app.wallpaper.WallpaperDescription
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Isolates Android 16 (API 36+) [WallpaperDescription] builder calls from older ART verifiers.
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
object WallpaperDescriptionCompat {
    fun buildForFlags(which: Int): WallpaperDescription {
        val id = WallpaperTargetResolver.descriptionIdForApplyFlags(which)
        return WallpaperDescription.Builder()
            .setId(id)
            .build()
    }
}
