package com.shabinder.common.providers.youtube

import com.shabinder.common.models.AudioQuality
import com.shabinder.common.models.SpotiFlyerException
import com.shabinder.common.models.dispatcherIO
import com.shabinder.common.utils.globalJson
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

private fun findYtDlpBinary(): String {
    val candidates = listOf("yt-dlp", "/usr/local/bin/yt-dlp", "/usr/bin/yt-dlp")
    return candidates.firstOrNull { candidate ->
        candidate == "yt-dlp" || File(candidate).canExecute()
    } ?: "yt-dlp"
}

private suspend fun runYtDlp(vararg args: String): String = withContext(dispatcherIO) {
    val command = listOf(findYtDlpBinary()) + args
    val process = ProcessBuilder(command)
        .redirectErrorStream(false)
        .start()
    val stdout = process.inputStream.bufferedReader().readText()
    val stderr = process.errorStream.bufferedReader().readText()
    val exitCode = process.waitFor()
    if (exitCode != 0) {
        throw SpotiFlyerException.DownloadLinkFetchFailed(
            "yt-dlp failed (exit $exitCode): ${stderr.lineSequence().firstOrNull().orEmpty()}"
        )
    }
    stdout
}

internal actual suspend fun extractYoutubeAudioUrl(videoId: String): Pair<String, AudioQuality> {
    val output = runYtDlp(
        "--no-warnings",
        "-f",
        "bestaudio[ext=m4a]/bestaudio",
        "--print",
        "%(abr)s",
        "-g",
        "https://www.youtube.com/watch?v=$videoId"
    )
    val lines = output.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val url = lines.lastOrNull { it.startsWith("http") }
        ?: throw SpotiFlyerException.DownloadLinkFetchFailed("No stream URL returned for $videoId")
    val abr = lines.firstOrNull()?.toDoubleOrNull() ?: 128.0
    val quality = if (abr >= 160.0) AudioQuality.KBPS192 else AudioQuality.KBPS128
    return url to quality
}

internal actual suspend fun extractYoutubeVideo(videoId: String): ExtractedYoutubeVideo {
    val jsonText = runYtDlp(
        "--no-warnings",
        "--dump-single-json",
        "--skip-download",
        "https://www.youtube.com/watch?v=$videoId"
    )
    val obj = globalJson.parseToJsonElement(jsonText).jsonObject
    val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "N/A"
    val author = obj["uploader"]?.jsonPrimitive?.contentOrNull
        ?: obj["channel"]?.jsonPrimitive?.contentOrNull
        ?: "N/A"
    val duration = obj["duration"]?.jsonPrimitive?.intOrNull ?: 0
    return ExtractedYoutubeVideo(
        videoId = videoId,
        title = title,
        author = author,
        durationSec = duration
    )
}

internal actual suspend fun extractYoutubePlaylist(playlistId: String): ExtractedYoutubePlaylist {
    val jsonText = runYtDlp(
        "--no-warnings",
        "--flat-playlist",
        "--dump-single-json",
        "https://www.youtube.com/playlist?list=$playlistId"
    )
    val obj = globalJson.parseToJsonElement(jsonText).jsonObject
    val playlistTitle = obj["title"]?.jsonPrimitive?.contentOrNull ?: "YouTube Playlist"
    val entries = obj["entries"]?.jsonArray.orEmpty().mapNotNull { entry ->
        val item = entry.jsonObject
        val id = item["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        ExtractedYoutubeVideo(
            videoId = id,
            title = item["title"]?.jsonPrimitive?.contentOrNull ?: "N/A",
            author = item["uploader"]?.jsonPrimitive?.contentOrNull
                ?: item["channel"]?.jsonPrimitive?.contentOrNull
                ?: "N/A",
            durationSec = item["duration"]?.jsonPrimitive?.intOrNull ?: 0
        )
    }
    return ExtractedYoutubePlaylist(title = playlistTitle, videos = entries)
}
