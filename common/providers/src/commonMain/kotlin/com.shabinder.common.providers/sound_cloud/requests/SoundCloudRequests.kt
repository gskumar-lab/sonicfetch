package com.shabinder.common.providers.sound_cloud.requests

import com.shabinder.common.core_components.utils.getFinalUrl
import com.shabinder.common.models.SpotiFlyerException
import com.shabinder.common.models.soundcloud.resolvemodel.SoundCloudResolveResponseBase
import com.shabinder.common.models.soundcloud.resolvemodel.SoundCloudResolveResponseBase.SoundCloudResolveResponsePlaylist
import com.shabinder.common.models.soundcloud.resolvemodel.SoundCloudResolveResponseBase.SoundCloudResolveResponseTrack
import com.shabinder.common.utils.globalJson
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

interface SoundCloudRequests {

    val httpClient: HttpClient

    suspend fun fetchResult(url: String): SoundCloudResolveResponseBase {
        @Suppress("NAME_SHADOWING")
        var url = url

        // Fetch Full URL if Input is Shortened URL from App
        if (url.contains("soundcloud.app"))
            url = httpClient.getFinalUrl(url)

        return getResponseObj(url).run {
            when (this) {
                is SoundCloudResolveResponseTrack -> {
                    getTrack()
                }
                is SoundCloudResolveResponsePlaylist -> {
                    populatePlaylist()
                }
                else -> throw SpotiFlyerException.FeatureNotImplementedYet()
            }
        }
    }

    @Suppress("NAME_SHADOWING")
    suspend fun SoundCloudResolveResponseTrack.getTrack() = apply {
        val track = populateTrackInfo()

        if (track.policy == "BLOCK")
            throw SpotiFlyerException.GeoLocationBlocked(extraInfo = "Use VPN to access ${track.title}")

        if (!track.streamable)
            throw SpotiFlyerException.LinkInvalid("\nSound Cloud Reports that ${track.title} is not streamable !\n")

        return track
    }

