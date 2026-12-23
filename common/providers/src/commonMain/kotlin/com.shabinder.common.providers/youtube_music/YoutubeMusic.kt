/*
 *  * Copyright (c)  2021  Shabinder Singh
 *  * This program is free software: you can redistribute it and/or modify
 *  * it under the terms of the GNU General Public License as published by
 *  * the Free Software Foundation, either version 3 of the License, or
 *  * (at your option) any later version.
 *  *
 *  * This program is distributed in the hope that it will be useful,
 *  * but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  * GNU General Public License for more details.
 *  *
 *  *  You should have received a copy of the GNU General Public License
 *  *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.shabinder.common.providers.youtube_music

import co.touchlab.kermit.Logger as Kermit
import com.shabinder.common.core_components.file_manager.FileManager
import com.shabinder.common.models.AudioFormat
import com.shabinder.common.models.AudioQuality
import com.shabinder.common.models.SpotiFlyerException
import com.shabinder.common.models.TrackDetails
import com.shabinder.common.models.YoutubeTrack
import com.shabinder.common.models.corsApi
import com.shabinder.common.models.event.coroutines.SuspendableEvent
import com.shabinder.common.models.event.coroutines.flatMap
import com.shabinder.common.models.event.coroutines.flatMapError
import com.shabinder.common.models.event.coroutines.map
import com.shabinder.common.models.event.coroutines.onFailure
import com.shabinder.common.providers.youtube.YoutubeProvider
import com.shabinder.common.providers.youtube_to_mp3.requests.YoutubeMp3
import com.shabinder.common.utils.appendPadded
import io.github.shabinder.fuzzywuzzy.diffutils.FuzzySearch
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.headers
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.collections.set
import kotlin.math.absoluteValue

class YoutubeMusic constructor(
    private val logger: Kermit,
    private val httpClient: HttpClient,
    private val youtubeProvider: YoutubeProvider,
    private val youtubeMp3: YoutubeMp3,
    private val fileManager: FileManager,
) {
    companion object {
        const val apiKey = "AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX30"
        const val tag = "YT Music"
    }

    // Get Downloadable Link
    suspend fun findSongDownloadURLYT(
        trackDetails: TrackDetails,
        preferredQuality: AudioQuality = fileManager.preferenceManager.audioQuality,
        errorReportBuilder: StringBuilder? = null
    ): SuspendableEvent<Triple<String, AudioQuality, AudioFormat>, Throwable> {
        return getYTIDBestMatch(trackDetails).flatMap { videoID ->
            // As YT compress Audio hence there is no benefit of quality for more than 192
            val optimalQuality =
                if ((preferredQuality.kbps.toIntOrNull()
                        ?: 0) > 192
                ) AudioQuality.KBPS192 else preferredQuality
            // 1 Try getting Link from Yt1s
            youtubeMp3.getMp3DownloadLink(videoID, optimalQuality).map {
                Triple(it, optimalQuality, AudioFormat.MP3)
            }.flatMapError {
                errorReportBuilder?.appendPadded(
                    "Yt1sMp3 Failed for $videoID:", it.stackTraceToString()
                )
                // 2 if Yt1s failed , Extract Manually
                errorReportBuilder?.appendPadded("Extracting Manually...")
                SuspendableEvent {
                    youtubeProvider.fetchVideoM4aLink(videoID)
                }.onFailure { throwable ->
                    errorReportBuilder?.appendPadded("YT Manual Extraction Failed!", throwable.stackTraceToString())
                }.map { (URL, quality) ->
                    Triple(URL, quality, AudioFormat.MP4)
                }
            }
        }
    }

    private suspend fun getYTIDBestMatch(
        trackDetails: TrackDetails
    ): SuspendableEvent<String, Throwable> =
        getYTTracks("${trackDetails.title} - ${trackDetails.artists.joinToString(",")}").map { matchList ->
            sortByBestMatch(
                matchList,
                trackName = trackDetails.title,
                trackArtists = trackDetails.artists,
                trackDurationSec = trackDetails.durationSec
            ).also { logger.d(tag = "YT-M Matches:") { it.entries.joinToString("\n") { "${it.key} --- ${it.value}" } } }.keys.firstOrNull()
                ?: throw SpotiFlyerException.NoMatchFound(trackDetails.title)
        }

    private suspend fun getYTTracks(query: String): SuspendableEvent<List<YoutubeTrack>, Throwable> =
        getYoutubeMusicResponse(query).map { youtubeResponseData ->
            val youtubeTracks = mutableListOf<YoutubeTrack>()
            val responseObj = Json.parseToJsonElement(youtubeResponseData)
            // logger.i { "Youtube Music Response Received" }
            val contentBlocks = responseObj.jsonObject["contents"]
                ?.jsonObject?.get("tabbedSearchResultsRenderer")
                ?.jsonObject?.get("tabs")?.jsonArray?.get(0)
                ?.jsonObject?.get("tabRenderer")
                ?.jsonObject?.get("content")
                ?.jsonObject?.get("sectionListRenderer")
                ?.jsonObject?.get("contents")?.jsonArray

            val resultBlocks = mutableListOf<JsonArray>()
            if (contentBlocks != null) {
                for (cBlock in contentBlocks) {
                    /**
                     *Ignore user-suggestion
                     *The 'itemSectionRenderer' field is for user notices (stuff like - 'showing
                     *results for xyz, search for abc instead') we have no use for them, the for
                     *loop below if throw a keyError if we don't ignore them
                     */
                    if (cBlock.jsonObject.containsKey("itemSectionRenderer")) {
                        continue
                    }

                    for (contents in cBlock.jsonObject["musicShelfRenderer"]?.jsonObject?.get("contents")?.jsonArray ?: listOf()) {
                        val renderer = contents.jsonObject["musicResponsiveListItemRenderer"]?.jsonObject ?: continue
                        val flexColumns = renderer["flexColumns"]?.jsonArray ?: continue
                        if (flexColumns.size < 2) continue

                        val title = flexColumns[0].jsonObject["musicResponsiveListItemFlexColumnRenderer"]
                            ?.jsonObject?.get("text")
                            ?.jsonObject?.get("runs")?.jsonArray
                            ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                            ?.joinToString("") ?: continue

                        val subRuns = flexColumns[1].jsonObject["musicResponsiveListItemFlexColumnRenderer"]
                            ?.jsonObject?.get("text")
                            ?.jsonObject?.get("runs")?.jsonArray
                            ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                            ?.filter { it.isNotBlank() && it != " • " }
                            ?: emptyList()

                        val duration = subRuns.lastOrNull { it.split(':').size == 2 && it.replace(":", "").all(Char::isDigit) }
                            ?: continue
                        val artist = subRuns.firstOrNull() ?: ""

                        val videoId = renderer["overlay"]
                            ?.jsonObject?.get("musicItemThumbnailOverlayRenderer")
                            ?.jsonObject?.get("content")
                            ?.jsonObject?.get("musicPlayButtonRenderer")
                            ?.jsonObject?.get("playNavigationEndpoint")
                            ?.jsonObject?.get("watchEndpoint")
                            ?.jsonObject?.get("videoId")
                            ?.jsonPrimitive?.contentOrNull ?: continue

                        youtubeTracks.add(
                            YoutubeTrack(
                                name = title,
                                type = "Song",
                                artist = artist,
                                duration = duration,
                                videoId = videoId
                            )
                        )
                    }
                }
            }
            youtubeTracks
        }

    fun sortByBestMatch(
        ytTracks: List<YoutubeTrack>,
        trackName: String,
        trackArtists: List<String>,
        trackDurationSec: Int,
    ): Map<String, Float> {
        /*
        * "linksWithMatchValue" is map with Youtube VideoID and its rating/match with 100 as Max Value
        **/
        val linksWithMatchValue = mutableMapOf<String, Float>()

        for (result in ytTracks) {

            // LoweCasing Name to match Properly
            // most song results on youtube go by $artist - $songName or artist1/artist2
            var hasCommonWord = false

            val resultName = result.name?.toLowerCase()?.replace("-", " ")?.replace("/", " ") ?: ""
            val trackNameWords = trackName.toLowerCase().split(" ")

            for (nameWord in trackNameWords) {
                if (nameWord.isNotBlank() && FuzzySearch.partialRatio(
                        nameWord,
                        resultName
                    ) > 85
                ) hasCommonWord = true
            }

            // Skip this Result if No Word is Common in Name
            if (!hasCommonWord) {
                logger.d(tag = "YT Api Removing No common Word") { result.toString() }
                continue
            }

            // Find artist match
            // Will Be Using Fuzzy Search Because YT Spelling might be mucked up
            // match  = (no of artist names in result) / (no. of artist names on spotify) * 100
            var artistMatchNumber = 0F

            if (result.type == "Song") {
                for (artist in trackArtists) {
                    if (FuzzySearch.ratio(
                            artist.toLowerCase(),
                            result.artist?.toLowerCase() ?: ""
                        ) > 85
                    )
                        artistMatchNumber++
                }
            } else { // i.e. is a Video
                for (artist in trackArtists) {
                    if (FuzzySearch.partialRatio(
                            artist.toLowerCase(),
                            result.name?.toLowerCase() ?: ""
                        ) > 85
                    )
                        artistMatchNumber++
                }
            }

            if (artistMatchNumber == 0F) {
                logger.d { "YT Api Removing Artist Match 0:   $result" }
                continue
            }

            val artistMatch = (artistMatchNumber / trackArtists.size.toFloat()) * 100F

            // Duration Match
            /*! time match = 100 - (delta(duration)**2 / original duration * 100)
            ! difference in song duration (delta) is usually of the magnitude of a few
            ! seconds, we need to amplify the delta if it is to have any meaningful impact
            ! wen we calculate the avg match value*/
            val difference: Float = result.duration?.split(":")?.get(0)?.toFloat()?.times(60)
                ?.plus(result.duration?.split(":")?.get(1)?.toFloat() ?: 0F)
                ?.minus(trackDurationSec)?.absoluteValue ?: 0F
            val nonMatchValue: Float = ((difference * difference) / trackDurationSec.toFloat())
            val durationMatch: Float = 100 - (nonMatchValue * 100F)

            val avgMatch: Float = (artistMatch + durationMatch) / 2F
            linksWithMatchValue[result.videoId.toString()] = avgMatch
        }
        // logger.d("YT Api Result"){"$trackName - $linksWithMatchValue"}
        return linksWithMatchValue.toList().sortedByDescending { it.second }.toMap().also {
            logger.d(tag = tag) { "Match Found for $trackName - ${!it.isNullOrEmpty()}  ${it.keys.firstOrNull() ?: ""}" }
        }
    }

    private suspend fun getYoutubeMusicResponse(query: String): SuspendableEvent<String, Throwable> =
        SuspendableEvent {
            httpClient.post("${corsApi}https://music.youtube.com/youtubei/v1/search") {
                contentType(ContentType.Application.Json)
                headers {
                    append(HttpHeaders.UserAgent, "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36")
                    append("referer", "https://music.youtube.com/search")
                }
                setBody(
                    buildJsonObject {
                        putJsonObject("context") {
                            putJsonObject("client") {
                                put("clientName", "WEB_REMIX")
                                put("clientVersion", "1.20241118.01.00")
                            }
                        }
                        put("query", query)
                        put("params", "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D")
                    }
                )
            }.bodyAsText()
        }
}
