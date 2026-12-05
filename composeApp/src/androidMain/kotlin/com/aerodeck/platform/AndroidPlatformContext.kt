package com.aerodeck.platform

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Holds the application [Context] and incoming deep-link pairing URI state for Android actuals.
 */
object AndroidPlatformContext {
    lateinit var appContext: Context
        private set

    val pendingPairingUri: MutableStateFlow<String?> = MutableStateFlow(null)

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    fun onDeepLinkUri(uriString: String?) {
        if (!uriString.isNullOrBlank()) {
            pendingPairingUri.value = uriString
        }
    }
}
