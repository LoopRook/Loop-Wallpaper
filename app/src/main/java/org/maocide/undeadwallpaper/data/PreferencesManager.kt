package org.maocide.undeadwallpaper.data

import org.maocide.undeadwallpaper.model.PlaybackMode
import org.maocide.undeadwallpaper.model.ScalingMode
import org.maocide.undeadwallpaper.model.StartTime
import org.maocide.undeadwallpaper.model.StatusBarColor
import org.maocide.undeadwallpaper.model.KineticEffectType
import org.maocide.undeadwallpaper.model.WallpaperScreenConfig
import org.maocide.undeadwallpaper.model.WallpaperTarget

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.maocide.undeadwallpaper.model.VideoSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import android.net.Uri
import org.maocide.undeadwallpaper.utils.FileLogger

/**
 * Manages SharedPreferences for the application.
 * This class encapsulates the logic for storing and retrieving user preferences.
 *
 * @param context The application context.
 */
class PreferencesManager(private val context: Context, prefsName: String = PREFS_NAME) {

    private val sharedPrefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val jsonParser = Json { ignoreUnknownKeys = true }

    private var cachedPlaylistSettingsString: String? = null
    private var cachedPlaylistSettings: List<VideoSettings>? = null

    private val checksumHelper = ConfigChecksumHelper()

    companion object {
        private const val TAG = "PreferencesManager"
        private const val PREFS_NAME = "DEFAULT"
        private const val KEY_VIDEO_URI = "video_uri"
        private const val KEY_ANCHOR_VIDEO_URI = "anchor_video_uri"
        private const val KEY_LOGGING_ENABLED = "logging_enabled"
        private const val KEY_PLAYBACK_MODE = "playback_mode"
        private const val KEY_SCALING_MODE = "scaling_mode"
        private const val KEY_POSITION_X = "video_position_x"
        private const val KEY_POSITION_Y = "video_position_y"
        private const val KEY_ZOOM = "video_zoom"
        private const val KEY_BRIGHTNESS = "video_brightness"
        private const val KEY_ROTATION = "video_rotation"

        private const val KEY_STATUSBAR_COLOR = "statusbar_color"

        private const val KEY_START_TIME = "start_time"

        private const val KEY_RECENT_FILES_LIST = "recent_files_list"
        private const val KEY_PLAYLIST_SETTINGS = "playlist_settings"
        private const val KEY_ACTIVE_PAGE = "active_page"

        private const val KEY_PARALLAX_ENABLED = "parallax_enabled"
        private const val KEY_PARALLAX_STRENGTH = "parallax_strength"
        private const val KEY_FLOATING_PREVIEW_ENABLED = "floating_preview_enabled"

        private const val KEY_KINETIC_EFFECT_TYPE = "kinetic_effect_type"
        private const val KEY_KINETIC_INTENSITY = "kinetic_intensity"
        private const val KEY_KINETIC_HAPTICS_ENABLED = "kinetic_haptics_enabled"

        // Independent Lock Screen configuration keys
        private const val KEY_SPLIT_WALLPAPER_ACTIVE = "split_wallpaper_active"
        private const val KEY_LOCK_VIDEO_URI = "lock_video_uri"
        private const val KEY_LOCK_ANCHOR_VIDEO_URI = "lock_anchor_video_uri"
        private const val KEY_LOCK_PLAYBACK_MODE = "lock_playback_mode"
        private const val KEY_LOCK_START_TIME = "lock_start_time"
        private const val KEY_LOCK_STATUSBAR_COLOR = "lock_statusbar_color"
        private const val KEY_LOCK_PARALLAX_ENABLED = "lock_parallax_enabled"
        private const val KEY_LOCK_PARALLAX_STRENGTH = "lock_parallax_strength"
        private const val KEY_LOCK_KINETIC_EFFECT_TYPE = "lock_kinetic_effect_type"
        private const val KEY_LOCK_KINETIC_INTENSITY = "lock_kinetic_intensity"
        private const val KEY_LOCK_KINETIC_HAPTICS_ENABLED = "lock_kinetic_haptics_enabled"

        const val KEY_TOMBSTONE_LEAN_ANGLE = "tombstone_lean_angle"
        const val KEY_TOMBSTONE_IS_BROKEN = "tombstone_is_broken"
        const val KEY_TOMBSTONE_MANUAL_TAP_COUNT = "tombstone_manual_tap_count"

        const val KEY_RAW_SCREEN_LONG_SIDE = "raw_screen_long_side"
        const val KEY_RAW_SCREEN_SHORT_SIDE = "raw_screen_short_side"

        // Transient State for ConfigCRC
        private var transientIsUndead = false

        // Transient staging snapshots for the native system wallpaper picker preview/apply handoff
        private val stagedPreviewLock = Any()

        @Volatile
        private var stagedPreviewConfig: WallpaperScreenConfig? = null

        @Volatile
        private var stagedPreviewConsumed: Boolean = false

        @Volatile
        private var preSessionHomeConfig: WallpaperScreenConfig? = null

        fun setStagedPreviewConfig(config: WallpaperScreenConfig?) {
            synchronized(stagedPreviewLock) {
                stagedPreviewConfig = config
                stagedPreviewConsumed = false
            }
        }

        fun getStagedPreviewConfig(): WallpaperScreenConfig? = stagedPreviewConfig

        fun consumeStagedPreviewConfig(): WallpaperScreenConfig? {
            synchronized(stagedPreviewLock) {
                if (stagedPreviewConsumed || stagedPreviewConfig == null) {
                    return null
                }
                stagedPreviewConsumed = true
                return stagedPreviewConfig
            }
        }

        fun setPreSessionHomeConfig(config: WallpaperScreenConfig?) {
            preSessionHomeConfig = config
        }

        fun getPreSessionHomeConfig(): WallpaperScreenConfig? = preSessionHomeConfig
    }

