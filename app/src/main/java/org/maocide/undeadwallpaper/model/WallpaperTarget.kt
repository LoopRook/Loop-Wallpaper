package org.maocide.undeadwallpaper.model

/**
 * Identifies which wallpaper surface configuration is targeted.
 */
enum class WallpaperTarget(val id: String) {
    HOME("home"),
    LOCK("lock");

    companion object {
        fun fromId(id: String?): WallpaperTarget =
            entries.firstOrNull { it.id == id } ?: HOME
    }
}
