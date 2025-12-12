package com.example.swipedeletegallery.data

import com.example.swipedeletegallery.data.model.MediaKind

data class MediaFilter(
    val kinds: Set<MediaKind> = setOf(MediaKind.Image, MediaKind.Video),
)