    init {
        migrateToPerVideoSettings()
        migrateParallaxSettings()
        migrateIntegritySeal()
    }

    private fun videoUriKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_VIDEO_URI else KEY_VIDEO_URI

    private fun anchorUriKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_ANCHOR_VIDEO_URI else KEY_ANCHOR_VIDEO_URI

    private fun playbackModeKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_PLAYBACK_MODE else KEY_PLAYBACK_MODE

    private fun startTimeKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_START_TIME else KEY_START_TIME

    private fun statusBarColorKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_STATUSBAR_COLOR else KEY_STATUSBAR_COLOR

    private fun parallaxEnabledKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_PARALLAX_ENABLED else KEY_PARALLAX_ENABLED

    private fun parallaxStrengthKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_PARALLAX_STRENGTH else KEY_PARALLAX_STRENGTH

    private fun kineticEffectTypeKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_KINETIC_EFFECT_TYPE else KEY_KINETIC_EFFECT_TYPE

    private fun kineticIntensityKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_KINETIC_INTENSITY else KEY_KINETIC_INTENSITY

    private fun kineticHapticsEnabledKey(target: WallpaperTarget): String =
        if (target == WallpaperTarget.LOCK) KEY_LOCK_KINETIC_HAPTICS_ENABLED else KEY_KINETIC_HAPTICS_ENABLED

