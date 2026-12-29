import java.security.KeyStore
import java.security.MessageDigest
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.detekt)
    alias(libs.plugins.baselineprofile)
}

// Release signing: keystore.properties in local/ (the gitignored folder for
// everything kept out of the repo; the project root also works) with
// storeFile, storePassword, keyAlias and keyPassword. Every tester APK, GitHub
// release and Play upload must carry this one key, or installs can't update.
// Without the file, release builds come out unsigned.
val keystoreProperties = Properties().apply {
    listOf("local/keystore.properties", "keystore.properties")
        .map(rootProject::file)
        .firstOrNull { it.exists() }
        ?.inputStream()?.use(::load)
}

// Nebula: the SHA-256 of the release key's certificate. Google Play has the app's
// name registered to this key, and an APK with another can't update Nebula.
val releaseKeySha256 = rootProject.file("nebula/release-key.sha256").readText().trim()

/** The SHA-256 of the certificate that the key in keystore.properties signs with. */
fun signingKeySha256(): String {
    val file = rootProject.file(keystoreProperties.getProperty("storeFile"))
    val store = KeyStore.getInstance(file, keystoreProperties.getProperty("storePassword").toCharArray())
    val alias = keystoreProperties.getProperty("keyAlias")
    val certificate = store.getCertificate(alias) ?: throw GradleException("$file has no key named $alias")
    return MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString("") { "%02x".format(it) }
}

// Nebula's own version, written out whole for F-Droid: nebula/release.properties.
val nebulaRelease = Properties().apply {
    rootProject.file("nebula/release.properties").inputStream().use(::load)
}

// Nebula: -PnebulaDev=2 makes the second test build towards the release that
// nebula/release.properties names (0.5.0-dev.2). Without it, as F-Droid builds,
// the build is that public release. The versionCode is the file's either way.
// -PnebulaCanary=1 makes a canary the same way (0.5.0-canary.1): a test build
// for the few who ask for it, published apart from the others.
fun testBuildNumber(property: String): Int? = providers.gradleProperty(property).orNull?.let {
    requireNotNull(it.toIntOrNull()?.takeIf { build -> build > 0 }) {
        "-P$property takes the test build's number, 1 or up, not '$it'"
    }
}
val nebulaDev = testBuildNumber("nebulaDev")
val nebulaCanary = testBuildNumber("nebulaCanary")
require(nebulaDev == null || nebulaCanary == null) { "a build is -PnebulaDev or -PnebulaCanary, not both" }

// What a test build adds to the release's name; null for a public release.
val nebulaTestBuild: String? = nebulaDev?.let { "dev.$it" } ?: nebulaCanary?.let { "canary.$it" }

// Nebula: -PnebulaNotes=<folder>, for a test build: what it changed since the
// last public release, as since-<that version>.txt, shown as its What's new in
// place of the release's own (ReleaseNotes).
val nebulaNotes = providers.gradleProperty("nebulaNotes").orNull?.also {
    require(nebulaTestBuild != null) { "-PnebulaNotes is for a test build: it takes -PnebulaDev or -PnebulaCanary too" }
    require(rootProject.file(it).isDirectory) { "-PnebulaNotes takes the folder with the notes, not '$it'" }
}

android {
    namespace = "com.jwlei.nebula"
    compileSdk = 37

    defaultConfig {
        // Nebula: its own app beside the official Supernova. The code has the
        // same name (docs/MAINTAINING.md, "The code's name").
        applicationId = "com.jwlei.nebula"
        minSdk = 28
        targetSdk = 36
        versionCode = 38
        versionName = "v0.4.0"
        // For app/src/androidTest (SmokeTest): read its warning before
        // running it on a phone in use.
        testInstrumentationRunner = "com.jwlei.nebula.LauncherTestRunner"

        // Nebula: its own version, over upstream's two lines above. Those stay
        // as upstream writes them: they record the Supernova version last merged,
        // which .github/scripts/upstream-release.sh reads, and a merge moves them
        // by itself as long as nothing of Nebula's stands next to them.
        val releaseName: String = nebulaRelease.getProperty("versionName")
        // A plain counter: each published build has the next number, test builds
        // and public releases alike, whatever its name (docs/MAINTAINING.md).
        val code = nebulaRelease.getProperty("versionCode").toInt()
        // Never under a release already out, nor a test build level with one.
        // Each public release leaves its notes as <versionCode>.txt.
        val shippedCode = rootProject.file("fastlane/metadata/android/en-US/changelogs").list().orEmpty()
            .mapNotNull { it.removeSuffix(".txt").toIntOrNull() }.filter { it >= 100 }.maxOrNull() ?: 0
        require(if (nebulaTestBuild == null) code >= shippedCode else code > shippedCode) {
            "nebula/release.properties: versionCode $code is not above $shippedCode, which a public release has " +
                "already. Every published build takes the next number (\"Releasing\" in docs/MAINTAINING.md)"
        }
        versionCode = code
        versionName = if (nebulaTestBuild == null) releaseName else "$releaseName-$nebulaTestBuild"
    }

    signingConfigs {
        if (!keystoreProperties.isEmpty) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // A separate app beside the release one, so the dev build and the
        // APK testers get can sit on one phone. The namespace (and so every
        // class name and the settings alias) is com.jwlei.nebula in both.
        debug {
            applicationIdSuffix = ".debug"
            // English (XA) and Arabic (XB): made-up languages that show text
            // left out of the translations, and text cut off once longer.
            isPseudoLocalesEnabled = true
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        viewBinding = true
    }

    // The app's language can be picked in Android's settings (13 and later),
    // from the languages in res. A new values-xx folder is all it takes; the
    // language of res/values is named in res/resources.properties.
    androidResources {
        generateLocaleConfig = true
        // Nebula: libraries ship text in some 85 languages. Keep only those
        // the app is translated to (its values-<language> folders).
        val translated = file("src/main/res").list().orEmpty().mapNotNull {
            Regex("values-([a-z]{2,3}(-r[A-Z]{2})?)").matchEntire(it)?.groupValues?.get(1)
        }
        localeFilters += translated.sorted()
    }

    // Settings > Language (AppLanguage) can switch to any language the app
    // ships, so a Play bundle must keep them all in every install rather
    // than only the phone's.
    bundle {
        language {
            enableSplit = false
        }
    }

    // No Google-encrypted dependency report in the APK signing block: F-Droid's
    // scanner rejects it, and it breaks reproducible-build verification.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    // Ship DataStore's prebuilt native library exactly as it comes in the AAR.
    // AGP strips it only where an NDK is installed, so without this a build on
    // a dev machine differs from F-Droid's NDK-less build and the reproducible
    // build check fails.
    packaging {
        jniLibs {
            keepDebugSymbols += "**/libdatastore_shared_counter.so"
        }
    }

    // Nebula: that library only serves DataStore shared between processes,
    // which the app does not use, and R8 removes every class that loads it.
    // Left out, the APK has no native code (70 KB less).
    packaging {
        jniLibs {
            excludes += "**/libdatastore_shared_counter.so"
        }
    }

    lint {
        // Everything lint found on 2026-09-24 is parked in the baseline; anything
        // new fails the build. Regenerate by deleting the file and running lintDebug.
        baseline = file("lint-baseline.xml")
        warningsAsErrors = true
        abortOnError = true
        // "A newer version is available" isn't a defect in this code, and with
        // warningsAsErrors every upstream release would break the build.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
        // Text not translated yet shows in English, so new text can land
        // before its translations (TRANSLATING.md). What breaks a translation
        // (one whose English is gone, a wrong placeholder) still fails.
        disable += "MissingTranslation"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // AGP 9's built-in Kotlin: the compiler is the plugin's own, and its
    // options live under android {} rather than in a kotlin {} block.
    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

}

// Settings > About > What's new shows the release notes the store listing
// carries, so they ship in the app as assets (<versionCode>.txt each).
androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addStaticSourceDirectory(
            rootProject.file("fastlane/metadata/android/en-US/changelogs").path
        )
        nebulaNotes?.let { variant.sources.assets?.addStaticSourceDirectory(rootProject.file(it).path) }
    }
}

