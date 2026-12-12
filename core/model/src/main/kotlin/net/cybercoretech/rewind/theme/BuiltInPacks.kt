package net.cybercoretech.rewind.theme

object BuiltInPacks {
    /** The guaranteed fallback. Defined in code, never read from an asset. */
    val PLAIN: ThemePack = ThemePack(
        schema = 1,
        id = "plain",
        name = "Plain",
        palette = Palette(
            background = "#000000",
            surface = "#0b0b10",
            surfaceText = "#ffffff",
            text = "#ffffff",
            textMuted = "#d9d9d9",
            accent = "#ffffff",
            accentAlt = "#9b6bff",
            glow = "#000000",
        ),
        fonts = PackFonts(PackFont.SYSTEM, PackFont.SYSTEM),
        icons = PackIcons(
            frame = FrameShape.SQUIRCLE,
            tile = "#ffffff",
            tileAlpha = 0.08f,
            glyph = listOf("#22e6ff", "#9b6bff", "#ff2bd6"),
            scanlines = false,
        ),
        surface = PackSurface(SurfaceEffect.NONE, PanelStyle.FLAT),
        motion = PackMotion(PageTransition.SLIDE, ScrollerStyle.WAVE, cursor = false),
        indicator = IndicatorStyle.DOTS,
    )

    const val DEFAULT_ID = "neon-grid"
    val IDS = listOf("plain", "phosphor", "neon-grid", "beveled", "memphis", "mall-rat", "vhs", "lcd-pocket", "arcade", "y2k-chrome")
}
