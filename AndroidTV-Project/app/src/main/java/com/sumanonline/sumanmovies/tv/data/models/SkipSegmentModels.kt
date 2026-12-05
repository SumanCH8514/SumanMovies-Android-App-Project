package com.sumanonline.sumanmovies.tv.data.models

enum class MediaSegmentType {
    INTRO,
    RECAP,
    CREDITS,
    PREVIEW
}

data class MediaSegment(
    val type: MediaSegmentType,
    val startMs: Long,
    val endMs: Long?,
    val isEstimated: Boolean = false
) {
    fun contains(positionMs: Long): Boolean {
        val end = endMs ?: Long.MAX_VALUE
        return positionMs in startMs until end
    }

    fun targetPosition(durationMs: Long): Long {
        val maxTarget = if (durationMs > 1000L) (durationMs - 1000L).coerceAtLeast(0L) else Long.MAX_VALUE
        return when {
            endMs != null && endMs > startMs -> (endMs + 200L).coerceAtMost(maxTarget)
            type == MediaSegmentType.CREDITS && durationMs > 0L -> (durationMs - 1000L).coerceAtLeast(0L)
            else -> (startMs + 30_000L).coerceAtMost(maxTarget)
        }
    }

    val actionLabel: String
        get() = when (type) {
            MediaSegmentType.INTRO -> "Skip Intro"
            MediaSegmentType.RECAP -> "Skip Recap"
            MediaSegmentType.CREDITS -> "Skip Credits"
            MediaSegmentType.PREVIEW -> "Skip Preview"
        }
}
