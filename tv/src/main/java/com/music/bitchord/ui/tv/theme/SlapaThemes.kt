package com.music.bitchord.ui.tv.theme

import android.content.Context
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Custom theme format for SlapaChord.
 *
 * A theme is a small JSON file with a map of token names to hex colours
 * (`#RRGGBB` or `#AARRGGBB`). Any token left out falls back to the built-in
 * "Artwork" palette, so a custom theme can be as small as two lines.
 *
 * Place it at:
 * `<external files dir>/themes/custom.json`
 *   e.g. /sdcard/Android/data/com.dev.bitchord.tv/files/themes/custom.json
 * or internally at `<filesDir>/themes/custom.json`.
 *
 * Supported colour tokens are the properties of [TvColorPalette], plus
 * `gradientTop`, `gradientMiddle`, `gradientBottom` for the background brush.
 * Optional overrides: `fontId` (`sf_pro`, `google_sans`, `minecraft`),
 * `tintsCanvas`, `isDark`.
 */
@Serializable
data class SlapaThemeSpec(
    val name: String = "Custom",
    val description: String = "Loaded from custom.json",
    val colors: Map<String, String> = emptyMap(),
    val gradientStops: List<String>? = null,
    val fontId: String? = null,
    val tintsCanvas: Boolean? = null,
    val isDark: Boolean? = null,
) {
    companion object {
        val COLOR_TOKENS: Set<String> = setOf(
            "accentRed", "accentRedGlow", "accentPink", "accentPurple", "accentBlue",
            "background", "backgroundElevated", "surface", "surfaceVariant",
            "surfaceFocused", "surfaceSelected",
            "textPrimary", "textSecondary", "textMuted",
            "borderSubtle", "borderFocused", "borderFocusedWhite",
            "scrimDark", "glassOverlay", "glassOverlayFocused",
            "canvasTop", "canvasBottom",
            "gradientTop", "gradientMiddle", "gradientBottom",
        )
    }
}

/** A parsed, validated custom theme ready for composition. */
data class SlapaCustomTheme(
    val spec: SlapaThemeSpec,
    val palette: TvColorPalette,
    val fontId: String?,
    val warnings: List<String> = emptyList(),
)

object SlapaThemes {
    const val CUSTOM_ID = "custom"

