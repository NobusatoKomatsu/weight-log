plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val buildNumber = (System.getenv("VERSION_CODE") ?: "1").toInt()

// AdMob の ID。配布するビルド（release）は本番、手元で試すビルド（debug）は
// Google が公開しているテスト用 ID（自分の広告を誤ってタップしても規約違反にならない）
val admobAppId = "ca-app-pub-3726905377775362~6932691428"
val admobBannerId = "ca-app-pub-3726905377775362/2191500639"
// 結果の画面（削除が終わったあと）の大きめの広告。AdMob で専用の広告ユニットを作ったら、ここをその ID に変える。
// それまではバナーと同じユニットを使う（バナーのユニットは 300x250 の大きさも出せる）
val admobResultId = admobBannerId
val admobTestAppId = "ca-app-pub-3940256099942544~3347511713"
val admobTestBannerId = "ca-app-pub-3940256099942544/9214589741"

android {
    namespace = "io.github.nobusatokomatsu.appsweep"
    compileSdk = 36

    defaultConfig {
        // ストアでの ID。公式サイト applications.sucks に合わせている（一度公開すると変えられない）
        applicationId = "sucks.applications.sweep"
        minSdk = 28
        targetSdk = 36
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"
    }

    signingConfigs {
        create("release") {
            System.getenv("KEYSTORE_PATH")?.let { path ->
                storeFile = file(path)
                storeType = "pkcs12"
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = "weightlog"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = admobTestAppId
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobTestBannerId\"")
            buildConfigField("String", "ADMOB_RESULT_ID", "\"$admobTestBannerId\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = admobAppId
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobBannerId\"")
            buildConfigField("String", "ADMOB_RESULT_ID", "\"$admobResultId\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.all {
            it.testLogging {
                events("failed")
                exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            }
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    // ヨーロッパなどで、広告の同意を確認する画面を出すための部品
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    // 広告の部品が古い fragment を連れてくるので、新しいものを指定する（削除確認の結果を受け取る仕組みに必要）
    implementation("androidx.fragment:fragment:1.8.5")
    testImplementation("junit:junit:4.13.2")
}
