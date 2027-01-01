package dev.velkipo.bezeltv.helper.data.logging

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Deterministic, irreversible per-export anonymizer for Helper Developer diagnostic logs.
 * Preserves BezelTV and system/OEM platform identifiers needed for bug triage while
 * tokenizing third-party app packages, custom labels, paths, IPs, MACs, and emails.
 */
object HelperLogAnonymizer {

    private val PRESERVED_EXACT_PACKAGES = setOf(
        "dev.velkipo.bezeltv",
        "dev.velkipo.bezeltv.debug",
        "dev.velkipo.bezeltv.screenshots",
        "dev.velkipo.bezeltv.helper",
        "dev.velkipo.bezeltv.helper.debug",
        "dev.velkipo.bezeltv.helper.screenshots",
        "android",
        "com.android.systemui"
    )

    private val PRESERVED_PREFIXES = listOf(
        "dev.velkipo.bezeltv.",
        "android.",
        "androidx.",
        "com.android.",
        "com.google.android.",
        "com.amazon.",
        "com.droidlogic.",
        "com.vewd.",
        "com.mitv.",
        "com.sony.",
        "com.tcl.",
        "com.hisense.",
        "com.mediatek.",
        "com.amlogic.",
        "com.realtek.",
        "java.",
        "javax.",
        "kotlin.",
        "kotlinx.",
        "dalvik."
    )

    private val PACKAGE_REGEX = Regex("(?<![A-Za-z0-9_.])[a-z][a-z0-9_]*(?:\\.[a-z0-9_]+)+(?![A-Za-z0-9_])")
    private val IPV4_REGEX = Regex("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b")
    private val MAC_REGEX = Regex("\\b(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}\\b")
    private val EMAIL_REGEX = Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b")
    private val FILE_PATH_REGEX = Regex("/(?:data|storage|mnt|sdcard)/[^\\s,;)\\]]+")
    private val LABEL_ASSIGN_REGEX = Regex("(label=)([^,;\\)\\]\\n]+)")
    private val DEV_NAME_REGEX = Regex("(devName=)(.+?)(?=\\s+vid=0x)")

    fun anonymize(rawLog: String, saltBytes: ByteArray = randomSalt()): String {
        val packageTokens = HashMap<String, String>()
        val pathTokens = HashMap<String, String>()
        val labelTokens = HashMap<String, String>()

        fun tokenFor(cache: MutableMap<String, String>, prefix: String, value: String): String {
            return cache.getOrPut(value) {
                val digest = MessageDigest.getInstance("SHA-256").apply {
                    update(saltBytes)
                    update(prefix.toByteArray(Charsets.UTF_8))
                    update(value.toByteArray(Charsets.UTF_8))
                }.digest()
                val shortHex = digest.take(3).joinToString("") { "%02x".format(it) }
                "${prefix}_$shortHex"
            }
        }

        val header = "[PRIVACY MODE: ANONYMOUS EXPORT - packages, custom labels, paths and network IDs redacted]\n"
        val body = rawLog.lineSequence().joinToString("\n") { line ->
            var out = EMAIL_REGEX.replace(line, "<email>")
            out = MAC_REGEX.replace(out, "<mac>")
            out = IPV4_REGEX.replace(out, "<ip>")
            out = FILE_PATH_REGEX.replace(out) { m ->
                tokenFor(pathTokens, "path", m.value)
            }
            out = LABEL_ASSIGN_REGEX.replace(out) { m ->
                val prefix = m.groupValues[1]
                val rawVal = m.groupValues[2].trim()
                "$prefix${tokenFor(labelTokens, "lbl", rawVal)}"
            }
            out = DEV_NAME_REGEX.replace(out) { m ->
                val prefix = m.groupValues[1]
                val rawVal = m.groupValues[2].trim()
                "$prefix${tokenFor(labelTokens, "dev", rawVal)}"
            }
            out = PACKAGE_REGEX.replace(out) { m ->
                val candidate = m.value
                if (shouldPreservePackage(candidate)) {
                    candidate
                } else {
                    tokenFor(packageTokens, "app", candidate)
                }
            }
            out
        }
        return header + body
    }

    private fun shouldPreservePackage(candidate: String): Boolean {
        if (candidate == "bezeltv.app" || candidate == "velkipo.dev") return true
        if (candidate.endsWith(".txt") || candidate.endsWith(".xml") || candidate.endsWith(".json")) return true
        if (candidate in PRESERVED_EXACT_PACKAGES) return true
        return PRESERVED_PREFIXES.any { candidate.startsWith(it) }
    }

    private fun randomSalt(): ByteArray = ByteArray(16).apply {
        SecureRandom().nextBytes(this)
    }
}
