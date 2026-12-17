package net.cybercoretech.rewind.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.ui.RewindTheme

/**
 * Settings → Home screen's live preview: the home page shrunk to fit, drawn at the current grid, dock size, icon and
 * label size and labels, in the current theme. The home page's apps sit where they are (a List page's favourites fill
 * the cells in order); empty cells and dock slots show faint tiles. Decorative: no touches, hidden from TalkBack.
 */
@Composable
fun HomeSettingsPreview(config: RewindConfig, icons: IconLoader, modifier: Modifier = Modifier) {
    val tokens = RewindTheme.current.tokens
    val cols = config.gridColumns
    val rows = config.gridRows
    val cells = previewCells(config)
    BoxWithConstraints(
        modifier.fillMaxWidth().padding(vertical = 12.dp).testTag("settings-home-preview").semantics { hideFromAccessibility() },
        contentAlignment = Alignment.Center,
    ) {
        val width = min(maxWidth * 0.62f, 260.dp)
        val cell = width / cols
        val icon = cell * (0.6f * config.iconScale.factor).coerceAtMost(0.86f)
        val shape = RoundedCornerShape(14.dp)
        Column(
            Modifier.width(width + 16.dp).background(tokens.background, shape).border(1.dp, tokens.accent.copy(alpha = 0.45f), shape)
                .padding(8.dp),
        ) {
            for (r in 0 until rows) Row {
                for (c in 0 until cols) PreviewCell(cells[r * cols + c], cell, icon, config, icons, "preview-cell")
            }
            // The dock: a thin rule, then its slots, as wide as the grid.
            Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(1.dp).background(tokens.accent.copy(alpha = 0.3f)))
            val slot = width / config.dockSize
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                for (i in 0 until config.dockSize) {
                    PreviewCell(config.dock.getOrNull(i), slot, min(icon, slot * 0.86f), config, icons, "preview-dock", labels = false)
                }
            }
        }
    }
}

@Composable
private fun PreviewCell(key: AppKey?, cell: Dp, icon: Dp, config: RewindConfig, icons: IconLoader, tag: String, labels: Boolean = config.showGridLabels) {
    val tokens = RewindTheme.current.tokens
    Column(Modifier.width(cell).padding(vertical = 3.dp).testTag(tag), horizontalAlignment = Alignment.CenterHorizontally) {
        if (key != null) {
            Box(Modifier.size(icon).testTag("preview-app")) { AppImage(key, icon, icons) }
        } else {
            Box(Modifier.size(icon).border(1.dp, tokens.accent.copy(alpha = 0.25f), RoundedCornerShape(icon * 0.25f)))
        }
        if (labels) Box(
            Modifier.padding(top = 3.dp).testTag("preview-label")
                .size(width = cell * 0.6f * config.labelScale.factor, height = 3.dp * config.labelScale.factor)
                .background(tokens.text.copy(alpha = if (key != null) 0.6f else 0.2f), RoundedCornerShape(2.dp)),
        )
    }
}

/** The home page's apps by cell, row by row: a Grid page's apps where they sit, a List page's favourites in order. */
private fun previewCells(config: RewindConfig): List<AppKey?> {
    val cols = config.gridColumns
    val out = MutableList<AppKey?>(cols * config.gridRows) { null }
    val home = config.pages.firstOrNull { it.id == config.homePageId } ?: config.pages.firstOrNull()
    when (val content = home?.content) {
        is GridContent -> content.items.filterIsInstance<AppItem>().forEach { item ->
            // Cells are in half-cells; an app counts at its top-left cell.
            val i = (item.cell.y / 2) * cols + item.cell.x / 2
            if (item.cell.x / 2 < cols && i in out.indices) out[i] = item.key
        }
        is ListContent -> content.favourites.take(out.size).forEachIndexed { i, k -> out[i] = k }
        else -> Unit
    }
    return out
}
