package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.CustomEntry
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.storedId
import net.cybercoretech.rewind.theme.storedName
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.icons.drawGlyph
import net.cybercoretech.rewind.theme.ui.icons.renderFramed
import net.cybercoretech.rewind.theme.ui.R as ThemeR

private val GLYPH_SIZE = 48.dp

/**
 * The theme picker: one card per pack, each drawn in that pack (its name in its display font, five colour swatches and
 * a framed phone glyph). Stateless: [onPick] reports the pack id, [onClose] (or Back) leaves.
 *
 * The owner's own themes ([custom]) follow under "My themes". Every card has a ⋮ menu (also on long-press, and as
 * TalkBack actions): built-ins offer Duplicate; the owner's themes Duplicate, Edit, Rename and Delete. A theme that
 * needs fixing offers Edit and Delete, one made by a newer Rewind only Delete; neither can be used.
 * [onDelete] gets the entry's place in the config's list, so an entry without a readable id can still go.
 */
@Composable
fun ThemePicker(
    packs: List<ThemePack>,
    selectedId: String,
    onPick: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    custom: List<CustomEntry> = emptyList(),
    canDuplicate: Boolean = true,
    onDuplicate: (ThemePack) -> Unit = {},
    onEdit: (String) -> Unit = {},
    onRename: (id: String, name: String) -> Boolean = { _, _ -> false },
    onDelete: (index: Int) -> Unit = {},
) {
    var renaming by rememberSaveable { mutableStateOf<List<String>?>(null) }
    BackHandler(onBack = onClose)
    val text = RewindTheme.current.tokens.surfaceText
    Box(modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().testTag("theme-picker").background(RewindTheme.current.tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_theme),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("theme-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        val duplicate = stringResource(R.string.theme_duplicate)
        val edit = stringResource(R.string.theme_edit)
        val rename = stringResource(R.string.theme_rename)
        val delete = stringResource(R.string.theme_delete)
        if (!canDuplicate) {
            Text(stringResource(R.string.theme_limit), Modifier.padding(horizontal = 16.dp), color = text.copy(alpha = 0.8f), fontSize = 14.sp)
        }
        for (pack in packs) {
            PackCard(pack, pack.id == selectedId, onClick = { onPick(pack.id) }, actions = listOf(
                CardAction(duplicate, "menu-duplicate", canDuplicate) { onDuplicate(pack) },
            ))
        }
        if (custom.isNotEmpty()) {
            Text(
                stringResource(R.string.my_themes),
                Modifier.padding(horizontal = 16.dp).padding(top = 8.dp).testTag("my-themes-header").semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
            )
        }
        val needsFix = stringResource(R.string.theme_needs_fix)
        val newer = stringResource(R.string.theme_newer)
        val unnamed = stringResource(R.string.theme_unnamed)
        for (entry in custom) when (entry) {
            is CustomEntry.Usable -> {
                val pack = entry.custom.pack
                PackCard(pack, pack.id == selectedId, onClick = { onPick(pack.id) }, actions = listOf(
                    CardAction(duplicate, "menu-duplicate", canDuplicate) { onDuplicate(pack) },
                    CardAction(edit, "menu-edit") { onEdit(pack.id) },
                    CardAction(rename, "menu-rename") { renaming = listOf(pack.id, pack.name) },
                    CardAction(delete, "menu-delete") { onDelete(entry.index) },
                ))
            }
            is CustomEntry.NeedsFixing -> {
                val pack = entry.custom.pack
                // Drawn in Plain: its own colours may not even parse.
                PackCard(BuiltInPacks.PLAIN.copy(id = pack.id, name = pack.name), selected = false, onClick = null, problem = needsFix, actions = listOf(
                    CardAction(edit, "menu-edit") { onEdit(pack.id) },
                    CardAction(delete, "menu-delete") { onDelete(entry.index) },
                ))
            }
            is CustomEntry.Unreadable -> {
                val id = entry.storedId ?: "unreadable-${entry.index}"
                PackCard(BuiltInPacks.PLAIN.copy(id = id, name = entry.storedName ?: unnamed), selected = false, onClick = null, problem = newer, actions = listOf(
                    CardAction(delete, "menu-delete") { onDelete(entry.index) },
                ))
            }
        }
    }
    renaming?.let { (id, name) ->
        RenameSheet(name, onSave = { if (onRename(id, it)) renaming = null }, onDismiss = { renaming = null })
    }
    }
}

private class CardAction(val label: String, val tag: String, val enabled: Boolean = true, val run: () -> Unit)

