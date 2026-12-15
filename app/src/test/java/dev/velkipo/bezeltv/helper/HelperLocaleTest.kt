package dev.velkipo.bezeltv.helper

import dev.velkipo.bezeltv.helper.data.locale.HelperLocaleManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HelperLocaleTest {

    @Test
    fun normalizeSupportedTagAcceptsBuiltInsAndDefaultsUnknown() {
        assertEquals(HelperLocaleManager.TAG_SYSTEM, HelperLocaleManager.normalizeSupportedTag(""))
        assertEquals(HelperLocaleManager.TAG_ENGLISH, HelperLocaleManager.normalizeSupportedTag("en"))
        assertEquals(HelperLocaleManager.TAG_SPANISH_SPAIN, HelperLocaleManager.normalizeSupportedTag(" es-ES "))
        assertEquals(HelperLocaleManager.TAG_SYSTEM, HelperLocaleManager.normalizeSupportedTag("fr-FR"))
    }

    @Test
    fun parseLocaleTagHandlesEmptyAndValidTags() {
        assertNull(HelperLocaleManager.parseLocaleTag(""))
        assertEquals("es", HelperLocaleManager.parseLocaleTag("es-ES")?.language)
        assertEquals("ES", HelperLocaleManager.parseLocaleTag("es-ES")?.country)
    }

    @Test
    fun formatLocaleDisplayNameCapitalizesNativeLanguageName() {
        assertEquals("English", HelperLocaleManager.formatLocaleDisplayName("en"))
        val spanish = HelperLocaleManager.formatLocaleDisplayName("es-ES")
        assertEquals(true, spanish.startsWith("Español"))
    }
}
