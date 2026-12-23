package com.shabinder.common.providers.youtube

import com.shabinder.common.models.AudioQuality

data class ExtractedYoutubeVideo(
    val videoId: String,
    val title: String,
    val author: String,
    val durationSec: Int,
)

data class ExtractedYoutubePlaylist(
    val title: String,
    val videos: List<ExtractedYoutubeVideo>,
)

internal expect suspend fun extractYoutubeAudioUrl(videoId: String): Pair<String, AudioQuality>

internal expect suspend fun extractYoutubeVideo(videoId: String): ExtractedYoutubeVideo

internal expect suspend fun extractYoutubePlaylist(playlistId: String): ExtractedYoutubePlaylist
