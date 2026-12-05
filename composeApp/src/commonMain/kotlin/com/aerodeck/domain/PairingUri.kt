package com.aerodeck.domain

/**
 * Parsed connection parameters extracted from an `aerodeck://connect` QR or deep-link URI.
 */
data class PairingPayload(
    val host: String,
    val port: Int,
    val pin: String,
    val hostName: String? = null,
)

/**
 * Builds and parses `aerodeck://connect?host=...&port=...&pin=...&name=...` pairing URIs
 * across all KMP targets without platform URI dependencies.
 */
object PairingUri {
    private const val PREFIX = "aerodeck://connect?"

    /**
     * Encodes [payload] into a canonical `aerodeck://connect?...` string.
     */
    fun build(payload: PairingPayload): String {
        val params =
            buildList {
                add("host=${percentEncode(payload.host.trim())}")
                add("port=${payload.port}")
                add("pin=${percentEncode(payload.pin.trim())}")
                val name = payload.hostName?.trim().orEmpty()
                if (name.isNotEmpty()) {
                    add("name=${percentEncode(name)}")
                }
            }
        return PREFIX + params.joinToString("&")
    }

    /**
     * Parses a raw deep-link or QR string into [PairingPayload], or returns `null` if invalid.
     */
    fun parse(raw: String): PairingPayload? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith(PREFIX, ignoreCase = true)) return null
        val query = trimmed.substring(PREFIX.length)
        if (query.isBlank()) return null

        val map = mutableMapOf<String, String>()
        query.split('&').forEach { pair ->
            val eqIdx = pair.indexOf('=')
            if (eqIdx > 0) {
                val key = pair.substring(0, eqIdx).lowercase()
                val value = percentDecode(pair.substring(eqIdx + 1))
                map[key] = value
            }
        }

        val host = map["host"]?.trim().orEmpty()
        val port = map["port"]?.toIntOrNull() ?: return null
        val pin = map["pin"]?.trim().orEmpty()
        if (host.isEmpty()) return null
        if (DeckValidator.validatePort(port) !is ValidationResult.Valid) return null
        if (DeckValidator.validatePin(pin) !is ValidationResult.Valid) return null

        return PairingPayload(
            host = host,
            port = port,
            pin = pin,
            hostName = map["name"]?.takeIf { it.isNotBlank() },
        )
    }

    private fun percentEncode(value: String): String {
        val bytes = value.encodeToByteArray()
        val sb = StringBuilder(bytes.size)
        for (b in bytes) {
            val code = b.toInt() and 0xFF
            val isSafe =
                (code in 'a'.code..'z'.code) ||
                    (code in 'A'.code..'Z'.code) ||
                    (code in '0'.code..'9'.code) ||
                    code == '-'.code ||
                    code == '_'.code ||
                    code == '.'.code ||
                    code == '~'.code
            if (isSafe) {
                sb.append(code.toChar())
            } else {
                sb.append('%')
                val hex = code.toString(16).uppercase().padStart(2, '0')
                sb.append(hex)
            }
        }
        return sb.toString()
    }

    private fun percentDecode(value: String): String {
        val out = ArrayList<Byte>(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '%' && i + 2 < value.length) {
                val parsed = value.substring(i + 1, i + 3).toIntOrNull(16)
                if (parsed != null) {
                    out.add(parsed.toByte())
                    i += 3
                    continue
                }
            }
            if (ch == '+') {
                out.add(' '.code.toByte())
            } else {
                val utf8 = ch.toString().encodeToByteArray()
                utf8.forEach { out.add(it) }
            }
            i++
        }
        return out.toByteArray().decodeToString()
    }
}
