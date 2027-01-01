package dev.velkipo.bezeltv.helper.data.logging

/**
 * Immutable diagnostic error codes shared between BezelTV Helper UI feedback, local `.txt` logs,
 * and `bezeltv.app` (`/report` attachment detection and `/track` `error_code` field).
 *
 * Contract:
 * - Strict ASCII uppercase format: `^ERR-[A-Z]{2,8}-\d{2}$`.
 * - Never translate or reuse a published code.
 * - `ERR-DEMO-01` is reserved exclusively for documentation examples.
 * - Disjoint from `BezelTV` launcher codes so shared `/report` tracking stays unambiguous.
 * - Always append as secondary context after the clear human message.
 */
object ErrorCodes {

    const val FORMAT_REGEX_PATTERN = "^ERR-[A-Z]{2,8}-\\d{2}$"
    private const val RESERVED_DEMO_CODE = "ERR-DEMO-01"

    /** Installed BezelTV package signature does not match the official SHA-256 certificate. */
    const val BEZELTV_SIGNATURE_MISMATCH = "ERR-HLP-01"

    /** ADB accessibility self-repair failed (missing `WRITE_SECURE_SETTINGS` or write error). */
    const val ADB_REPAIR_FAILED = "ERR-HLP-02"

    /** Failed to open Accessibility Settings, BezelTV App Info, or the official website URL. */
    const val SYSTEM_OPEN_FAILED = "ERR-HLP-03"

    /** Failed to save or launch sharing for the Helper Developer mode `.txt` log. */
    const val LOG_EXPORT_FAILED = "ERR-HLP-04"

    val ALL: List<String> = listOf(
        BEZELTV_SIGNATURE_MISMATCH,
        ADB_REPAIR_FAILED,
        SYSTEM_OPEN_FAILED,
        LOG_EXPORT_FAILED
    )

    internal val FORMAT_REGEX = Regex(FORMAT_REGEX_PATTERN)

    /**
     * Appends [code] in parentheses after a localized human-readable [message],
     * keeping the code untranslated and idempotent.
     */
    fun formatWithCode(message: String, code: String): String {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return "($code)"
        return if (trimmed.endsWith("($code)")) trimmed else "$trimmed ($code)"
    }

    internal fun isReservedDemoCode(code: String): Boolean = code == RESERVED_DEMO_CODE
}
