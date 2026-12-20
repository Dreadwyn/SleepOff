package com.example.sleepoff

import android.content.Context

/**
 * Модуль рекламы Яндекс РСЯ (RuStore + GetApps).
 * Без подключённого SDK реклама не отображается — заглушки не мешают модерации.
 */
class AdManager(context: Context) {

    interface AdSdkHook {
        fun loadBanner(unitId: String)
        fun showInterstitial(unitId: String)
    }

    var sdkHook: AdSdkHook? = null
    private val prefs = context.getSharedPreferences("sleepoff_ads", Context.MODE_PRIVATE)

    fun getBannerUnitId(): String =
        prefs.getString("banner_id", "demo-banner-yandex") ?: "demo-banner-yandex"

    fun getInterstitialUnitId(): String =
        prefs.getString("interstitial_id", "demo-interstitial-yandex") ?: "demo-interstitial-yandex"

    fun saveUnitIds(bannerId: String, interstitialId: String) {
        prefs.edit()
            .putString("banner_id", bannerId.trim().ifEmpty { "demo-banner-yandex" })
            .putString("interstitial_id", interstitialId.trim().ifEmpty { "demo-interstitial-yandex" })
            .apply()
    }

    fun shouldShowAds(isPro: Boolean): Boolean = !isPro && sdkHook != null

    fun showInterstitial(isPro: Boolean) {
        if (!shouldShowAds(isPro)) return
        sdkHook?.showInterstitial(getInterstitialUnitId())
    }
}
