package dev.velkipo.bezeltv.helper.data.locale

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import org.xmlpull.v1.XmlPullParser
import java.util.Locale

/**
 * Lightweight zero-dependency per-app locale manager supporting API 24 through API 35+.
 * Syncs with Android 13+ [LocaleManager] while keeping instant hot switching on older TVs.
 */
object HelperLocaleManager {

    private const val PREFS_NAME = "bezeltv_helper_locale"
    private const val KEY_LOCALE_TAG = "locale_tag"
    private const val ANDROID_XML_NS = "http://schemas.android.com/apk/res/android"

    const val TAG_SYSTEM = ""
    const val TAG_ENGLISH = "en"
    const val TAG_SPANISH_SPAIN = "es-ES"

    val BUILT_IN_TAGS = listOf(TAG_SYSTEM, TAG_ENGLISH, TAG_SPANISH_SPAIN)

    fun parseLocaleTag(tag: String): Locale? {
        val cleaned = tag.trim()
        if (cleaned.isEmpty()) return null
        val locale = Locale.forLanguageTag(cleaned)
        return if (locale.language.isNullOrBlank()) null else locale
    }

    fun getSupportedLocaleTags(context: Context): List<String> {
        val discovered = linkedSetOf<String>()
        val resId = context.resources.getIdentifier(
            "_generated_res_locale_config",
            "xml",
            context.packageName
        )
        if (resId != 0) {
            runCatching {
                val parser = context.resources.getXml(resId)
                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    if (eventType == XmlPullParser.START_TAG && parser.name == "locale") {
                        val name = parser.getAttributeValue(ANDROID_XML_NS, "name")?.trim().orEmpty()
                        if (name.isNotEmpty()) {
                            discovered.add(name)
                        }
                    }
                    eventType = parser.next()
                }
                parser.close()
            }
        }
        if (discovered.isEmpty()) {
            discovered.addAll(BUILT_IN_TAGS.filter { it.isNotEmpty() })
        }
        val sorted = discovered.sortedBy { formatLocaleDisplayName(it).lowercase(Locale.ROOT) }
        return listOf(TAG_SYSTEM) + sorted
    }

    fun formatLocaleDisplayName(tag: String): String {
        val locale = parseLocaleTag(tag) ?: return ""
        val raw = locale.getDisplayName(locale)
        return raw.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
    }

    fun getSavedLocaleTag(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LOCALE_TAG, TAG_SYSTEM).orEmpty()
        if (saved.isNotEmpty()) return saved

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sysLocales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (sysLocales != null && !sysLocales.isEmpty) {
                return sysLocales[0]?.toLanguageTag().orEmpty()
            }
        }
        return TAG_SYSTEM
    }

    fun setLocaleTag(context: Context, tag: String) {
        val normalized = normalizeSupportedTag(tag, getSupportedLocaleTags(context))
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOCALE_TAG, normalized)
            .commit()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val list = if (normalized.isEmpty()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(normalized)
            }
            localeManager?.applicationLocales = list
        }
    }

    fun wrapContext(base: Context): Context {
        val tag = getSavedLocaleTag(base)
        return if (tag.isEmpty()) base else createLocalizedContext(base, tag)
    }

    fun createLocalizedContext(base: Context, tag: String): Context {
        val targetLocale = parseLocaleTag(tag) ?: systemDefaultLocale()
        Locale.setDefault(targetLocale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        config.setLayoutDirection(targetLocale)
        return base.createConfigurationContext(config)
    }

    private fun systemDefaultLocale(): Locale {
        val sysLocales = Resources.getSystem().configuration.locales
        return if (!sysLocales.isEmpty) sysLocales[0] else Locale.getDefault()
    }

    fun normalizeSupportedTag(
        tag: String,
        supportedTags: Collection<String> = BUILT_IN_TAGS
    ): String {
        val cleaned = tag.trim()
        return if (cleaned in supportedTags) cleaned else TAG_SYSTEM
    }
}
