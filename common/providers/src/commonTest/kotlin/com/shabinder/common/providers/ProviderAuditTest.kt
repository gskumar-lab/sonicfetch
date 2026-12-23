package com.shabinder.common.providers

import com.shabinder.common.models.Actions
import com.shabinder.common.models.AudioQuality
import com.shabinder.common.models.TrackDetails
import com.shabinder.common.models.soundcloud.resolvemodel.SoundCloudResolveResponseBase
import com.shabinder.common.models.spotify.Source
import com.shabinder.common.providers.gaana.requests.GaanaRequests
import com.shabinder.common.providers.placeholders.FileManagerPlaceholder
import com.shabinder.common.providers.placeholders.PreferenceManagerPlaceholder
import com.shabinder.common.providers.saavn.requests.JioSaavnRequests
import com.shabinder.common.providers.sound_cloud.requests.SoundCloudRequests
import com.shabinder.common.providers.spotify.SpotifyProvider
import com.shabinder.common.providers.spotify.token_store.TokenStore
import com.shabinder.common.providers.utils.CommonUtils
import io.github.shabinder.runBlocking
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

class ProviderAuditTest {

    @BeforeTest
    fun setup() {
        PreferenceManagerPlaceholder
        val base = Actions.instance
        Actions.instance = object : Actions by base {
            override val isInternetAvailable: Boolean = true
        }
    }

    @Test
    fun auditProviders() = runBlocking {
        val sp = SpotifyProvider(
            tokenStore = TokenStore(FileManagerPlaceholder, CommonUtils.logger),
            logger = CommonUtils.logger,
            fileManager = FileManagerPlaceholder
        )
        val spRes = sp.query("https://open.spotify.com/track/58f4twRnbZOOVUhMUpplJ4").component1()
        assertTrue(spRes != null && spRes.trackList.isNotEmpty(), "Spotify track query failed")

        val ytMusicRes = CommonUtils.youtubeMusic.findSongDownloadURLYT(
            TrackDetails(
                title = "Believer",
                artists = listOf("Imagine Dragons"),
                durationSec = 204,
                albumArtPath = "",
                albumArtURL = "",
                source = Source.Spotify,
                outputFilePath = ""
            )
        ).component1()
        assertTrue(ytMusicRes != null && ytMusicRes.first.startsWith("http"), "YouTube Music match/extract failed")

        val ytLink = CommonUtils.youtubeProvider.fetchVideoM4aLink("7wtfhZwyrcc")
        assertTrue(ytLink.first.startsWith("http"), "YouTube provider extract failed")

        val saavn = object : JioSaavnRequests {
            override val httpClient = CommonUtils.httpClient
            override val logger = CommonUtils.logger
        }
        val saavnRes = saavn.findBestSongDownloadURL("Believer", listOf("Imagine Dragons"), AudioQuality.KBPS320).component1()
        assertTrue(saavnRes != null && saavnRes.first.startsWith("http"), "JioSaavn failed")

        val gaana = object : GaanaRequests {
            override val httpClient = CommonUtils.httpClient
        }
        // Verify Gaana deserialization handles nullable tracks cleanly without crashing
        gaana.getGaanaSong(seokey = "pachtaoge")

        val sc = object : SoundCloudRequests {
            override val httpClient = CommonUtils.httpClient
        }
        val scRes = sc.fetchResult("https://soundcloud.com/mightyj-1/sets/morning-chillout")
        assertTrue(
            scRes is SoundCloudResolveResponseBase.SoundCloudResolveResponsePlaylist && scRes.tracks.isNotEmpty(),
            "SoundCloud playlist resolve failed"
        )
    }
}
