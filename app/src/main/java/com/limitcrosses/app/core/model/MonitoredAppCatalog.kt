package com.limitcrosses.app.core.model

data class MonitoredAppDescriptor(
    val packageName: String,
    val displayName: String,
    val targetDomain: String,
    val isCoreMandatory: Boolean,
    val category: String
)

object MonitoredAppCatalog {

    const val PKG_FACEBOOK = "com.facebook.katana"
    const val PKG_INSTAGRAM = "com.instagram.android"
    const val PKG_SNAPCHAT = "com.snapchat.android"

    // Always-enforced core social platforms
    val CORE_APPS = listOf(
        MonitoredAppDescriptor(PKG_FACEBOOK, "Facebook", "facebook.com", isCoreMandatory = true, category = "Social"),
        MonitoredAppDescriptor(PKG_INSTAGRAM, "Instagram", "instagram.com", isCoreMandatory = true, category = "Social"),
        MonitoredAppDescriptor(PKG_SNAPCHAT, "Snapchat", "snapchat.com", isCoreMandatory = true, category = "Social")
    )

    // Expandable optional platforms — user decides individually whether to restrict each one
    val OPTIONAL_APPS = listOf(
        MonitoredAppDescriptor("com.google.android.youtube", "YouTube", "youtube.com", isCoreMandatory = false, category = "Video & Shorts"),
        MonitoredAppDescriptor("com.twitter.android", "X (Twitter)", "x.com", isCoreMandatory = false, category = "Microblog"),
        MonitoredAppDescriptor("com.reddit.frontpage", "Reddit", "reddit.com", isCoreMandatory = false, category = "Forums"),
        MonitoredAppDescriptor("com.instagram.barcelona", "Threads", "threads.net", isCoreMandatory = false, category = "Social"),
        MonitoredAppDescriptor("com.zhiliaoapp.musically", "TikTok", "tiktok.com", isCoreMandatory = false, category = "Short Video"),
        MonitoredAppDescriptor("com.android.chrome", "Chrome", "web", isCoreMandatory = false, category = "Browser")
    )

    val ALL_KNOWN_APPS = CORE_APPS + OPTIONAL_APPS

    /**
     * Combines mandatory core packages with whichever optional packages the user chose to restrict.
     */
    fun buildActivePackageMap(optedInOptionalPackages: Set<String>): Map<String, Pair<String, String>> {
        val map = linkedMapOf<String, Pair<String, String>>()
        CORE_APPS.forEach { app ->
            map[app.packageName] = app.displayName to app.targetDomain
        }
        OPTIONAL_APPS.forEach { app ->
            if (optedInOptionalPackages.contains(app.packageName)) {
                map[app.packageName] = app.displayName to app.targetDomain
            }
        }
        return map
    }
}
