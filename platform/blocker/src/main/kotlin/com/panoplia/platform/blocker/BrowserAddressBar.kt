package com.panoplia.platform.blocker

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Lee la dirección que muestra la barra de un navegador conocido (sección 8.4). Depende del
 * diseño de cada navegador y puede dejar de funcionar con una actualización suya (D-058).
 */
internal object BrowserAddressBar {
    /** Paquete del navegador → ids de su barra de direcciones. */
    private val ADDRESS_BAR_IDS: Map<String, List<String>> = mapOf(
        "com.android.chrome" to listOf("com.android.chrome:id/url_bar"),
        "com.chrome.beta" to listOf("com.chrome.beta:id/url_bar"),
        "com.brave.browser" to listOf("com.brave.browser:id/url_bar"),
        "com.microsoft.emmx" to listOf("com.microsoft.emmx:id/url_bar"),
        "com.opera.browser" to listOf("com.opera.browser:id/url_field"),
        "com.sec.android.app.sbrowser" to listOf("com.sec.android.app.sbrowser:id/location_bar_edit_text"),
        "org.mozilla.firefox" to listOf("org.mozilla.firefox:id/mozac_browser_toolbar_url_view"),
        "com.duckduckgo.mobile.android" to listOf("com.duckduckgo.mobile.android:id/omnibarTextInput"),
        // Navegador de prueba de las imágenes AOSP del emulador.
        "org.chromium.webview_shell" to listOf("org.chromium.webview_shell:id/url_field"),
    )

    fun isBrowser(packageName: String): Boolean = packageName in ADDRESS_BAR_IDS

    /** Texto de la barra, o null si no se encuentra o el usuario está escribiendo en ella. */
    fun read(root: AccessibilityNodeInfo?, packageName: String): String? {
        if (root == null) return null
        val ids = ADDRESS_BAR_IDS[packageName] ?: return null
        for (id in ids) {
            val node = root.findAccessibilityNodeInfosByViewId(id).firstOrNull() ?: continue
            if (node.isFocused) return null
            return node.text?.toString()
        }
        return null
    }
}