    @Suppress("NAME_SHADOWING")
    suspend fun SoundCloudResolveResponsePlaylist.populatePlaylist(): SoundCloudResolveResponsePlaylist = apply {
        supervisorScope {
            try {
                tracks = tracks.map {
                    async {
                        runCatching {
                            it.populateTrackInfo()
                        }.getOrNull() ?: it
                    }
                }.awaitAll()
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }


    suspend fun resolveClientId(forceRefresh: Boolean = false): String {
        if (!forceRefresh) {
            cachedClientId?.let { return it }
        }
        val html = httpClient.get("https://soundcloud.com").bodyAsText()
        val scriptUrls = Regex("""https://a-v2\.sndcdn\.com/assets/[^"]+\.js""")
            .findAll(html)
            .map { it.value }
            .toList()
            .asReversed()
        val clientIdRegex = Regex("""client_id\s*:\s*"([a-zA-Z0-9]{32})"""")
        for (scriptUrl in scriptUrls) {
            val js = runCatching { httpClient.get(scriptUrl).bodyAsText() }.getOrNull() ?: continue
            val match = clientIdRegex.find(js)?.groupValues?.getOrNull(1)
            if (!match.isNullOrBlank()) {
                cachedClientId = match
                return match
            }
        }
        return CLIENT_ID
    }

    private suspend fun SoundCloudResolveResponseTrack.populateTrackInfo(): SoundCloudResolveResponseTrack {
        if (media.transcodings.isNotEmpty())
            return this

        val infoURL = URLS.TRACK_INFO.buildURL(id)
        val cid = resolveClientId()
        val response = httpClient.get(infoURL) {
            parameter("client_id", cid)
        }
        val data = if (response.status.isSuccess()) {
            response.bodyAsText()
        } else {
            val freshCid = resolveClientId(forceRefresh = true)
            httpClient.get(infoURL) {
                parameter("client_id", freshCid)
            }.bodyAsText()
        }
        return globalJson.decodeFromString(data)
    }

    private suspend fun getResponseObj(url: String, clientID: String? = null): SoundCloudResolveResponseBase {
        val itemURL = URLS.RESOLVE.buildURL(url)
        val activeClientId = clientID ?: resolveClientId()
        val response = httpClient.get(itemURL) {
            parameter("client_id", activeClientId)
        }
        val data = if (response.status.isSuccess()) {
            response.bodyAsText()
        } else {
            val freshCid = resolveClientId(forceRefresh = true)
            httpClient.get(itemURL) {
                parameter("client_id", freshCid)
            }.bodyAsText()
        }
        val resp: SoundCloudResolveResponseBase = globalJson.decodeFromString(SoundCloudSerializer, data)
        val tracksPresent = (resp is SoundCloudResolveResponsePlaylist && resp.tracks.isNotEmpty())

        if (!tracksPresent && activeClientId != ALT_CLIENT_ID && clientID == null) {
            return runCatching { getResponseObj(url, ALT_CLIENT_ID) }.getOrElse { resp }
        }

        return resp
    }

    @Suppress("unused")
    companion object {
        private enum class URLS(val buildURL: (arg: String) -> String) {
            RESOLVE({ "https://api-v2.soundcloud.com/resolve?url=$it" }),
            PLAYLIST_LIKED({ "https://api-v2.soundcloud.com/users/$it/playlists/liked_and_owned?limit=200" }),
            FAVORITES({ "https://api-v2.soundcloud.com/users/$it/track_likes?limit=200" }),
            COMMENTED({ "https://api-v2.soundcloud.com/users/$it/comments" }),
            TRACKS({ "https://api-v2.soundcloud.com/users/$it/tracks?limit=200" }),
            ALL({ "https://api-v2.soundcloud.com/profile/soundcloud:users:$it?limit=200" }),
            TRACK_INFO({ "https://api-v2.soundcloud.com/tracks/$it" }),
            ORIGINAL_DOWNLOAD({ "https://api-v2.soundcloud.com/tracks/$it/download" }),
            USER({ "https://api-v2.soundcloud.com/users/$it" }),
            ME({ "https://api-v2.soundcloud.com/me?oauth_token=$it" }),
        }

        const val CLIENT_ID = "a3e059563d7fd3372b49b37f00a00bcf"
        const val ALT_CLIENT_ID = "2t9loNQH90kzJcsFCODdigxfp325aq4z"
        @kotlin.concurrent.Volatile
        private var cachedClientId: String? = null

        object SoundCloudSerializer :
            JsonContentPolymorphicSerializer<SoundCloudResolveResponseBase>(SoundCloudResolveResponseBase::class) {
            override fun selectDeserializer(element: JsonElement): DeserializationStrategy<out SoundCloudResolveResponseBase> =
                when {
                    "track_count" in element.jsonObject -> SoundCloudResolveResponsePlaylist.serializer()
                    "kind" in element.jsonObject -> {
                        val isTrack =
                            element.jsonObject["kind"]
                                ?.jsonPrimitive?.content.toString()
                                .contains("track", true)
                        when {
                            isTrack || "track_format" in element.jsonObject -> SoundCloudResolveResponseTrack.serializer()
                            else -> SoundCloudResolveResponsePlaylist.serializer()
                        }
                    }
                    else -> SoundCloudResolveResponsePlaylist.serializer()
                }
        }
    }
}

@OptIn(InternalSerializationApi::class)
suspend inline fun <reified T : Any> SoundCloudRequests.doAuthenticatedRequest(url: String): T {
    val clientID = resolveClientId()
    val response = httpClient.get(url) {
        parameter("client_id", clientID)
    }
    if (response.status.isSuccess()) {
        return response.body()
    }
    val refreshedId = resolveClientId(forceRefresh = true)
    return httpClient.get(url) {
        parameter("client_id", refreshedId)
    }.body()
}