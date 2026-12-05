package com.aerodeck

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/**
 * Desktop JVM entry point for AeroDeck (Host Server, Secondary Client, and Judge Split Mode).
 */
fun main() =
    application {
        val windowState = rememberWindowState(width = 1160.dp, height = 760.dp)
        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "AeroDeck — Wireless Macro Deck & Telemetry",
        ) {
            AeroDeckApp()
        }
    }
