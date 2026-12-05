package com.aerodeck.platform

import java.io.File

actual class PlatformStorage : KeyValueStorage {
    private val baseDir: File by lazy {
        val os = System.getProperty("os.name").lowercase()
        val root =
            when {
                os.contains("win") -> {
                    val appData = System.getenv("APPDATA")
                    if (!appData.isNullOrBlank()) File(appData) else File(System.getProperty("user.home"))
                }
                os.contains("mac") -> File(System.getProperty("user.home"), "Library/Application Support")
                else -> {
                    val xdg = System.getenv("XDG_CONFIG_HOME")
                    if (!xdg.isNullOrBlank()) File(xdg) else File(System.getProperty("user.home"), ".config")
                }
            }
        File(root, "AeroDeck").apply { mkdirs() }
    }

    actual override fun readText(fileName: String): String? {
        val file = File(baseDir, fileName)
        return if (file.exists() && file.isFile) {
            runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
        } else {
            null
        }
    }

    actual override fun writeText(
        fileName: String,
        content: String,
    ) {
        baseDir.mkdirs()
        File(baseDir, fileName).writeText(content, Charsets.UTF_8)
    }

    actual override fun delete(fileName: String) {
        val file = File(baseDir, fileName)
        if (file.exists()) {
            file.delete()
        }
    }
}
