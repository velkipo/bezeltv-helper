package dev.velkipo.bezeltv.helper.data.settings

import dev.velkipo.bezeltv.helper.ipc.CompanionUpdateInfoPayload

enum class CompanionUpdateLevel {
    UPDATE_AVAILABLE,
    INCOMPATIBLE
}

data class CompanionUpdateNotice(
    val installedVersionCode: Long,
    val installedVersionName: String,
    val knownVersionCode: Long,
    val knownVersionName: String,
    val minCompatibleVersionCode: Long,
    val bezelVersionName: String,
    val level: CompanionUpdateLevel
)

/**
 * Evaluates companion update metadata pushed by the verified BezelTV launcher.
 * Self-clears automatically as soon as Helper's own version reaches [CompanionUpdateInfoPayload.knownHelperVersionCode].
 */
object HelperCompanionUpdatePolicy {

    fun evaluate(
        installedVersionCode: Long,
        installedVersionName: String?,
        info: CompanionUpdateInfoPayload?
    ): CompanionUpdateNotice? {
        if (info == null || info.knownHelperVersionCode <= 0L) return null
        if (installedVersionCode >= info.knownHelperVersionCode) return null

        val level = if (installedVersionCode < info.minCompatibleHelperVersionCode) {
            CompanionUpdateLevel.INCOMPATIBLE
        } else {
            CompanionUpdateLevel.UPDATE_AVAILABLE
        }
        val normalizedInstalled = installedVersionName?.trim().orEmpty()
            .ifEmpty { installedVersionCode.toString() }
        val normalizedKnown = info.knownHelperVersionName.trim()
            .ifEmpty { info.knownHelperVersionCode.toString() }
        val normalizedBezel = info.bezelVersionName.trim()
            .ifEmpty { info.bezelVersionCode.toString() }

        return CompanionUpdateNotice(
            installedVersionCode = installedVersionCode,
            installedVersionName = normalizedInstalled,
            knownVersionCode = info.knownHelperVersionCode,
            knownVersionName = normalizedKnown,
            minCompatibleVersionCode = info.minCompatibleHelperVersionCode,
            bezelVersionName = normalizedBezel,
            level = level
        )
    }
}
