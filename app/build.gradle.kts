import java.time.Duration
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

// Surum: ad elle (gradle.properties), kod her CI derlemesinde GITHUB_RUN_NUMBER ile artar.
val appVersionName: String = providers.gradleProperty("kimlikiz.versionName").get()
val appVersionCode: Int = providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toIntOrNull() ?: 1

// Debug paketi release ile ayni telefonda yan yana kurulabilsin diye ek alir (varsayilan ".debug").
val debugIdSuffix: String = providers.gradleProperty("kimlikiz.debugSuffix").getOrElse(".debug")
val debugAppName: String = providers.gradleProperty("kimlikiz.debugName").getOrElse("Kimlik & İz Deneme")

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.kimlikiz.vktmpr"
    minSdk = 24
    targetSdk = 36
    versionCode = appVersionCode
    versionName = appVersionName

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      // Anahtar dosyasi yoksa APK imzasiz uretilir; anahtar hicbir zaman depoya yazilmaz.
      signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile?.exists() == true }
    }
    debug {
      applicationIdSuffix = debugIdSuffix
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all {
        // Takilan bir test CI'yi suresiz bekletmesin; gunlukte hangi testin calistigi gorunsun.
        it.timeout.set(Duration.ofMinutes(15))
        // Veritabani ve WorkManager tekil nesneleri siniflar arasinda tasinmasin
        it.setForkEvery(1)
        it.maxParallelForks = 2
        it.testLogging { events("started", "failed") }
        it.systemProperty(
          "robolectric.dependency.repo.url",
          "https://maven-central.storage-download.googleapis.com/maven2"
        )
      }
    }
  }
  lint {
    // Hata duzeyindeki her lint bulgusu derlemeyi durdurur.
    abortOnError = true
    textReport = true
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Room sema gecmisi: her surumun JSON'u app/schemas altinda saklanir, sonraki migration'lar buna gore denetlenir.
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

/** Paket adina bagli kaynaklari (uygulama adi, kisayollar) her derleme turu icin uretir. */
@CacheableTask
abstract class GenerateAppIdentityResources : DefaultTask() {
  @get:Input abstract val applicationId: Property<String>

  @get:Input abstract val appName: Property<String>

  @get:InputFile
  @get:PathSensitive(PathSensitivity.NONE)
  abstract val shortcutsTemplate: RegularFileProperty

  @get:OutputDirectory abstract val outputDir: DirectoryProperty

  @TaskAction
  fun generate() {
    val root = outputDir.get().asFile
    val escapedName = appName.get().replace("&", "&amp;").replace("<", "&lt;")
    root.resolve("values").apply { mkdirs() }.resolve("app_identity.xml").writeText(
      "<resources>\n    <string name=\"app_name\">$escapedName</string>\n</resources>\n"
    )
    root.resolve("xml").apply { mkdirs() }.resolve("shortcuts.xml").writeText(
      shortcutsTemplate.get().asFile.readText().replace("@APPLICATION_ID@", applicationId.get())
    )
  }
}

androidComponents {
  onVariants { variant ->
    val taskName = "generate${variant.name.replaceFirstChar { it.uppercase() }}AppIdentityResources"
    val identityTask = tasks.register<GenerateAppIdentityResources>(taskName) {
      applicationId.set(variant.applicationId)
      appName.set(if (variant.buildType == "debug") debugAppName else "Kimlik & İz")
      shortcutsTemplate.set(layout.projectDirectory.file("templates/shortcuts.xml"))
    }
    variant.sources.res?.addGeneratedSourceDirectory(identityTask, GenerateAppIdentityResources::outputDir)
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.androidx.biometric)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
