package com.financas.app.domain.model

data class AppSettingsBackup(
    val userName: String = "",
    val defaultCurrency: String = "EUR (€)",
    val monthlyCycleDay: Int = 1,
    val themeMode: String = "SYSTEM",
    val appDesign: String = "",
    val appLanguage: String = "EN",
    val biometricsEnabled: Boolean = false,
    val notificationCaptureEnabled: Boolean = true,
    val customContextTags: List<String> = emptyList(),
    val visitedCountries: List<String>? = null,
    val profilePhotoBase64: String? = null
)
