import com.android.build.api.variant.HostTestBuilder
import java.security.MessageDigest
import java.util.HexFormat
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

val localProps =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }
val admobAppId = localProps.getProperty("admob.app.id", "")
val admobBannerUnitId = localProps.getProperty("admob.banner.unit.id", "")

android {
    namespace = "com.jewan.zipkr"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    val releaseApplicationId =
        providers.gradleProperty("zipkr.applicationId").orElse("com.inkcat.zipkr").get()

    // 키스토어 정보는 keystore.properties에서 읽는다 (gitignore 처리됨).
    // 파일이 없거나 storeFile이 비면 release signing이 비활성화된다 — release 빌드 실패 유도.
    val keystoreProps =
        Properties().apply {
            val file = rootProject.file("keystore.properties")
            if (file.exists()) load(file.inputStream())
        }

    signingConfigs {
        create("release") {
            val storeFilePath = keystoreProps.getProperty("storeFile", "")
            if (storeFilePath.isNotBlank()) {
                storeFile = file(storeFilePath)
                storePassword = keystoreProps.getProperty("storePassword", "")
                keyAlias = keystoreProps.getProperty("keyAlias", "")
                keyPassword = keystoreProps.getProperty("keyPassword", "")
            } else {
                println("⚠ keystore.properties가 없거나 storeFile이 비었다 — release 빌드는 서명 실패한다.")
            }
        }
    }

    defaultConfig {
        applicationId = releaseApplicationId
        minSdk = 24
        targetSdk = 37
        versionCode = 7
        versionName = "1.0.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }

        val jusoKey = localProps.getProperty("juso.api.key", "")
        buildConfigField("String", "JUSO_API_KEY", "\"$jusoKey\"")

        // 카카오 키 두 개. REST = geocoding (Authorization header), JS = WebView 카카오맵 (HTML appkey).
        // 둘 다 같은 dev console 앱 등록에서 발급 (Web 플랫폼 등록 + 도메인 https://localhost 추가 필요).
        val kakaoRestKey = localProps.getProperty("kakao.rest.api.key", "")
        buildConfigField("String", "KAKAO_REST_API_KEY", "\"$kakaoRestKey\"")
        val kakaoJsKey = localProps.getProperty("kakao.js.api.key", "")
        buildConfigField("String", "KAKAO_JS_KEY", "\"$kakaoJsKey\"")
        if (kakaoRestKey.isBlank() || kakaoJsKey.isBlank()) {
            println("⚠ kakao.rest.api.key / kakao.js.api.key가 local.properties에 없다. 상세 시트 지도가 동작하지 않는다.")
        }
        buildConfigField("Boolean", "SHOW_ADS", "true")
        buildConfigField("Boolean", "STORE_SCREENSHOTS", "false")
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            val screenshots = providers.gradleProperty("zipkr.storeScreenshots").orNull.toBoolean()
            val showAds = !screenshots && (providers.gradleProperty("zipkr.showAds").orNull ?: "true").toBoolean()
            buildConfigField("Boolean", "STORE_SCREENSHOTS", screenshots.toString())
            buildConfigField("Boolean", "SHOW_ADS", showAds.toString())
            // Google sample app and anchored adaptive banner, including on developer devices.
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")

            manifestPlaceholders["admobAppId"] = admobAppId
            buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"$admobBannerUnitId\"")
        }
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("ko", "en")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        // AndroidX ships these two libraries already stripped on every ABI.
        jniLibs.keepDebugSymbols += setOf("**/libandroidx.graphics.path.so", "**/libdatastore_shared_counter.so")
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

androidComponents {
    beforeVariants(selector().withBuildType("release")) {
        it.hostTests.getValue(HostTestBuilder.UNIT_TEST_TYPE).enable = true
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

val detektCli = configurations.create("detektCli")

dependencies {
    detektCli(libs.detekt.cli)

    // AndroidX core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.splashscreen)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.hilt.lifecycle.viewmodel.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    // Hilt 2.61 ships an older metadata reader than Kotlin 2.5 requires.
    constraints { add("ksp", libs.kotlin.metadata) }

    // Persistence — DataStore Preferences (검색 히스토리·즐겨찾기 영속)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)

    // Network
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)

    // Logging
    implementation(libs.timber)
    debugImplementation(libs.leakcanary)

    // Ads
    implementation(libs.play.services.ads)

    // Test
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

// Keep debug and IDE sync usable without local release IDs.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        for (key in listOf("juso.api.key", "kakao.rest.api.key", "kakao.js.api.key")) {
            check(!localProps.getProperty(key).isNullOrBlank()) { "Release requires $key in local.properties" }
        }
        // Pin the Play-linked app and its banner together. A publisher can own several apps.
        val pair = "$admobAppId\n$admobBannerUnitId".toByteArray()
        val digest = MessageDigest.getInstance("SHA-256").digest(pair)
        check(HexFormat.of().formatHex(digest) == "e1e53645591aa13bc60c131ebbb28e02e1e8a9510f6ccfc599b39fc5c1926cba") {
            "Release requires the ZIPKR Play app and its search banner in local.properties"
        }
    }
}

// The 1.x plugin uses deprecated Gradle APIs. Run the same stable analyzer directly.
val detekt =
    tasks.register<JavaExec>("detekt") {
        group = "verification"
        classpath = detektCli
        mainClass.set("io.gitlab.arturbosch.detekt.cli.Main")
        val config = rootProject.file("detekt.yml")
        val reports = layout.buildDirectory.get().dir("reports/detekt")
        inputs.files(fileTree("src") { include("**/*.kt", "**/*.kts") }, config)
        outputs.dir(reports)
        args("--input", "src", "--config", config, "--build-upon-default-config", "--auto-correct")
        for (type in listOf("html", "xml", "txt", "sarif", "md")) {
            args("--report", "$type:${reports.file("detekt.$type")}")
        }
    }

tasks.named("check") { dependsOn(detekt) }

ktlint {
    version.set("1.3.1")
    android.set(true)
    ignoreFailures.set(false)
    reporters {
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.HTML)
    }
}

// ErrorStringsDistinctTest 는 strings.xml 을 런타임에 직접 읽는다. Gradle 은 그 파일을
// 테스트 입력으로 알지 못해, 리소스만 고치면 테스트를 UP-TO-DATE 로 건너뛴다.
// 실제로 2026-08-07 검증 중 중복을 주입해도 BUILD SUCCESSFUL 이 나왔다 (--rerun-tasks 로만 잡힘).
// 입력을 명시해 리소스 변경 시 반드시 재실행되게 한다.
tasks.withType<Test>().configureEach {
    // Load MockK's existing agent before startup. Its bootstrap additions prevent class sharing.
    jvmArgumentProviders.add(
        CommandLineArgumentProvider {
            val agent = classpath.first { it.name.startsWith("byte-buddy-agent-") && it.extension == "jar" }
            listOf("-javaagent:$agent", "-Xshare:off")
        },
    )
    inputs
        .files(fileTree("src/main/res") { include("**/strings.xml") })
        .withPropertyName("stringResources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
