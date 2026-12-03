plugins {
    id("com.android.library")
}
android {
    namespace = "net.cybercoretech.rewind.pages"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig { minSdk = 30 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    api(project(":core:model"))
    api(project(":core:apps"))
}