    /** Ready-made colour presets, in the same JSON format as custom.json. */
    val PRESETS: List<SlapaThemeSpec> = listOf(
        SlapaThemeSpec(
            name = "Trippy Neon",
            description = "Violet-black canvas with cyan and magenta accents.",
            colors = mapOf(
                "accentRed" to "#FF00F0FF",
                "accentRedGlow" to "#6600F0FF",
                "accentPink" to "#FFFF2BD6",
                "accentPurple" to "#FFB44CFF",
                "accentBlue" to "#FF4DFFFF",
                "background" to "#FF0B0616",
                "backgroundElevated" to "#FF140B24",
                "surface" to "#FF1B1030",
                "surfaceVariant" to "#FF2A1845",
                "surfaceFocused" to "#FF3D2363",
                "surfaceSelected" to "#FF37105C",
                "textPrimary" to "#FFFFFFFF",
                "textSecondary" to "#FFC6B8DF",
                "textMuted" to "#FF8D7BAA",
                "borderSubtle" to "#FF33204F",
                "borderFocused" to "#FF00F0FF",
                "borderFocusedWhite" to "#FFFFFFFF",
                "scrimDark" to "#D90B0616",
                "glassOverlay" to "#332A1845",
                "glassOverlayFocused" to "#4400F0FF",
                "canvasTop" to "#FF26103A",
                "canvasBottom" to "#FF05020A",
            ),
            gradientStops = listOf("#FF2A0A3D", "#FF10071E", "#FF05020A"),
            tintsCanvas = true,
            isDark = true,
        ),
        SlapaThemeSpec(
            name = "Slapa Purple",
            description = "Soft lavender on a deep plum canvas.",
            colors = mapOf(
                "accentRed" to "#FFB86BFF",
                "accentRedGlow" to "#66B86BFF",
                "accentPink" to "#FFE0B3FF",
                "accentPurple" to "#FF8B5CF6",
                "accentBlue" to "#FFC4B5FD",
                "background" to "#FF0E0918",
                "backgroundElevated" to "#FF160E25",
                "surface" to "#FF1D1430",
                "surfaceVariant" to "#FF2B1E45",
                "surfaceFocused" to "#FF3E2C60",
                "surfaceSelected" to "#FF3B2059",
                "textPrimary" to "#FFFAF5FF",
                "textSecondary" to "#FFC8B6DC",
                "textMuted" to "#FF8E7BA6",
                "borderSubtle" to "#FF332549",
                "borderFocused" to "#FFD8B4FE",
                "borderFocusedWhite" to "#FFFFFFFF",
                "scrimDark" to "#CC0E0918",
                "glassOverlay" to "#332B1E45",
                "glassOverlayFocused" to "#44C4B5FD",
                "canvasTop" to "#FF2C1B44",
                "canvasBottom" to "#FF080512",
            ),
            gradientStops = listOf("#FF26143D", "#FF140B22", "#FF080512"),
            tintsCanvas = true,
            isDark = true,
        ),
        SlapaThemeSpec(
            name = "Amber OLED",
            description = "True black with warm amber accents, for OLED panels.",
            colors = mapOf(
                "accentRed" to "#FFFFB000",
                "accentRedGlow" to "#66FFB000",
                "accentPink" to "#FFFFD27D",
                "accentPurple" to "#FFE58A2B",
                "accentBlue" to "#FFFF8F00",
                "background" to "#FF000000",
                "backgroundElevated" to "#FF080603",
                "surface" to "#FF100C06",
                "surfaceVariant" to "#FF1B140A",
                "surfaceFocused" to "#FF2B2010",
                "surfaceSelected" to "#FF2A1905",
                "textPrimary" to "#FFFFF8EC",
                "textSecondary" to "#FFD4BFA0",
                "textMuted" to "#FF9A8467",
                "borderSubtle" to "#FF2A2012",
                "borderFocused" to "#FFFFB000",
                "borderFocusedWhite" to "#FFFFFFFF",
                "scrimDark" to "#FA000000",
                "glassOverlay" to "#221B140A",
                "glassOverlayFocused" to "#44FFB000",
                "canvasTop" to "#FF000000",
                "canvasBottom" to "#FF000000",
            ),
            gradientStops = listOf("#FF000000", "#FF000000", "#FF000000"),
            tintsCanvas = false,
            isDark = true,
        ),
        SlapaThemeSpec(
            name = "Sol Dorado",
            description = "Marigold sun, warm terracotta, and teal folk accents.",
            colors = mapOf(
                "accentRed" to "#FFFFB703",
                "accentRedGlow" to "#66FFB703",
                "accentPink" to "#FFFFD166",
                "accentPurple" to "#FFFB8500",
                "accentBlue" to "#FF2EC4B6",
                "background" to "#FF1A1208",
                "backgroundElevated" to "#FF24180B",
                "surface" to "#FF2D1E0E",
                "surfaceVariant" to "#FF3D2812",
                "surfaceFocused" to "#FF5A3A1A",
                "surfaceSelected" to "#FF4A2A0A",
                "textPrimary" to "#FFFFF8EC",
                "textSecondary" to "#FFE8D3B0",
                "textMuted" to "#FFB89A72",
                "borderSubtle" to "#FF4A3318",
                "borderFocused" to "#FFFFB703",
                "borderFocusedWhite" to "#FFFFFFFF",
                "scrimDark" to "#D91A1208",
                "glassOverlay" to "#333D2812",
                "glassOverlayFocused" to "#44FFB703",
                "canvasTop" to "#FF3A220C",
                "canvasBottom" to "#FF120B05",
            ),
            gradientStops = listOf("#FF3A220C", "#FF1F1308", "#FF120B05"),
            tintsCanvas = true,
            isDark = true,
        ),
        SlapaThemeSpec(
            name = "Corazon",
            description = "Bold pink/red heart energy with deep violet night.",
            colors = mapOf(
                "accentRed" to "#FFFF4D8D",
                "accentRedGlow" to "#66FF4D8D",
                "accentPink" to "#FFFF8FAB",
                "accentPurple" to "#FFD90429",
                "accentBlue" to "#FF2DD4BF",
                "background" to "#FF140A1F",
                "backgroundElevated" to "#FF1D102B",
                "surface" to "#FF261437",
                "surfaceVariant" to "#FF371D4D",
                "surfaceFocused" to "#FF4E2A6A",
                "surfaceSelected" to "#FF4A1435",
                "textPrimary" to "#FFFFF5F8",
                "textSecondary" to "#FFE7C9D8",
                "textMuted" to "#FFB08AA3",
                "borderSubtle" to "#FF432657",
                "borderFocused" to "#FFFF4D8D",
                "borderFocusedWhite" to "#FFFFFFFF",
                "scrimDark" to "#D9140A1F",
                "glassOverlay" to "#33371D4D",
                "glassOverlayFocused" to "#44FF4D8D",
                "canvasTop" to "#FF34163F",
                "canvasBottom" to "#FF0C0614",
            ),
            gradientStops = listOf("#FF3A163F", "#FF1E0D2A", "#FF0C0614"),
            tintsCanvas = true,
            isDark = true,
        ),
        SlapaThemeSpec(
            name = "Cafe de Olla",
            description = "Cinnamon coffee warmth with clay and cream accents.",
            colors = mapOf(
                "accentRed" to "#FFD4A373",
                "accentRedGlow" to "#66D4A373",
                "accentPink" to "#FFE9C9A8",
                "accentPurple" to "#FFB85C38",
                "accentBlue" to "#FFE76F51",
                "background" to "#FF1A100B",
                "backgroundElevated" to "#FF24160F",
                "surface" to "#FF2D1C14",
                "surfaceVariant" to "#FF3B261B",
                "surfaceFocused" to "#FF563726",
                "surfaceSelected" to "#FF4A2A1A",
                "textPrimary" to "#FFFFF8F0",
                "textSecondary" to "#FFE8D3BF",
                "textMuted" to "#FFB89A84",
                "borderSubtle" to "#FF4A3428",
                "borderFocused" to "#FFD4A373",
                "borderFocusedWhite" to "#FFFFFFFF",
                "scrimDark" to "#D91A100B",
                "glassOverlay" to "#333B261B",
                "glassOverlayFocused" to "#44D4A373",
                "canvasTop" to "#FF3A2318",
                "canvasBottom" to "#FF120B08",
            ),
            gradientStops = listOf("#FF3A2318", "#FF21140E", "#FF120B08"),
            tintsCanvas = true,
            isDark = true,
        ),
        SlapaThemeSpec(
            name = "Playa Azul",
            description = "Ocean teal and sea-glass with sunlit sand highlights.",
            colors = mapOf(
                "accentRed" to "#FF00B4D8",
                "accentRedGlow" to "#6600B4D8",
                "accentPink" to "#FF90E0EF",
                "accentPurple" to "#FF0077B6",
                "accentBlue" to "#FFF4D35E",
                "background" to "#FF06181D",
                "backgroundElevated" to "#FF0A2128",
                "surface" to "#FF0E2A33",
                "surfaceVariant" to "#FF163844",
                "surfaceFocused" to "#FF1F4E5E",
                "surfaceSelected" to "#FF123B4A",
                "textPrimary" to "#FFF0FBFF",
                "textSecondary" to "#FFB8DDE6",
                "textMuted" to "#FF7FAAB8",
                "borderSubtle" to "#FF1F4452",
                "borderFocused" to "#FF00B4D8",
                "borderFocusedWhite" to "#FFFFFFFF",
                "scrimDark" to "#D906181D",
                "glassOverlay" to "#33163844",
                "glassOverlayFocused" to "#4400B4D8",
                "canvasTop" to "#FF123845",
                "canvasBottom" to "#FF041014",
            ),
            gradientStops = listOf("#FF123845", "#FF091F28", "#FF041014"),
            tintsCanvas = true,
            isDark = true,
        ),
        SlapaThemeSpec(
            name = "Rosa Mexicana",
            description = "Vibrant Mexican pink with lime and midnight plum.",
            colors = mapOf(
                "accentRed" to "#FFFF4FA3",
                "accentRedGlow" to "#66FF4FA3",
                "accentPink" to "#FFFF8CC6",
                "accentPurple" to "#FFE4007C",
                "accentBlue" to "#FFA3E635",
                "background" to "#FF1A0A14",
                "backgroundElevated" to "#FF24101C",
                "surface" to "#FF2E1524",
                "surfaceVariant" to "#FF3F1D32",
                "surfaceFocused" to "#FF5A2A48",
                "surfaceSelected" to "#FF4A1233",
                "textPrimary" to "#FFFFF5FA",
                "textSecondary" to "#FFF0CFE0",
                "textMuted" to "#FFBE8EA8",
                "borderSubtle" to "#FF4A2540",
                "borderFocused" to "#FFFF4FA3",
                "borderFocusedWhite" to "#FFFFFFFF",
                "scrimDark" to "#D91A0A14",
                "glassOverlay" to "#333F1D32",
                "glassOverlayFocused" to "#44FF4FA3",
                "canvasTop" to "#FF3B1630",
                "canvasBottom" to "#FF10060C",
            ),
            gradientStops = listOf("#FF3B1630", "#FF200C1A", "#FF10060C"),
            tintsCanvas = true,
            isDark = true,
        ),
    )