    private fun migrateIntegritySeal() {
        val hasHardwareKey = checksumHelper.hasHardwareKey()
        val storedChecksum = sharedPrefs.getString(ConfigChecksumHelper.KEY_CONFIG_CRC, null)
        val hasChecksum = storedChecksum != null

        when (hasHardwareKey to hasChecksum) {
            false to false -> {
                // Genuine 1.4.0 Upgrade (First-time initialization)
                val rawUri = sharedPrefs.getString(KEY_VIDEO_URI, null)
                if (rawUri == "null" || rawUri.isNullOrBlank()) {
                    sharedPrefs.edit(commit = true) { remove(KEY_VIDEO_URI) }
                }
                checksumHelper.generateHardwareKey()
                updateSeal()
            }

            true to true -> {
                // Normal Steady State
                val playlistJson = sharedPrefs.getString(KEY_PLAYLIST_SETTINGS, null)
                val activeUri = sharedPrefs.getString(KEY_VIDEO_URI, null)
                if (!checksumHelper.verifyChecksum(playlistJson, activeUri, storedChecksum)) {
                    FileLogger.e(TAG, "Config checksum mismatch on boot, restoring defaults.")
                    resetCorruptedPrefs()
                }
            }

            true to false -> {
                // Unverified migration state
                FileLogger.e(TAG, "Config checksum missing on migration, resetting state.")
                resetCorruptedPrefs()
            }

            false to true -> {
                // Orphaned configuration state
                FileLogger.e(TAG, "Unrecognized configuration state, restoring defaults.")
                resetCorruptedPrefs()
            }
        }

        // Verify Lock Screen seal only when Lock Screen URI or Lock CRC exists
        val lockUri = sharedPrefs.getString(KEY_LOCK_VIDEO_URI, null)
        val lockCrc = sharedPrefs.getString(ConfigChecksumHelper.KEY_LOCK_CONFIG_CRC, null)
        if (lockUri != null || lockCrc != null) {
            if (!checksumHelper.verifyChecksumForTarget(null, lockUri, lockCrc, WallpaperTarget.LOCK)) {
                FileLogger.e(TAG, "Lock screen config checksum mismatch on boot, resetting lock screen defaults.")
                resetCorruptedLockPrefs()
            }
        }
    }

    private fun updateSeal() {
        val playlistJson = sharedPrefs.getString(KEY_PLAYLIST_SETTINGS, null)
        val activeUri = sharedPrefs.getString(KEY_VIDEO_URI, null)
        val checksum = checksumHelper.computeChecksum(playlistJson, activeUri)
        sharedPrefs.edit(commit = true) {
            putString(ConfigChecksumHelper.KEY_CONFIG_CRC, checksum)
        }
    }

    private fun resetCorruptedPrefs() {
        sharedPrefs.edit(commit = true) {
            remove(KEY_PLAYLIST_SETTINGS)
            remove(KEY_VIDEO_URI)
            remove(KEY_ANCHOR_VIDEO_URI)
            remove(KEY_ACTIVE_PAGE)
            remove(ConfigChecksumHelper.KEY_CONFIG_CRC)
        }
        cachedPlaylistSettingsString = null
        cachedPlaylistSettings = null

        checksumHelper.generateHardwareKey()
        updateSeal()
    }

    private fun resetCorruptedLockPrefs() {
        clearLockScreenConfig()
        setSplitWallpaperActive(false)
    }

    private fun verifyOrResetLockTarget(): Boolean {
        val lockUri = sharedPrefs.getString(KEY_LOCK_VIDEO_URI, null)
        val lockCrc = sharedPrefs.getString(ConfigChecksumHelper.KEY_LOCK_CONFIG_CRC, null)

        if (lockUri == null && lockCrc == null) {
            return true
        }

        if (!checksumHelper.verifyChecksumForTarget(null, lockUri, lockCrc, WallpaperTarget.LOCK)) {
            FileLogger.e(TAG, "Lock screen config checksum mismatch, restoring defaults.")
            resetCorruptedLockPrefs()
            return false
        }
        return true
    }

    private fun migrateParallaxSettings() {
        for (key in listOf(KEY_PARALLAX_STRENGTH, KEY_LOCK_PARALLAX_STRENGTH)) {
            if (sharedPrefs.contains(key)) {
                val current = sharedPrefs.getFloat(key, 0.4f)
                if (current > 1.5f) {
                    sharedPrefs.edit { putFloat(key, 0.4f) }
                }
            }
        }
    }