// Nebula: files only tools read (Kotlin's reflection tables, the libraries'
// version stamps for Android Studio's inspectors, the coroutine debugger's
// probe) stay out of the release APK. Debug builds keep them.
androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.packaging.resources.excludes.addAll(
            "**/*.kotlin_builtins", "META-INF/*.version", "DebugProbesKt.bin"
        )
    }
}

// Nebula: one dex file. The start-up layout splits the code in two files,
// which repeats their string and id tables (350 KB) for a profile that names
// none of Nebula's own classes. The baseline profile itself still ships.
baselineProfile {
    dexLayoutOptimization = false
}

// Gradle uninstalls the app after connected tests, which wipes a launcher's
// home screen. They run only on CI's throwaway emulator, which passes
// nebulaDisposable; on a phone, install both APKs and use `am instrument`.
val disposableDevice = providers
    .gradleProperty("android.testInstrumentationRunnerArguments.nebulaDisposable")
    .orNull == "true"
tasks.matching { it.name.startsWith("connected") && it.name.endsWith("AndroidTest") }.configureEach {
    doFirst {
        if (!disposableDevice) {
            throw GradleException(
                "Connected tests uninstall the app afterwards. On a phone, install the APKs and run " +
                    "am instrument; on a throwaway emulator pass " +
                    "-Pandroid.testInstrumentationRunnerArguments.nebulaDisposable=true"
            )
        }
    }
}

// Unit tests bring detekt along, so a change that passes its tests can't
// skip the static checks CI runs.
tasks.matching { it.name == "testDebugUnitTest" }.configureEach { finalizedBy("detekt") }

// Nebula: nothing is signed for release with any key but Nebula's, an APK or a
// bundle for Google Play. Without a keystore (GitHub, F-Droid) both come out unsigned.
tasks.matching { it.name == "packageRelease" || it.name == "signReleaseBundle" }.configureEach {
    doFirst {
        if (keystoreProperties.isEmpty) return@doFirst
        val found = signingKeySha256()
        if (found != releaseKeySha256) {
            throw GradleException("keystore.properties has the key $found, not Nebula's release key $releaseKeySha256")
        }
    }
}

// Release APKs carry the git revision, which AGP can't read in a git worktree
// (.git is a file there): the APK then differs from F-Droid's build of the tag.
val inGitWorktree = rootProject.file(".git").isFile
tasks.matching { it.name == "packageRelease" || it.name == "packageReleaseBundle" }.configureEach {
    doFirst {
        if (inGitWorktree) throw GradleException("Build release APKs from a normal clone, not a git worktree")
    }
}

detekt {
    // Static analysis alongside lint: the default rule set, with everything it
    // found on 2026-09-24 parked in the baseline so only new findings fail.
    // Refresh with :app:detektBaseline.
    buildUponDefaultConfig = true
    baseline = file("detekt-baseline.xml")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)
    implementation(libs.viewpager2)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.coordinatorlayout)
    implementation(libs.androidx.gridlayout)
    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)

    // Installs the baseline profile on devices that take one (API 28+), so a
    // fresh install runs pre-compiled code for the start-up path the
    // :baselineprofile module recorded.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    // Debug builds only: watches for leaked activities, views and view models.
    debugImplementation(libs.leakcanary)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlin.reflect)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.uiautomator)
}