    /** The built-in themes, keyed by the id stored in [com.music.bitchord.data.settings.TvSettings]. */
    val BUILT_IN: Map<String, TvColorPalette> = buildMap {
        put("dynamic_artwork", TvDarkPalette)
        put("midnight", TvMidnightPalette)
        put("pure_black", TvOledPalette)
        PRESETS.forEach { spec ->
            val id = spec.name.lowercase().replace(' ', '_')
            put(id, parse(spec).palette)
        }
    }

    /** Selectable theme entries in display order: (id, title, description). */
    fun allOptions(): List<Triple<String, String, String>> =
        listOf(
            Triple("dynamic_artwork", "Artwork", "Dark, softly tinted by the artwork of what's playing."),
            Triple("midnight", "Midnight", "A deep navy background."),
            Triple("pure_black", "Pure Black", "True black, for OLED screens."),
        ) + PRESETS.map { Triple(it.name.lowercase().replace(' ', '_'), it.name, it.description) }

    fun titleFor(id: String): String = when (id.lowercase()) {
        CUSTOM_ID -> customTheme.value?.spec?.name ?: "Custom"
        else -> allOptions().firstOrNull { it.first == id.lowercase() }?.second ?: "Artwork"
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /** Bumped whenever a custom theme is reloaded, so composition recomposes. */
    val customVersion = MutableStateFlow(0)
    val customTheme = MutableStateFlow<SlapaCustomTheme?>(null)
    val customError = MutableStateFlow<String?>(null)

    private fun customFile(context: Context): File? =
        listOfNotNull(
            context.getExternalFilesDir(null)?.let { File(it, "themes/custom.json") },
            File(context.filesDir, "themes/custom.json"),
        ).firstOrNull { it.isFile }

    /** Reads and validates the custom theme file, updating the state flows. */
    fun reload(context: Context): SlapaCustomTheme? {
        val file = customFile(context)
        if (file == null) {
            customTheme.value = null
            customError.value = "No custom.json found"
            customVersion.value += 1
            return null
        }
        val result = runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val spec = json.decodeFromString<SlapaThemeSpec>(raw)
            parse(spec)
        }
        result.onSuccess {
            customTheme.value = it
            customError.value = null
        }.onFailure {
            customTheme.value = null
            customError.value = it.message ?: "Invalid custom.json"
        }
        customVersion.value += 1
        return customTheme.value
    }

