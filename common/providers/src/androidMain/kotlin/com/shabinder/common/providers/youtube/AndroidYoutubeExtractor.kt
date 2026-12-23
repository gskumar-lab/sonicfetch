package com.shabinder.common.providers.youtube

import com.shabinder.common.core_components.utils.createHttpClient
import com.shabinder.common.models.AudioQuality
import com.shabinder.common.models.SpotiFlyerException
import com.shabinder.common.models.dispatcherIO
import io.ktor.client.request.headers
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpMethod
import io.ktor.util.toMap
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

private object KtorNewPipeDownloader : Downloader() {
    private val client by lazy { createHttpClient() }

    override fun execute(request: Request): Response = runBlocking {
        val response = client.request(request.url()) {
            method = HttpMethod.parse(request.httpMethod())
            headers {
                request.headers().forEach { (key, values) ->
                    values.forEach { value -> append(key, value) }
                }
            }
            request.dataToSend()?.let { setBody(it) }
        }
        val body = response.bodyAsText()
        Response(
            response.status.value,
            response.status.description,
            response.headers.toMap(),
            body,
            response.call.request.url.toString()
        )
    }
}

@Volatile
private var newPipeInitialized = false

private fun ensureNewPipeInitialized() {
    if (!newPipeInitialized) {
        synchronized(KtorNewPipeDownloader) {
            if (!newPipeInitialized) {
                NewPipe.init(KtorNewPipeDownloader)
                newPipeInitialized = true
            }
        }
    }
}

internal actual suspend fun extractYoutubeAudioUrl(videoId: String): Pair<String, AudioQuality> =
    withContext(dispatcherIO) {
        ensureNewPipeInitialized()
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
        val streams = info.audioStreams
        val m4a = streams
            .filter { it.format == MediaFormat.M4A }
            .maxByOrNull { it.averageBitrate }
            ?: streams.maxByOrNull { it.averageBitrate }
            ?: throw SpotiFlyerException.DownloadLinkFetchFailed("No audio stream found for $videoId")

        val url = m4a.content
        if (url.isNullOrBlank()) {
            throw SpotiFlyerException.DownloadLinkFetchFailed("Empty audio stream URL for $videoId")
        }
        val quality = if (m4a.averageBitrate >= 160) AudioQuality.KBPS192 else AudioQuality.KBPS128
        url to quality
    }

internal actual suspend fun extractYoutubeVideo(videoId: String): ExtractedYoutubeVideo =
    withContext(dispatcherIO) {
        ensureNewPipeInitialized()
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
        ExtractedYoutubeVideo(
            videoId = videoId,
            title = info.name ?: "N/A",
            author = info.uploaderName ?: "N/A",
            durationSec = info.duration.toInt()
        )
    }

internal actual suspend fun extractYoutubePlaylist(playlistId: String): ExtractedYoutubePlaylist =
    withContext(dispatcherIO) {
        ensureNewPipeInitialized()
        val info = PlaylistInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/playlist?list=$playlistId")
        val videos = info.relatedItems.filterIsInstance<StreamInfoItem>().map { item ->
            val id = item.url.substringAfter("v=").substringBefore("&")
            ExtractedYoutubeVideo(
                videoId = id,
                title = item.name ?: "N/A",
                author = item.uploaderName ?: "N/A",
                durationSec = item.duration.toInt()
            )
        }
        ExtractedYoutubePlaylist(
            title = info.name ?: "YouTube Playlist",
            videos = videos
        )
    }
