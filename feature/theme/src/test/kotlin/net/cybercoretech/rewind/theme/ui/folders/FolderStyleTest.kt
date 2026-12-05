package net.cybercoretech.rewind.theme.ui.folders

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.FolderColor
import net.cybercoretech.rewind.model.FolderLook
import net.cybercoretech.rewind.model.FolderOutline
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderStyleTest {
    @Test fun themeUsesPackColoursAtTheOpacity() {
        val s = resolveFolderStyle(FolderLook(), Color.White, Color.Red, Color.Cyan)
        assertEquals(Color.White.copy(alpha = 0.12f), s.fill)
        assertEquals(0.dp, s.outlineWidth)
        assertEquals(Color.Red, s.outlineColor)
        assertEquals(Color.Cyan, s.glowColor)
    }

    @Test fun customUsesItsColourEverywhere() {
        val look = FolderLook(color = FolderColor.CUSTOM, customColor = "#39ff6a", opacity = 60, outline = FolderOutline.THICK)
        val s = resolveFolderStyle(look, Color.White, Color.Red, Color.Cyan)
        val green = Color(0xFF39FF6A)
        assertEquals(green.copy(alpha = 0.6f), s.fill)
        assertEquals(green, s.outlineColor)
        assertEquals(green, s.glowColor)
        assertEquals(2.5.dp, s.outlineWidth)
    }

    @Test fun clearAndSolidOpacity() {
        assertEquals(0f, resolveFolderStyle(FolderLook(opacity = 0), Color.White, Color.Red, Color.Cyan).fill.alpha, 0.001f)
        assertEquals(1f, resolveFolderStyle(FolderLook(opacity = 100), Color.White, Color.Red, Color.Cyan).fill.alpha, 0.001f)
    }
}