/** The rename panel over a scrim, in the app's own sheet style; Back or a tap on the scrim closes it. */
@Composable
private fun RenameSheet(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    var value by rememberSaveable { mutableStateOf(initial) }
    val t = RewindTheme.current.tokens
    val title = stringResource(R.string.theme_rename_title)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().background(t.background.copy(alpha = 0.55f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        )
        PackPanel(Modifier.padding(24.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(16.dp)) {
                Text(title, Modifier.semantics { heading() }, color = t.surfaceText, fontFamily = RewindTheme.current.display, fontSize = 20.sp)
                OutlinedTextField(
                    value, { value = it }, Modifier.fillMaxWidth().padding(top = 12.dp).testTag("rename-field"), singleLine = true,
                )
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, Modifier.heightIn(min = comfortTarget)) { Text(stringResource(R.string.theme_rename_cancel)) }
                    TextButton(
                        onClick = { onSave(value) }, Modifier.testTag("rename-save").heightIn(min = comfortTarget), enabled = value.isNotBlank(),
                    ) { Text(stringResource(R.string.theme_rename_save)) }
                }
            }
        }
    }
}

/** One card, inside its own theme so the colours, fonts and frame are the pack's own. */
@Composable
private fun PackCard(
    pack: ThemePack,
    selected: Boolean,
    onClick: (() -> Unit)?,
    actions: List<CardAction>,
    problem: String? = null,
) {
    var menuOpen by remember(pack.id) { mutableStateOf(false) }
    RewindTheme(pack, plainFont = false, reducedMotion = true) {
        val t = RewindTheme.current.tokens
        val selectedText = stringResource(R.string.pack_selected)
        val shape = RoundedCornerShape(12.dp)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("pack-${pack.id}")
                .background(t.surface, shape)
                .border(BorderStroke(if (selected) 3.dp else 1.dp, if (selected) t.accent else t.surfaceText.copy(alpha = 0.4f)), shape)
                .semantics {
                    if (selected) stateDescription = selectedText
                    customActions = actions.filter { it.enabled }.map { a -> CustomAccessibilityAction(a.label) { a.run(); true } }
                }
                .combinedClickable(
                    role = if (onClick != null) Role.RadioButton else Role.Button,
                    onLongClick = { menuOpen = true },
                    onClick = onClick ?: { menuOpen = true },
                )
                .heightIn(min = 72.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PhoneGlyph(pack)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    pack.name, color = t.surfaceText, fontFamily = RewindTheme.current.display, fontSize = 18.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (problem != null) {
                    Text(problem, Modifier.testTag("problem-${pack.id}"), color = t.surfaceText.copy(alpha = 0.85f), fontSize = 14.sp)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (swatch in listOf(t.background, t.surface, t.text, t.accent, t.accentAlt)) Swatch(swatch, t.surfaceText)
                    }
                }
                if (selected) Text(selectedText, color = t.surfaceText.copy(alpha = 0.75f), fontSize = 14.sp)
            }
            val more = stringResource(R.string.theme_more, pack.name)
            Box {
                Text(
                    "⋮",
                    Modifier.testTag("menu-pack-${pack.id}").size(comfortTarget)
                        .clickable(role = Role.Button) { menuOpen = true }
                        .semantics { contentDescription = more }
                        .padding(top = 8.dp),
                    color = t.surfaceText, fontSize = 22.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    for (a in actions) {
                        DropdownMenuItem(
                            text = { Text(a.label) },
                            onClick = { menuOpen = false; a.run() },
                            modifier = Modifier.testTag(a.tag),
                            enabled = a.enabled,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Swatch(color: Color, outline: Color) {
    Box(Modifier.size(22.dp).background(color, RoundedCornerShape(4.dp)).border(1.dp, outline.copy(alpha = 0.5f), RoundedCornerShape(4.dp)))
}

/** The phone glyph in the pack's frame, drawn the way the launcher draws a glyph icon (not through ThemedIcons). */
@Composable
private fun PhoneGlyph(pack: ThemePack) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { GLYPH_SIZE.roundToPx() }
    val bitmap = remember(pack, px) {
        val glyph = context.getDrawable(ThemeR.drawable.rw_glyph_phone) ?: return@remember null
        val stops = pack.icons.glyph.map(AndroidColor::parseColor)
        renderFramed(pack.icons, px) { canvas, rect -> drawGlyph(canvas, rect, glyph, stops, pack.icons.scanlines) }.asImageBitmap()
    }
    // Decorative: the card's text already names the pack.
    if (bitmap != null) Image(bitmap, contentDescription = null, modifier = Modifier.size(GLYPH_SIZE))
    else Box(Modifier.size(GLYPH_SIZE))
}