    private fun migrateToPerVideoSettings() {
        // If the new playlist settings already exist, migration is complete.
        if (sharedPrefs.contains(KEY_PLAYLIST_SETTINGS)) {
            return
        }

        val legacyListString = sharedPrefs.getString(KEY_RECENT_FILES_LIST, null)
        val legacyUri = sharedPrefs.getString(KEY_VIDEO_URI, null)

        if (legacyListString == null && legacyUri == null) {
            // Nothing to migrate
            return
        }

        // Read global settings
        val scalingModeOrdinal = sharedPrefs.getInt(KEY_SCALING_MODE, ScalingMode.FILL.ordinal)
        val scalingMode = ScalingMode.entries.getOrElse(scalingModeOrdinal) { ScalingMode.FILL }
        val positionX = sharedPrefs.getFloat(KEY_POSITION_X, 0.0f)
        val positionY = sharedPrefs.getFloat(KEY_POSITION_Y, 0.0f)
        val zoom = sharedPrefs.getFloat(KEY_ZOOM, 1.0f)
        val rotation = sharedPrefs.getFloat(KEY_ROTATION, 0.0f)
        val brightness = sharedPrefs.getFloat(KEY_BRIGHTNESS, 1.0f)

        val newPlaylistSettings = mutableListOf<VideoSettings>()
        val activeFileName = legacyUri?.let { Uri.parse(it).lastPathSegment }
        var activeFileAdded = false

        if (legacyListString != null) {
            try {
                val fileNames = jsonParser.decodeFromString<List<String>>(legacyListString)
                for (fileName in fileNames) {
                    if (fileName == activeFileName) {
                        newPlaylistSettings.add(
                            VideoSettings(
                                fileName = fileName,
                                scalingMode = scalingMode,
                                positionX = positionX,
                                positionY = positionY,
                                zoom = zoom,
                                rotation = rotation,
                                brightness = brightness
                            )
                        )
                        activeFileAdded = true
                    } else {
                        newPlaylistSettings.add(VideoSettings(fileName = fileName))
                    }
                }
            } catch (_: Exception) {
                // Ignore parsing errors and fall back to single URI if applicable
            }
        }

        if (!activeFileAdded && activeFileName != null) {
            newPlaylistSettings.add(
                VideoSettings(
                    fileName = activeFileName,
                    scalingMode = scalingMode,
                    positionX = positionX,
                    positionY = positionY,
                    zoom = zoom,
                    rotation = rotation,
                    brightness = brightness
                )
            )
        }

        // Save new format
        savePlaylistSettings(newPlaylistSettings)

        // Cleanup old keys
        sharedPrefs.edit {
            remove(KEY_RECENT_FILES_LIST)
            // Do NOT remove KEY_VIDEO_URI since it tracks the active video!
            remove(KEY_SCALING_MODE)
            remove(KEY_POSITION_X)
            remove(KEY_POSITION_Y)
            remove(KEY_ZOOM)
            remove(KEY_ROTATION)
            remove(KEY_BRIGHTNESS)
            remove("video_speed")
            remove("video_audio_enabled")
        }
    }

    fun isSplitWallpaperActive(): Boolean {
        return sharedPrefs.getBoolean(KEY_SPLIT_WALLPAPER_ACTIVE, false)
    }

    fun setSplitWallpaperActive(active: Boolean) {
        sharedPrefs.edit(commit = true) {
            putBoolean(KEY_SPLIT_WALLPAPER_ACTIVE, active)
        }
    }

    fun readScreenConfig(target: WallpaperTarget): WallpaperScreenConfig? {
        val videoUri = getActiveVideoUri(target) ?: return null
        val anchorUri = getAnchorVideoUri(target) ?: videoUri
        return WallpaperScreenConfig(
            videoUri = videoUri,
            anchorUri = anchorUri,
            playbackMode = getPlaybackMode(target),
            startTime = getStartTime(target),
            statusBarColor = getStatusBarColor(target),
            parallaxEnabled = isParallaxEnabled(target),
            parallaxStrength = getParallaxStrength(target),
            kineticEffectType = getKineticEffectType(target),
            kineticIntensity = getKineticIntensity(target),
            kineticHapticsEnabled = isKineticHapticsEnabled(target)
        )
    }

