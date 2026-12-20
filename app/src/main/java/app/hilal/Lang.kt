package app.hilal

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** The app language, chosen by the user on first launch and in Settings. */
object Lang {
    private const val PREFS = "hilal"

    /** Language code to the name shown in that language. */
    val OPTIONS = listOf("en" to "English", "fr" to "Français", "ar" to "العربية")

    fun code(ctx: Context): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("lang", "en") ?: "en"

    fun locale(code: String): Locale = Locale.forLanguageTag(code)

    /** A context whose resources use the language the user picked (sets RTL for Arabic). */
    fun wrap(base: Context): Context {
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale(code(base)))
        return base.createConfigurationContext(config)
    }
}
