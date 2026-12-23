package com.shabinder.common.core_components.analytics

import android.app.Activity
import org.koin.dsl.bind
import org.koin.dsl.module

internal class AndroidAnalyticsManager(
    @Suppress("UNUSED_PARAMETER") private val mainActivity: Activity
) : AnalyticsManager {
    override fun init() {}
    override fun onStart() {}
    override fun onStop() {}
    override fun giveConsent() {}
    override fun isTracking(): Boolean = false
    override fun revokeConsent() {}
    override fun sendView(name: String, extras: MutableMap<String, Any>) {}
    override fun sendEvent(eventName: String, extras: MutableMap<String, Any>) {}
    override fun sendCrashReport(error: Throwable, extras: MutableMap<String, Any>) {}
}

internal actual fun analyticsModule() = module {
    factory { (mainActivity: Activity) ->
        AndroidAnalyticsManager(mainActivity)
    } bind AnalyticsManager::class
}