    fun writeScreenConfig(target: WallpaperTarget, config: WallpaperScreenConfig) {
        saveActiveVideoUri(config.videoUri, target)
        saveAnchorVideoUri(config.anchorUri, target)
        setPlaybackMode(config.playbackMode, target)
        saveStartTime(config.startTime, target)
        saveStatusBarColor(config.statusBarColor, target)
        setParallaxEnabled(config.parallaxEnabled, target)
        setParallaxStrength(config.parallaxStrength, target)
        setKineticEffectType(config.kineticEffectType, target)
        setKineticIntensity(config.kineticIntensity, target)
        setKineticHapticsEnabled(config.kineticHapticsEnabled, target)
    }

    fun clearLockScreenConfig() {
        sharedPrefs.edit(commit = true) {
            remove(KEY_LOCK_VIDEO_URI)
            remove(KEY_LOCK_ANCHOR_VIDEO_URI)
            remove(KEY_LOCK_PLAYBACK_MODE)
            remove(KEY_LOCK_START_TIME)
            remove(KEY_LOCK_STATUSBAR_COLOR)
            remove(KEY_LOCK_PARALLAX_ENABLED)
            remove(KEY_LOCK_PARALLAX_STRENGTH)
            remove(KEY_LOCK_KINETIC_EFFECT_TYPE)
            remove(KEY_LOCK_KINETIC_INTENSITY)
            remove(KEY_LOCK_KINETIC_HAPTICS_ENABLED)
            remove(ConfigChecksumHelper.KEY_LOCK_CONFIG_CRC)
        }
    }

