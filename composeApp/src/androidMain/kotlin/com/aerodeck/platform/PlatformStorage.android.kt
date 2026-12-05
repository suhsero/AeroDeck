package com.aerodeck.platform

import java.io.File

actual class PlatformStorage : KeyValueStorage {
    private val baseDir: File by lazy {
        File(AndroidPlatformContext.appContext.filesDir, "aerodeck").apply { mkdirs() }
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
