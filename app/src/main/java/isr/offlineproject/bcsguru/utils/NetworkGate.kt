package isr.offlineproject.bcsguru.utils

/**
 * Developer network kill switch.
 *
 * When enabled (Settings → Developer Options → Network kill switch) every
 * in-app network path is blocked so the app goes fully offline: HTTP/API calls
 * return empty results, remote images are skipped, and WebViews refuse to load
 * pages or sub-resources. The flag lives in [isr.offlineproject.bcsguru.model.UserSettings]
 * and is mirrored into this object by the ViewModel whenever settings load or
 * change, so the data/service layers can check it without a ViewModel reference.
 *
 * External links that hand off to the browser app (ACTION_VIEW intents) can't
 * be blocked from inside the app — those are out of scope.
 */
object NetworkGate {
    @Volatile
    var killSwitchEnabled: Boolean = false

    /** True when the network kill switch is ON — no network calls allowed. */
    fun isBlocked(): Boolean = killSwitchEnabled

    /**
     * Empty HTTP response used to answer WebView requests while the kill
     * switch is on — blocks pages AND every sub-resource (images, CSS, JS).
     */
    fun blockedResponse(): android.webkit.WebResourceResponse =
        android.webkit.WebResourceResponse(
            "text/plain", "UTF-8",
            java.io.ByteArrayInputStream(ByteArray(0))
        )
}
