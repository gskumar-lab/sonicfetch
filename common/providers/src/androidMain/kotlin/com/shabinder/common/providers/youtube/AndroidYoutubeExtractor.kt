package com.shabinder.common.providers.youtube

import com.shabinder.common.models.AudioQuality
import com.shabinder.common.models.SpotiFlyerException

internal actual suspend fun extractYoutubeAudioUrl(videoId: String): Pair<String, AudioQuality> {
    throw SpotiFlyerException.DownloadLinkFetchFailed("YouTube extraction on Android requires NewPipeExtractor integration ($videoId)")
}

internal actual suspend fun extractYoutubeVideo(videoId: String): ExtractedYoutubeVideo {
    throw SpotiFlyerException.FeatureNotImplementedYet()
}

internal actual suspend fun extractYoutubePlaylist(playlistId: String): ExtractedYoutubePlaylist {
    throw SpotiFlyerException.FeatureNotImplementedYet()
}
