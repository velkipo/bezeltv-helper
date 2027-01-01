package dev.velkipo.bezeltv.helper.security

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import dev.velkipo.bezeltv.helper.BuildConfig
import java.security.MessageDigest

/**
 * Trust status of the companion BezelTV application verified via SHA-256 certificate digest.
 */
enum class TrustedAppStatus {
    VERIFIED,
    NOT_INSTALLED,
    SIGNATURE_MISMATCH
}

/**
 * Verifies installed packages and IPC callers against BezelTV's official signing certificate.
 */
object TrustedAppVerifier {

    const val BEZELTV_PACKAGE = "dev.velkipo.bezeltv"
    const val BEZELTV_DEBUG_PACKAGE = "dev.velkipo.bezeltv.debug"
    const val BEZELTV_SCREENSHOTS_PACKAGE = "dev.velkipo.bezeltv.screenshots"

    /** Public SHA-256 certificate digest of official BezelTV release builds. */
    const val BEZELTV_RELEASE_SHA256 =
        "94465B7D90CAE1D45BBBFFF8590C56E6BFBE735E87CBEAEAA8A55C6C6F21B08C"

    /** Public SHA-256 certificate digest of BezelTV builds re-signed by Amazon Appstore. */
    const val BEZELTV_AMAZON_APPSTORE_SHA256 =
        "D9BFC3F3628C1B6C25BE26B6C4EDCD4D3E350560F3AF4AFDD6686D0AA6F53408"

    /** Public SHA-256 certificate digest of official BezelTV Helper release builds. */
    const val HELPER_RELEASE_SHA256 =
        "A4634520C5780172E12C2F7EF4342C54451DC1F39E9B04DC196537E1D29E8BAE"

    /** Allowlist of official BezelTV release SHA-256 certificates (add future store certs here). */
    val TRUSTED_BEZELTV_RELEASE_SHA256: Set<String> = setOf(
        BEZELTV_RELEASE_SHA256,
        BEZELTV_AMAZON_APPSTORE_SHA256
    )

    fun normalizeDigest(hex: String): String =
        hex.replace(":", "").replace(" ", "").trim().uppercase()

    fun sha256Hex(certBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        return digest.joinToString(separator = "") { byte -> "%02X".format(byte) }
    }

    fun isDigestMatching(actualHex: String?, expectedHex: String): Boolean {
        if (actualHex.isNullOrBlank()) return false
        return normalizeDigest(actualHex) == normalizeDigest(expectedHex)
    }

    fun isDigestTrusted(
        actualHex: String?,
        allowedDigests: Set<String> = TRUSTED_BEZELTV_RELEASE_SHA256
    ): Boolean {
        if (actualHex.isNullOrBlank()) return false
        val normalizedActual = normalizeDigest(actualHex)
        return allowedDigests.any { normalizeDigest(it) == normalizedActual }
    }

    fun isAnyDigestTrusted(
        actualDigests: Iterable<String>,
        allowedDigests: Set<String> = TRUSTED_BEZELTV_RELEASE_SHA256
    ): Boolean = actualDigests.any { isDigestTrusted(it, allowedDigests) }

    fun resolveTargetPackage(context: Context): String {
        return when (BuildConfig.BUILD_TYPE) {
            "screenshots" -> BEZELTV_SCREENSHOTS_PACKAGE
            "debug" -> if (isPackageInstalled(context, BEZELTV_DEBUG_PACKAGE)) {
                BEZELTV_DEBUG_PACKAGE
            } else {
                BEZELTV_PACKAGE
            }
            else -> BEZELTV_PACKAGE
        }
    }

    fun checkBezelTvStatus(context: Context): TrustedAppStatus {
        val pkg = resolveTargetPackage(context)
        val info = getPackageSigningInfo(context, pkg) ?: return TrustedAppStatus.NOT_INSTALLED
        val digests = extractSha256Digests(info)
        return if (isTrustedDigestsForPackage(pkg, digests)) {
            TrustedAppStatus.VERIFIED
        } else {
            TrustedAppStatus.SIGNATURE_MISMATCH
        }
    }

    fun isTrustedCaller(context: Context, callingPackage: String?): Boolean {
        if (callingPackage.isNullOrBlank()) return false
        if (callingPackage == context.packageName) return true

        val allowed = when (BuildConfig.BUILD_TYPE) {
            "screenshots" -> callingPackage == BEZELTV_SCREENSHOTS_PACKAGE
            "debug" -> callingPackage == BEZELTV_DEBUG_PACKAGE || callingPackage == BEZELTV_PACKAGE
            else -> callingPackage == BEZELTV_PACKAGE
        }
        if (!allowed) return false

        val info = getPackageSigningInfo(context, callingPackage) ?: return false
        return isTrustedDigestsForPackage(callingPackage, extractSha256Digests(info))
    }

    private fun isTrustedDigestsForPackage(packageName: String, digests: List<String>): Boolean {
        val allowDevSignature =
            (BuildConfig.BUILD_TYPE == "screenshots" && packageName == BEZELTV_SCREENSHOTS_PACKAGE) ||
                (BuildConfig.BUILD_TYPE == "debug" && packageName == BEZELTV_DEBUG_PACKAGE)
        return if (allowDevSignature) {
            digests.isNotEmpty()
        } else {
            isAnyDigestTrusted(digests)
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageSigningInfo(context: Context, packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val flags = PackageManager.GET_SIGNING_CERTIFICATES.toLong()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(flags)
                    )
                } else {
                    context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                }
            } else {
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSha256Digests(packageInfo: PackageInfo): List<String> {
        val signatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = packageInfo.signingInfo ?: return emptyList()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            packageInfo.signatures ?: emptyArray()
        }
        return signatures.map { sha256Hex(it.toByteArray()) }
    }
}
