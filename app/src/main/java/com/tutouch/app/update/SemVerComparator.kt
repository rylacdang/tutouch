package com.tutouch.app.update

/**
 * Pure-Kotlin Semantic Version comparator supporting leading "v" prefixes,
 * multi-digit components (e.g. 2.10.0 > 2.2.0), optional prerelease tags,
 * and build metadata (+build).
 */
object SemVerComparator {

    data class ParsedVersion(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preRelease: String? = null,
    ) : Comparable<ParsedVersion> {
        override fun compareTo(other: ParsedVersion): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            if (patch != other.patch) return patch.compareTo(other.patch)

            return when {
                preRelease == null && other.preRelease == null -> 0
                preRelease == null -> 1 // Stable release beats prerelease of same version
                other.preRelease == null -> -1
                else -> comparePreRelease(preRelease, other.preRelease)
            }
        }
    }

    fun parse(raw: String?): ParsedVersion? {
        val cleaned = raw
            ?.trim()
            ?.removePrefix("v")
            ?.removePrefix("V")
            ?.substringBefore('+')
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null

        val dashIndex = cleaned.indexOf('-')
        val corePart = if (dashIndex >= 0) cleaned.substring(0, dashIndex) else cleaned
        val preReleasePart = if (dashIndex >= 0) {
            cleaned.substring(dashIndex + 1).takeIf { it.isNotBlank() }
        } else {
            null
        }

        val segments = corePart.split('.')
        if (segments.isEmpty() || segments.size > 3) return null

        val major = segments[0].toIntOrNull()?.takeIf { it >= 0 } ?: return null
        val minor = segments.getOrNull(1)?.let { it.toIntOrNull()?.takeIf { v -> v >= 0 } ?: return null } ?: 0
        val patch = segments.getOrNull(2)?.let { it.toIntOrNull()?.takeIf { v -> v >= 0 } ?: return null } ?: 0

        return ParsedVersion(
            major = major,
            minor = minor,
            patch = patch,
            preRelease = preReleasePart,
        )
    }

    fun isNewerVersion(remoteTag: String?, currentVersion: String?): Boolean {
        val remote = parse(remoteTag) ?: return false
        val current = parse(currentVersion) ?: return false
        return remote > current
    }

    fun formatTag(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("v", ignoreCase = true)) {
            "v${trimmed.substring(1)}"
        } else {
            "v$trimmed"
        }
    }

    private fun comparePreRelease(a: String, b: String): Int {
        val aParts = a.split('.')
        val bParts = b.split('.')
        val count = maxOf(aParts.size, bParts.size)
        for (i in 0 until count) {
            val left = aParts.getOrNull(i) ?: return -1
            val right = bParts.getOrNull(i) ?: return 1
            if (left == right) continue
            val leftNum = left.toIntOrNull()
            val rightNum = right.toIntOrNull()
            return when {
                leftNum != null && rightNum != null -> leftNum.compareTo(rightNum)
                leftNum != null -> -1 // Numeric identifiers have lower precedence per SemVer 2.0
                rightNum != null -> 1
                else -> left.compareTo(right)
            }
        }
        return 0
    }
}
