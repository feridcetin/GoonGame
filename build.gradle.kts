plugins {
    alias(libs.plugins.androidApplication) apply false
    // Kotlin plugin'lerinin hepsi aynı sürümde olmalı: 2.0.0
    alias(libs.plugins.kotlinSerialization)   apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.10" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28"
    alias(libs.plugins.jetbrainsKotlinAndroid) apply false // KSP uyumlu sürümü
}