    /** Applies a [SlapaThemeSpec] on top of the default dark palette. */
    fun parse(spec: SlapaThemeSpec): SlapaCustomTheme {
        val base = TvDarkPalette
        val warnings = mutableListOf<String>()
        val parsed = mutableMapOf<String, Color>()
        spec.colors.forEach { (key, hex) ->
            if (key !in SlapaThemeSpec.COLOR_TOKENS) {
                warnings += "Unknown token: $key"
                return@forEach
            }
            val color = parseColor(hex)
            if (color == null) {
                warnings += "Bad colour for $key: $hex"
            } else {
                parsed[key] = color
            }
        }
        val stops = (spec.gradientStops ?: listOf(
            spec.colors["gradientTop"],
            spec.colors["gradientMiddle"],
            spec.colors["gradientBottom"],
        )).mapNotNull { it?.let(::parseColor) }

        val palette = base.copy(
            accentRed = parsed["accentRed"] ?: base.accentRed,
            accentRedGlow = parsed["accentRedGlow"] ?: base.accentRedGlow,
            accentPink = parsed["accentPink"] ?: base.accentPink,
            accentPurple = parsed["accentPurple"] ?: base.accentPurple,
            accentBlue = parsed["accentBlue"] ?: base.accentBlue,
            background = parsed["background"] ?: base.background,
            backgroundElevated = parsed["backgroundElevated"] ?: base.backgroundElevated,
            surface = parsed["surface"] ?: base.surface,
            surfaceVariant = parsed["surfaceVariant"] ?: base.surfaceVariant,
            surfaceFocused = parsed["surfaceFocused"] ?: base.surfaceFocused,
            surfaceSelected = parsed["surfaceSelected"] ?: base.surfaceSelected,
            textPrimary = parsed["textPrimary"] ?: base.textPrimary,
            textSecondary = parsed["textSecondary"] ?: base.textSecondary,
            textMuted = parsed["textMuted"] ?: base.textMuted,
            borderSubtle = parsed["borderSubtle"] ?: base.borderSubtle,
            borderFocused = parsed["borderFocused"] ?: base.borderFocused,
            borderFocusedWhite = parsed["borderFocusedWhite"] ?: base.borderFocusedWhite,
            scrimDark = parsed["scrimDark"] ?: base.scrimDark,
            glassOverlay = parsed["glassOverlay"] ?: base.glassOverlay,
            glassOverlayFocused = parsed["glassOverlayFocused"] ?: base.glassOverlayFocused,
            backgroundGradient = if (stops.size >= 2) {
                Brush.verticalGradient(colors = stops)
            } else {
                base.backgroundGradient
            },
            isDark = spec.isDark ?: base.isDark,
            canvasTop = parsed["canvasTop"] ?: base.canvasTop,
            canvasBottom = parsed["canvasBottom"] ?: base.canvasBottom,
            tintsCanvas = spec.tintsCanvas ?: base.tintsCanvas,
        )
        return SlapaCustomTheme(spec, palette, spec.fontId, warnings)
    }

