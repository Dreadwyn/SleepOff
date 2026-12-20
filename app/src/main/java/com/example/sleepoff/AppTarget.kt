package com.example.sleepoff

enum class AppTarget(
    val id: String,
    val packages: Set<String>
) {
    ALL("all", emptySet()),
    TIKTOK(
        "tiktok",
        setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
    ),
    YOUTUBE(
        "youtube",
        setOf("com.google.android.youtube", "app.revanced.android.youtube", "com.google.android.apps.youtube.music")
    ),
    INSTAGRAM(
        "instagram",
        setOf("com.instagram.android")
    ),
    TWITCH(
        "twitch",
        setOf("tv.twitch.android.app")
    ),
    MUSIC(
        "music",
        setOf(
            "com.spotify.music",
            "ru.yandex.music",
            "com.google.android.apps.youtube.music",
            "com.apple.android.music"
        )
    );

    fun matches(pkg: String?): Boolean {
        if (this == ALL) return true
        if (pkg.isNullOrBlank()) return false
        return pkg in packages
    }

    companion object {
        fun fromId(id: String?): AppTarget =
            values().firstOrNull { it.id == id } ?: ALL
    }
}
