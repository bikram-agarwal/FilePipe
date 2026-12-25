package dev.bikram.filepipe.data.preferences

import androidx.compose.ui.graphics.Color
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct

data class CuratedColorTriplet(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
)

@Suppress("DEPRECATION")
enum class AppColorSource {
    DEFAULT,
    MATERIAL_YOU,

    /** Seed from [AppPreferences.activeCustomSeedHex] (Material Kolor, same as presets). */
    CUSTOM,

    CURATED_EMBER,
    CURATED_GROVE,
    CURATED_HONEY,
    CURATED_OCEAN,
    CURATED_IRIS,
    CURATED_DUSK,
    CURATED_BERRY,

    /** Legacy single-seed presets kept for backup/DataStore compatibility. */
    @Deprecated("Migrated to CURATED_OCEAN")
    PRESET_SAPPHIRE,

    @Deprecated("Migrated to DEFAULT")
    PRESET_EMERALD,

    @Deprecated("Migrated to CURATED_GROVE")
    PRESET_AMBER,

    @Deprecated("Migrated to CURATED_DUSK")
    PRESET_VIOLET,

    @Deprecated("Migrated to CURATED_EMBER")
    PRESET_CORAL,

    @Deprecated("Migrated to CURATED_OCEAN")
    PRESET_TEAL,

    @Deprecated("Migrated to DEFAULT")
    PRESET_LIME,

    @Deprecated("Migrated to CURATED_BERRY")
    PRESET_ROSE,

    @Deprecated("Migrated to DEFAULT")
    PRESET_SLATE,
    ;

    val isSeedBased: Boolean
        get() =
            when (this) {
                CUSTOM,
                CURATED_EMBER,
                CURATED_GROVE,
                CURATED_HONEY,
                CURATED_OCEAN,
                CURATED_IRIS,
                CURATED_DUSK,
                CURATED_BERRY,
                PRESET_SAPPHIRE,
                PRESET_EMERALD,
                PRESET_AMBER,
                PRESET_VIOLET,
                PRESET_CORAL,
                PRESET_TEAL,
                PRESET_LIME,
                PRESET_ROSE,
                PRESET_SLATE,
                -> true

                else -> false
            }

    val supportsPaletteStyle: Boolean
        get() = true

    fun curatedTriplet(): CuratedColorTriplet? =
        when (this.migrated()) {
            DEFAULT -> generateTripletForSeed(Color(0xFF16A34A))
            CURATED_EMBER -> generateTripletForSeed(Color(0xFFF97316))
            CURATED_GROVE -> generateTripletForSeed(Color(0xFF6B8E23))
            CURATED_HONEY -> generateTripletForSeed(Color(0xFFFACC15))
            CURATED_OCEAN -> generateTripletForSeed(Color(0xFF0284C7))
            CURATED_IRIS -> generateTripletForSeed(Color(0xFF7C3AED))
            CURATED_DUSK -> generateTripletForSeed(Color(0xFF6B7280))
            CURATED_BERRY -> generateTripletForSeed(Color(0xFFD946EF))
            else -> null
        }

    fun seedPrimary(): Color? =
        curatedTriplet()?.primary ?: when (this) {
            PRESET_SAPPHIRE -> Color(0xFF1565C0)
            PRESET_EMERALD -> Color(0xFF2E7D32)
            PRESET_AMBER -> Color(0xFFFF8F00)
            PRESET_VIOLET -> Color(0xFF7B1FA2)
            PRESET_CORAL -> Color(0xFFE53935)
            PRESET_TEAL -> Color(0xFF00796B)
            PRESET_LIME -> Color(0xFFAFB42B)
            PRESET_ROSE -> Color(0xFFE91E63)
            PRESET_SLATE -> Color(0xFF546E7A)
            else -> null
        }

    @Suppress("DEPRECATION")
    fun migrated(): AppColorSource =
        when (this) {
            PRESET_SAPPHIRE, PRESET_TEAL -> CURATED_OCEAN
            PRESET_EMERALD, PRESET_LIME, PRESET_SLATE -> DEFAULT
            PRESET_AMBER -> CURATED_GROVE
            PRESET_VIOLET -> CURATED_DUSK
            PRESET_CORAL -> CURATED_EMBER
            PRESET_ROSE -> CURATED_BERRY
            else -> this
        }

    companion object {
        val accentOptions: List<AppColorSource> =
            listOf(
                MATERIAL_YOU,
                DEFAULT,
                CURATED_EMBER,
                CURATED_GROVE,
                CURATED_HONEY,
                CURATED_OCEAN,
                CURATED_IRIS,
                CURATED_DUSK,
                CURATED_BERRY,
            )
    }
}

fun generateTripletForSeed(primaryColor: Color): CuratedColorTriplet {
    val hct = primaryColor.toHct()
    val hue = hct.hue
    val chroma = hct.chroma
    val tone = hct.tone

    // Secondary: shift hue +20° in HCT, softer chroma (70%, floored when chromatic), gentle tone nudge.
    val secHue = (hue + 20.0) % 360.0
    val secChroma = if (chroma < 16.0) chroma else (chroma * 0.70).coerceIn(24.0, 72.0)
    val secTone =
        if (tone < 50.0) {
            (tone + 4.0).coerceIn(0.0, 100.0)
        } else {
            (tone - 4.0).coerceIn(0.0, 100.0)
        }
    val secondaryColor = Hct.from(secHue, secChroma, secTone).toColor()

    // Tertiary: shift hue -40° in HCT, lively chroma (85%, floored when chromatic), gentle tone nudge.
    val terHue = (hue - 40.0 + 360.0) % 360.0
    val terChroma = if (chroma < 20.0) chroma else (chroma * 0.85).coerceIn(30.0, 84.0)
    val terTone =
        if (tone < 50.0) {
            (tone + 8.0).coerceIn(0.0, 100.0)
        } else {
            (tone - 8.0).coerceIn(0.0, 100.0)
        }
    val tertiaryColor = Hct.from(terHue, terChroma, terTone).toColor()

    return CuratedColorTriplet(primaryColor, secondaryColor, tertiaryColor)
}
