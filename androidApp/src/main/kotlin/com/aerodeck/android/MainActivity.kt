package com.aerodeck.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import com.aerodeck.AeroDeckApp
import com.aerodeck.platform.AndroidPlatformContext

/**
 * Android entry activity initializing platform context, edge-to-edge Liquid Glass insets,
 * and `aerodeck://connect` deep-link handling.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidPlatformContext.initialize(applicationContext)
        AndroidPlatformContext.onDeepLinkUri(intent?.dataString)
        enableEdgeToEdge()
        setContent {
            AeroDeckApp(
                modifier = Modifier.safeDrawingPadding(),
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AndroidPlatformContext.onDeepLinkUri(intent.dataString)
    }
}
