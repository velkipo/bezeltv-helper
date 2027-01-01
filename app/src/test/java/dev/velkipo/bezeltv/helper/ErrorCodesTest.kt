package dev.velkipo.bezeltv.helper

import dev.velkipo.bezeltv.helper.data.logging.ErrorCodes
import dev.velkipo.bezeltv.helper.data.logging.HelperLogAnonymizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorCodesTest {

    @Test
    fun allCodesMatchContractAndAreUnique() {
        assertTrue(ErrorCodes.ALL.isNotEmpty())
        assertEquals(
            "Duplicate error codes found in ErrorCodes.ALL",
            ErrorCodes.ALL.size,
            ErrorCodes.ALL.toSet().size
        )
        for (code in ErrorCodes.ALL) {
            assertTrue(
                "Invalid error code format: $code",
                ErrorCodes.FORMAT_REGEX.matches(code)
            )
            assertFalse(
                "Reserved example code must not be used in production: $code",
                ErrorCodes.isReservedDemoCode(code)
            )
        }
    }

    @Test
    fun formatWithCodeAppendsCodeWithoutDuplicates() {
        val formatted = ErrorCodes.formatWithCode(
            "Could not save diagnostic log",
            ErrorCodes.LOG_EXPORT_FAILED
        )
        assertEquals("Could not save diagnostic log (ERR-HLP-04)", formatted)
        assertEquals(
            formatted,
            ErrorCodes.formatWithCode(formatted, ErrorCodes.LOG_EXPORT_FAILED)
        )
    }

    @Test
    fun anonymizerPreservesAllErrorCodes() {
        val raw = ErrorCodes.ALL.joinToString("\n") { code ->
            "2026-12-26 01:00:00.000 [Test] code=$code failed for com.example.app"
        }
        val anonymized = HelperLogAnonymizer.anonymize(raw, saltBytes = ByteArray(16) { 0x44 })
        for (code in ErrorCodes.ALL) {
            assertTrue(
                "HelperLogAnonymizer altered error code $code",
                anonymized.contains("code=$code")
            )
        }
        assertFalse(anonymized.contains("com.example.app"))
    }
}
