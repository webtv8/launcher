package com.hsae.d531mc.launcher.ui.theme.utils

/** 发布版本按三个数字段比较，同时识别 APK 的 versionName 与仓库 tag。 */
internal data class LauncherVersion(val major: Int, val minor: Int, val patch: Int) :
    Comparable<LauncherVersion> {

    override fun compareTo(other: LauncherVersion): Int {
        val majorOrder = major.compareTo(other.major)
        if (majorOrder != 0) return majorOrder
        val minorOrder = minor.compareTo(other.minor)
        return if (minorOrder != 0) minorOrder else patch.compareTo(other.patch)
    }

    override fun toString(): String = "v$major.$minor.$patch"

    companion object {
        private val VERSION_PATTERN = Regex("([0-9]+)[.]([0-9]+)[.]([0-9]+)")

        fun parse(value: String?): LauncherVersion? {
            val normalized = value?.trim()?.removePrefix("Launcher_Touka_Edition_")
                ?.removePrefix("v") ?: return null
            val match = VERSION_PATTERN.matchEntire(normalized) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: return null
            val patch = match.groupValues[3].toIntOrNull() ?: return null
            return LauncherVersion(major, minor, patch)
        }
    }
}
