package net.cybercoretech.rewind.pages.widgets.retro

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import net.cybercoretech.rewind.theme.Contrast
import net.cybercoretech.rewind.theme.ui.RewindTokens

/**
 * The colour a Rewind widget draws [token] in: the token itself when it stands out from the panel ([RewindTokens.surface])
 * by 3:1, else the panel's text colour, which packs keep readable on it. Some themes' accents vanish on their own
 * panels (Y2K Chrome's is about 1:1), so every widget colour goes through here.
 */
fun RewindTokens.widgetInk(token: Color): Color =
    if (Contrast.ratio(token.toArgb() and 0xFFFFFF, surface.toArgb() and 0xFFFFFF) >= 3.0) token else surfaceText
