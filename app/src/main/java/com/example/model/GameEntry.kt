package com.example.model

data class GameEntry(
    val packageName: String,
    val displayName: String,
    val versionName: String,
    val isCategoryGame: Boolean,
    val isManuallyAdded: Boolean = false,
    val isFavorite: Boolean = false,
    val supportsNativeController: Boolean = false,
    val preferredMode: ControlMode = ControlMode.TOUCH_MAPPING,
    val activeProfileId: String? = null,
    val lastPlayedAt: Long? = null,
    val playCount: Int = 0,
    val canLaunch: Boolean = true,
    val targetSdkVersion: Int = 0
)

enum class GameSortOption(val label: String) {
    RECENTLY_PLAYED("Recently Played"),
    NAME("Name"),
    FAVORITES("Favorites")
}

enum class GameFilterOption(val label: String) {
    ALL("All Games"),
    NATIVE("Native Support"),
    TOUCH_MAP("Touch Map")
}

data class InstalledAppCandidate(
    val packageName: String,
    val displayName: String,
    val versionName: String,
    val isCategoryGame: Boolean,
    val supportsNativeHint: Boolean
)
