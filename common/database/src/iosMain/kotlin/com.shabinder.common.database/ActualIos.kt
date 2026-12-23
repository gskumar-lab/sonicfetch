package com.shabinder.common.database

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.platformLogWriter
import com.shabinder.database.Database
import org.koin.dsl.module

@Suppress("RedundantNullableReturnType")
actual fun databaseModule() = module {
    single {
        val driver = NativeSqliteDriver(Database.Schema, "Database.db")
        SpotiFlyerDatabase(Database(driver))
    }
}

actual fun getLogger(): LogWriter = platformLogWriter()
