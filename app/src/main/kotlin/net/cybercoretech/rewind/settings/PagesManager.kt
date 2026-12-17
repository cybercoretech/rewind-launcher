package net.cybercoretech.rewind.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.PageType
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.pageNumber
import net.cybercoretech.rewind.model.setShowDock
import net.cybercoretech.rewind.model.type
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.comfortTarget

/** The Rewind glyph for each page type (Rewind has no list, grid or modules glyph: the closest of its own). */
private val PageType.glyph: String get() = when (this) {
    PageType.LIST -> "tasks"
    PageType.GRID -> "launcher"
    PageType.MODULES -> "books"
}

/** "List", "Grid 2", "Modules": the type, numbered only when more than one page has it. */
@Composable
internal fun pageName(config: RewindConfig, page: Page): String {
    val type = stringResource(
        when (page.type) {
            PageType.LIST -> R.string.pages_list
            PageType.GRID -> R.string.pages_grid
            PageType.MODULES -> R.string.pages_modules
        },
    )
    val n = config.pageNumber(page.id)
    return if (n == null) type else stringResource(R.string.pages_numbered, type, n)
}

/**
 * Settings → Home screen → Pages: every page in order with its type glyph and name, a home marker on the home page,
 * and its Dock switch. Every change is an existing op from `PageOps.kt` handed to [onApply].
 */
@Composable
internal fun PagesManager(config: RewindConfig, onApply: ((RewindConfig) -> RewindConfig) -> Unit, access: SettingsAccess, modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    Column(modifier.verticalScroll(scroll).padding(bottom = 16.dp)) {
        config.pages.forEach { page -> PageRow(config, page, onApply) }
    }
}

@Composable
private fun PageRow(config: RewindConfig, page: Page, onApply: ((RewindConfig) -> RewindConfig) -> Unit) {
    val tokens = RewindTheme.current.tokens
    val context = LocalContext.current
    val glyph = remember(page.type) { glyphResource(context, page.type.glyph) }
    val name = pageName(config, page)
    val isHome = config.homePageId == page.id
    val homeWord = stringResource(R.string.pages_home)
    Row(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget + 8.dp).testTag("pages-row-${page.id}")
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.weight(1f).semantics(mergeDescendants = true) {
                contentDescription = if (isHome) "$name, $homeWord" else name
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                if (glyph != 0) Icon(painterResource(glyph), contentDescription = null, tint = tokens.accent, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(name, color = surfaceText, fontSize = 16.sp)
                if (isHome) Text(homeWord, Modifier.testTag("pages-home-${page.id}"), color = tokens.accent, fontSize = 13.sp)
            }
        }
        val dock = stringResource(R.string.pages_dock)
        Row(
            Modifier.heightIn(min = comfortTarget).testTag("pages-dock-${page.id}")
                .semantics { contentDescription = "$dock, $name" }
                .toggleable(value = page.showDock, role = Role.Switch) { on -> onApply { it.setShowDock(page.id, on) } }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(dock, color = surfaceText.copy(alpha = 0.75f), fontSize = 14.sp)
            Switch(checked = page.showDock, onCheckedChange = null)
        }
    }
}
