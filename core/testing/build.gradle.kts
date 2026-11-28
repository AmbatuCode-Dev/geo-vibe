import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.android.lint)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        // Compile against the Java 17 API even when Gradle runs on a newer JDK. Otherwise calls
        // such as removeFirst() bind to JDK 21 methods that crash on Android below API 35.
        freeCompilerArgs.add("-Xjdk-release=17")
    }
}

dependencies {
    implementation(projects.core.model)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