    /** Resolves the palette for the selected theme id, with safe fallback. */
    fun paletteFor(context: Context, themeId: String): TvColorPalette {
        if (themeId.lowercase() == CUSTOM_ID) {
            val custom = customTheme.value ?: reload(context)
            if (custom != null) return custom.palette
        }
        return BUILT_IN[themeId.lowercase()] ?: TvDarkPalette
    }

    /** Font family override from a custom theme, or null to use the app setting. */
    fun fontOverride(): String? = customTheme.value?.fontId

    /** A ready-to-edit template with every token filled from the default palette. */
    fun templateJson(): String {
        val spec = SlapaThemeSpec(
            name = "My SlapaChord Theme",
            description = "Edit any colour below, then reload in Settings > Appearance.",
            colors = linkedMapOf<String, String>().apply {
                val defaults = TvDarkPalette
                put("accentRed", defaults.accentRed.hex())
                put("accentRedGlow", defaults.accentRedGlow.hex())
                put("accentPink", defaults.accentPink.hex())
                put("accentPurple", defaults.accentPurple.hex())
                put("accentBlue", defaults.accentBlue.hex())
                put("background", defaults.background.hex())
                put("backgroundElevated", defaults.backgroundElevated.hex())
                put("surface", defaults.surface.hex())
                put("surfaceVariant", defaults.surfaceVariant.hex())
                put("surfaceFocused", defaults.surfaceFocused.hex())
                put("surfaceSelected", defaults.surfaceSelected.hex())
                put("textPrimary", defaults.textPrimary.hex())
                put("textSecondary", defaults.textSecondary.hex())
                put("textMuted", defaults.textMuted.hex())
                put("borderSubtle", defaults.borderSubtle.hex())
                put("borderFocused", defaults.borderFocused.hex())
                put("borderFocusedWhite", defaults.borderFocusedWhite.hex())
                put("scrimDark", defaults.scrimDark.hex())
                put("glassOverlay", defaults.glassOverlay.hex())
                put("glassOverlayFocused", defaults.glassOverlayFocused.hex())
                put("canvasTop", defaults.canvasTop.hex())
                put("canvasBottom", defaults.canvasBottom.hex())
                put("gradientTop", "#FF150D18")
                put("gradientMiddle", "#FF0A090D")
                put("gradientBottom", "#FF050507")
            },
            fontId = "sf_pro",
            tintsCanvas = true,
            isDark = true,
        )
        return json.encodeToString(SlapaThemeSpec.serializer(), spec)
    }

    private fun parseColor(value: String): Color? {
        val clean = value.trim().removePrefix("#")
        if (clean.length != 6 && clean.length != 8) return null
        val long = clean.toLongOrNull(16) ?: return null
        return Color((if (clean.length == 6) 0xFF000000L or long else long).toInt())
    }

    private fun Color.hex(): String = "#" + String.format("%08X", this.value.toLong())
}