    /**
     * Getter for playlist video settings implementing caching to avoid json decoding each call.
     * The cache is updated/invalidated by the save method.
     */
    fun getPlaylistSettings(): List<VideoSettings> {
        val jsonString = sharedPrefs.getString(KEY_PLAYLIST_SETTINGS, null)
        val activeUri = sharedPrefs.getString(KEY_VIDEO_URI, null)
        val storedChecksum = sharedPrefs.getString(ConfigChecksumHelper.KEY_CONFIG_CRC, null)

        if (!checksumHelper.verifyChecksum(jsonString, activeUri, storedChecksum)) {
            FileLogger.e(TAG, "Playlist checksum mismatch, restoring defaults.")
            resetCorruptedPrefs()
            return emptyList()
        }

        if (jsonString.isNullOrBlank()) {
            cachedPlaylistSettingsString = null
            cachedPlaylistSettings = null
            return emptyList()
        }
        val cachedSettings = cachedPlaylistSettings
        if (jsonString == cachedPlaylistSettingsString && cachedSettings != null) {
            return cachedSettings
        }
        return try {
            val decoded = jsonParser.decodeFromString<List<VideoSettings>>(jsonString)
            cachedPlaylistSettingsString = jsonString
            cachedPlaylistSettings = decoded
            decoded
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePlaylistSettings(playlist: List<VideoSettings>) {
        val jsonString = jsonParser.encodeToString(playlist)
        cachedPlaylistSettingsString = jsonString
        cachedPlaylistSettings = playlist
        val activeUri = sharedPrefs.getString(KEY_VIDEO_URI, null)
        val checksum = checksumHelper.computeChecksum(jsonString, activeUri)
        sharedPrefs.edit(commit = true) {
            putString(KEY_PLAYLIST_SETTINGS, jsonString)
            putString(ConfigChecksumHelper.KEY_CONFIG_CRC, checksum)
        }
    }

    fun getActivePage(): Int {
        return sharedPrefs.getInt(KEY_ACTIVE_PAGE, 0)
    }

    fun saveActivePage(page: Int) {
        sharedPrefs.edit { putInt(KEY_ACTIVE_PAGE, page) }
    }

    fun updateVideoSettings(fileName: String, updater: (VideoSettings) -> VideoSettings) {
        val currentList = getPlaylistSettings().toMutableList()
        val index = currentList.indexOfFirst { it.fileName == fileName }
        if (index != -1) {
            currentList[index] = updater(currentList[index])
        } else {
            currentList.add(updater(VideoSettings(fileName)))
        }
        savePlaylistSettings(currentList)
    }

    fun getVideoSettings(fileName: String): VideoSettings {
        return getPlaylistSettings().find { it.fileName == fileName } ?: VideoSettings(fileName)
    }

    /**
     * Saves the active video URI to SharedPreferences synchronously.
     * Synchronous save ensures that any broadcast listeners fired immediately after
     * will read the correct updated URI rather than racing the async disk write.
     *
     * @param uri The URI of the video to save.
     * @param target Target screen configuration (Home or Lock).
     */
    fun saveActiveVideoUri(uri: String, target: WallpaperTarget = WallpaperTarget.HOME) {
        if (uri.isBlank() || uri == "null") {
            FileLogger.w(TAG, "Attempted to save invalid URI string: '$uri', ignoring.")
            return
        }
        checksumHelper.generateHardwareKey()
        if (target == WallpaperTarget.HOME) {
            val playlistJson = sharedPrefs.getString(KEY_PLAYLIST_SETTINGS, null)
            val checksum = checksumHelper.computeChecksum(playlistJson, uri)
            sharedPrefs.edit(commit = true) {
                putString(KEY_VIDEO_URI, uri)
                putString(ConfigChecksumHelper.KEY_CONFIG_CRC, checksum)
            }
        } else {
            val checksum = checksumHelper.computeChecksumForTarget(null, uri, WallpaperTarget.LOCK)
            sharedPrefs.edit(commit = true) {
                putString(KEY_LOCK_VIDEO_URI, uri)
                putString(ConfigChecksumHelper.KEY_LOCK_CONFIG_CRC, checksum)
            }
        }
    }

    /**
     * Explicitly clears the active video URI for [target] and updates its checksum seal.
     */
    fun clearActiveVideoUri(target: WallpaperTarget) {
        checksumHelper.generateHardwareKey()
        if (target == WallpaperTarget.HOME) {
            val playlistJson = sharedPrefs.getString(KEY_PLAYLIST_SETTINGS, null)
            val checksum = checksumHelper.computeChecksum(playlistJson, null)
            sharedPrefs.edit(commit = true) {
                remove(KEY_VIDEO_URI)
                putString(ConfigChecksumHelper.KEY_CONFIG_CRC, checksum)
            }
        } else {
            sharedPrefs.edit(commit = true) {
                remove(KEY_LOCK_VIDEO_URI)
                remove(ConfigChecksumHelper.KEY_LOCK_CONFIG_CRC)
            }
        }
    }

    /**
     * Retrieves the active video URI from SharedPreferences.
     *
     * @return The saved video URI, or null if not found.
     */
    fun getActiveVideoUri(target: WallpaperTarget = WallpaperTarget.HOME): String? {
        if (target == WallpaperTarget.HOME) {
            val jsonString = sharedPrefs.getString(KEY_PLAYLIST_SETTINGS, null)
            val activeUri = sharedPrefs.getString(KEY_VIDEO_URI, null)
            val storedChecksum = sharedPrefs.getString(ConfigChecksumHelper.KEY_CONFIG_CRC, null)

            if (!checksumHelper.verifyChecksum(jsonString, activeUri, storedChecksum)) {
                FileLogger.e(TAG, "Active URI checksum mismatch, restoring defaults.")
                resetCorruptedPrefs()
                return sharedPrefs.getString(KEY_VIDEO_URI, null)
                    ?.takeIf { it.isNotBlank() && it != "null" }
            }
            return activeUri?.takeIf { it.isNotBlank() && it != "null" }
        } else {
            if (!verifyOrResetLockTarget()) {
                return null
            }
            val lockUri = sharedPrefs.getString(KEY_LOCK_VIDEO_URI, null)
            return lockUri?.takeIf { it.isNotBlank() && it != "null" }
        }
    }

    /**
     * Saves the anchor video URI to SharedPreferences.
     * This represents the user-selected video anchor for Material You dynamic theming.
     * Unlike [saveActiveVideoUri], this is NOT modified by automatic playlist advancement.
     */
    fun saveAnchorVideoUri(uri: String, target: WallpaperTarget = WallpaperTarget.HOME) {
        if (uri.isBlank() || uri == "null") {
            FileLogger.w(TAG, "Attempted to save invalid anchor URI string: '$uri', ignoring.")
            return
        }
        sharedPrefs.edit {
            putString(anchorUriKey(target), uri)
        }
    }

    fun clearAnchorVideoUri(target: WallpaperTarget) {
        sharedPrefs.edit {
            remove(anchorUriKey(target))
        }
    }

    /**
     * Retrieves the anchor video URI from SharedPreferences.
     * If uninitialized or blank, seamlessly falls back to [getActiveVideoUri].
     */
    fun getAnchorVideoUri(target: WallpaperTarget = WallpaperTarget.HOME): String? {
        val anchorUri = sharedPrefs.getString(anchorUriKey(target), null)
        return if (!anchorUri.isNullOrBlank() && anchorUri != "null") {
            anchorUri
        } else {
            getActiveVideoUri(target)
        }
    }


    /**
     * Gets the current playback mode from SharedPreferences.
     * @return The current playback mode.
     */
    fun getPlaybackMode(target: WallpaperTarget = WallpaperTarget.HOME): PlaybackMode {
        val storedOrdinal = sharedPrefs.getInt(playbackModeKey(target), PlaybackMode.LOOP.ordinal)
        return PlaybackMode.entries.getOrElse(storedOrdinal) { PlaybackMode.LOOP }
    }

    /**
     * Sets the playback mode in SharedPreferences.
     * @param mode The new playback mode.
     */
    fun setPlaybackMode(mode: PlaybackMode, target: WallpaperTarget = WallpaperTarget.HOME) {
        sharedPrefs.edit {
            putInt(playbackModeKey(target), mode.ordinal)
        }
    }

    /**
     * Saves the start time preference.
     * Default is 0 Resume, Start is 1, Random is 2
     */
    fun saveStartTime(startTime: StartTime, target: WallpaperTarget = WallpaperTarget.HOME) {
        sharedPrefs.edit { putInt(startTimeKey(target), startTime.ordinal) }
    }

    fun getStartTime(target: WallpaperTarget = WallpaperTarget.HOME): StartTime {
        val storedOrdinal = sharedPrefs.getInt(startTimeKey(target), StartTime.RESUME.ordinal)
        return StartTime.entries.getOrElse(storedOrdinal) { StartTime.RESUME }
    }

    /**
     * Saves the status bar color.
     * Default is 0, Light is 1, Dark is 2
     */
    fun saveStatusBarColor(color: StatusBarColor, target: WallpaperTarget = WallpaperTarget.HOME) {
        sharedPrefs.edit { putInt(statusBarColorKey(target), color.ordinal) }
    }

    fun getStatusBarColor(target: WallpaperTarget = WallpaperTarget.HOME): StatusBarColor {
        val storedOrdinal = sharedPrefs.getInt(statusBarColorKey(target), StatusBarColor.AUTO.ordinal)
        return StatusBarColor.entries.getOrElse(storedOrdinal) { StatusBarColor.AUTO }
    }

    fun saveLoggingEnabled(enabled: Boolean) {
        sharedPrefs.edit { putBoolean(KEY_LOGGING_ENABLED, enabled) }
    }

    fun isLoggingEnabled(): Boolean {
        return sharedPrefs.getBoolean(KEY_LOGGING_ENABLED, false)
    }

    fun setParallaxEnabled(enabled: Boolean, target: WallpaperTarget = WallpaperTarget.HOME) {
        sharedPrefs.edit { putBoolean(parallaxEnabledKey(target), enabled) }
    }

    fun isParallaxEnabled(target: WallpaperTarget = WallpaperTarget.HOME): Boolean {
        return sharedPrefs.getBoolean(parallaxEnabledKey(target), false)
    }

    fun setParallaxStrength(strength: Float, target: WallpaperTarget = WallpaperTarget.HOME) {
        sharedPrefs.edit { putFloat(parallaxStrengthKey(target), strength) }
    }

    fun getParallaxStrength(target: WallpaperTarget = WallpaperTarget.HOME): Float {
        return sharedPrefs.getFloat(parallaxStrengthKey(target), 0.4f).coerceIn(0.1f, 1.5f)
    }

    fun setFloatingPreviewEnabled(enabled: Boolean) {
        sharedPrefs.edit { putBoolean(KEY_FLOATING_PREVIEW_ENABLED, enabled) }
    }

    fun isFloatingPreviewEnabled(): Boolean {
        return sharedPrefs.getBoolean(KEY_FLOATING_PREVIEW_ENABLED, true)
    }

    fun setKineticEffectType(type: KineticEffectType, target: WallpaperTarget = WallpaperTarget.HOME) {
        sharedPrefs.edit { putString(kineticEffectTypeKey(target), type.id) }
    }

    fun getKineticEffectType(target: WallpaperTarget = WallpaperTarget.HOME): KineticEffectType {
        val raw = sharedPrefs.getString(kineticEffectTypeKey(target), KineticEffectType.NONE.id)
        return KineticEffectType.fromId(raw)
    }

    fun setKineticIntensity(intensity: Float, target: WallpaperTarget = WallpaperTarget.HOME) {
        sharedPrefs.edit { putFloat(kineticIntensityKey(target), intensity.coerceIn(0.5f, 2.0f)) }
    }

    fun getKineticIntensity(target: WallpaperTarget = WallpaperTarget.HOME): Float {
        return sharedPrefs.getFloat(kineticIntensityKey(target), 1.0f).coerceIn(0.5f, 2.0f)
    }

    fun setKineticHapticsEnabled(enabled: Boolean, target: WallpaperTarget = WallpaperTarget.HOME) {
        sharedPrefs.edit { putBoolean(kineticHapticsEnabledKey(target), enabled) }
    }

    fun isKineticHapticsEnabled(target: WallpaperTarget = WallpaperTarget.HOME): Boolean {
        return sharedPrefs.getBoolean(kineticHapticsEnabledKey(target), false)
    }

    fun setUndead(isUndead: Boolean) {
        transientIsUndead = isUndead
    }

    fun isUndead(): Boolean {
        return transientIsUndead
    }

    fun getTombstoneLeanAngle(): Float {
        return sharedPrefs.getFloat(KEY_TOMBSTONE_LEAN_ANGLE, 0f)
    }

    fun isTombstoneBroken(): Boolean {
        return sharedPrefs.getBoolean(KEY_TOMBSTONE_IS_BROKEN, false)
    }

    fun getTombstoneTapCount(): Int {
        return sharedPrefs.getInt(KEY_TOMBSTONE_MANUAL_TAP_COUNT, 0)
    }

    fun saveTombstoneState(angle: Float, isBroken: Boolean, tapCount: Int) {
        sharedPrefs.edit {
            putFloat(KEY_TOMBSTONE_LEAN_ANGLE, angle)
            putBoolean(KEY_TOMBSTONE_IS_BROKEN, isBroken)
            putInt(KEY_TOMBSTONE_MANUAL_TAP_COUNT, tapCount)
        }
    }

    fun saveTombstoneTapCount(tapCount: Int) {
        sharedPrefs.edit { putInt(KEY_TOMBSTONE_MANUAL_TAP_COUNT, tapCount) }
    }

    fun saveRawScreenDimensions(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        val longSide = maxOf(width, height)
        val shortSide = minOf(width, height)
        if (getRawScreenLongSide() != longSide || getRawScreenShortSide() != shortSide) {
            sharedPrefs.edit {
                putInt(KEY_RAW_SCREEN_LONG_SIDE, longSide)
                putInt(KEY_RAW_SCREEN_SHORT_SIDE, shortSide)
            }
        }
    }

    fun getRawScreenLongSide(): Int = sharedPrefs.getInt(KEY_RAW_SCREEN_LONG_SIDE, 0)

    fun getRawScreenShortSide(): Int = sharedPrefs.getInt(KEY_RAW_SCREEN_SHORT_SIDE, 0)

    fun getAccordionSeenEpoch(key: String): Int = sharedPrefs.getInt(key, 0)

    fun setAccordionSeenEpoch(key: String, epoch: Int) {
        sharedPrefs.edit { putInt(key, epoch) }
    }
}

