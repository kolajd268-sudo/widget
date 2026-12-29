plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "ru.school.schedulewidget"
    compileSdk = 35
    defaultConfig {
        applicationId = "ru.school.schedulewidget"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
