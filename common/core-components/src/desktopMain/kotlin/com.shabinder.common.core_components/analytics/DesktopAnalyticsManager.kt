package com.shabinder.common.core_components.analytics

import com.shabinder.common.core_components.file_manager.FileManager
import org.koin.dsl.bind
import org.koin.dsl.module

internal class DesktopAnalyticsManager(
    @Suppress("UNUSED_PARAMETER") private val fileManager: FileManager
) : AnalyticsManager {
    override fun init() {}
    override fun giveConsent() {}
    override fun isTracking(): Boolean = false
    override fun revokeConsent() {}
    override fun sendView(name: String, extras: MutableMap<String, Any>) {}
    override fun sendEvent(eventName: String, extras: MutableMap<String, Any>) {}
    override fun sendCrashReport(error: Throwable, extras: MutableMap<String, Any>) {}
    override fun onStart() {}
    override fun onStop() {}
}

actual fun analyticsModule() = module {
    single { DesktopAnalyticsManager(get()) } bind AnalyticsManager::class
}
