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

@file:Suppress("MayBeConstant", "SpellCheckingInspection", "UnstableApiUsage")

import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.artifacts.dsl.DependencyHandler
import org.gradle.kotlin.dsl.accessors.runtime.addDependencyTo
import org.gradle.kotlin.dsl.getByType

object Versions {
    // App's Version (To be bumped at each update)
    const val versionName = "4.0.0"

    const val versionCode = 33

    // Android
    const val minSdkVersion = 21
    const val compileSdkVersion = 34
    const val targetSdkVersion = 34
}

object HostOS {
    // Host OS Properties
    private val hostOs = System.getProperty("os.name")
    val isMingwX64 = hostOs.startsWith("Windows", true)
    val isMac = hostOs.startsWith("Mac", true)
    val isLinux = hostOs.startsWith("Linux", true)
}

val Project.Deps: VersionCatalog get() = project.extensions.getByType<VersionCatalogsExtension>().named("deps")

val VersionCatalog.ktorBundle get() = findBundle("ktor").get()
val VersionCatalog.statelyBundle get() = findBundle("stately").get()
val VersionCatalog.androidXLifecycleBundle get() = findBundle("androidx-lifecycle").get()
val VersionCatalog.androidXCommonBundle get() = findBundle("androidx-common").get()
val VersionCatalog.kotlinTestBundle get() = findBundle("kotlin-test").get()
val VersionCatalog.sqldelightBundle get() = findBundle("sqldelight").get()
val VersionCatalog.mviKotlinBundle get() = findBundle("mviKotlin").get()
val VersionCatalog.essentyBundle get() = findBundle("essenty").get()
val VersionCatalog.koinAndroidBundle get() = findBundle("koin-android").get()
val VersionCatalog.kotlinJSWrappers get() = findBundle("kotlin-js-wrappers").get()

val VersionCatalog.kotlinJunitTest get() = findLibrary("kotlin-kotlinTestJunit").get()
val VersionCatalog.kotlinJSTest get() = findLibrary("kotlin-kotlinTestJs").get()
val VersionCatalog.kermit get() = findLibrary("kermit").get()
val VersionCatalog.decompose get() = findLibrary("decompose-dep").get()
val VersionCatalog.decomposeComposeExt get() = findLibrary("decompose-extensions-compose").get()
val VersionCatalog.jaffree get() = findLibrary("jaffree").get()

val VersionCatalog.ktlintGradle get() = findLibrary("ktlint-gradle").get()
val VersionCatalog.androidGradle get() = findLibrary("androidx-gradle-plugin").get()
val VersionCatalog.mosaicGradle get() = findLibrary("mosaic-gradle").get()
val VersionCatalog.kotlinComposeGradle get() = findLibrary("kotlin-compose-gradle").get()
val VersionCatalog.kotlinGradle get() = findLibrary("kotlin-kotlinGradlePlugin").get()
val VersionCatalog.i18n4kGradle get() = findLibrary("i18n4k-gradle-plugin").get()
val VersionCatalog.sqlDelightGradle get() = findLibrary("sqldelight-gradle-plugin").get()
val VersionCatalog.kotlinSerializationPlugin get() = findLibrary("kotlin-serialization").get()

val VersionCatalog.koinCore get() = findLibrary("koin-core").get()
val VersionCatalog.kotlinCoroutines get() = findLibrary("kotlin-coroutines").get()
val VersionCatalog.kotlinxSerialization get() = findLibrary("kotlinx-serialization-json").get()
val VersionCatalog.ktorClientIOS get() = findLibrary("ktor-client-ios").get()
val VersionCatalog.ktorClientAndroid get() = findLibrary("ktor-client-android").get()
val VersionCatalog.ktorClientAndroidOkHttp get() = findLibrary("ktor-client-okhttp").get()
val VersionCatalog.ktorClientApache get() = findLibrary("ktor-client-apache").get()
val VersionCatalog.ktorClientJS get() = findLibrary("ktor-client-js").get()
val VersionCatalog.ktorClientCIO get() = findLibrary("ktor-client-cio").get()
val VersionCatalog.slf4j get() = findLibrary("slf4j-simple").get()

val VersionCatalog.sqlDelightJDBC get() = findLibrary("sqlite-jdbc-driver").get()
val VersionCatalog.sqlDelightNative get() = findLibrary("sqldelight-native-driver").get()
val VersionCatalog.sqlDelightAndroid get() = findLibrary("sqldelight-android-driver").get()
val VersionCatalog.sqlDelightDriver get() = findLibrary("sqldelight-driver").get()
