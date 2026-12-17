package net.cybercoretech.rewind.pages.drawer.modules

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.MODULE_NAME_MAX
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.ModulesEdit
import net.cybercoretech.rewind.model.OTHER_ID
import net.cybercoretech.rewind.pages.AppRow
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers
import net.cybercoretech.rewind.pages.drawer.SearchField
import net.cybercoretech.rewind.pages.grid.edit.ItemMenu
import net.cybercoretech.rewind.pages.grid.edit.MenuAction
import net.cybercoretech.rewind.pages.grid.edit.pickerRows
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** What is open on top of the Modules drawer; one thing at a time. */
internal sealed interface ModulesOverlay {
    data object Options : ModulesOverlay
    data class Menu(val menu: ModulesMenu) : ModulesOverlay
    data class Name(val title: String, val initial: String, val save: (String) -> ModulesEdit) : ModulesOverlay
    data class Target(val onPick: (targetId: String) -> Unit) : ModulesOverlay
    data class Picker(val targetId: String) : ModulesOverlay
    data class Confirm(val id: String, val name: String) : ModulesOverlay
    /** A ready-made menu (the Modules page's own app and module menus). */
    data class Actions(val title: String, val actions: List<MenuAction>) : ModulesOverlay
}

/** Which Modules menu or sheet is open. [show] opens a hold menu, [showOptions] the ⋮ menu. */
@Stable
class ModulesOverlayState internal constructor() {
    internal var open: ModulesOverlay? by mutableStateOf(null)

    fun show(menu: ModulesMenu) { open = ModulesOverlay.Menu(menu) }
    fun showOptions() { open = ModulesOverlay.Options }
    fun close() { open = null }
    val isOpen: Boolean get() = open != null
}

@Composable
fun rememberModulesOverlayState(): ModulesOverlayState = remember { ModulesOverlayState() }

private fun ModulesConfig.nameOf(id: String): String? =
    categories.firstOrNull { it.id == id }?.name ?: categories.firstNotNullOfOrNull { c -> c.folders.firstOrNull { it.id == id }?.name }

/**
 * The entries of each hold menu, shared by the long-press menus and TalkBack's custom actions:
 * - a category: Rename, Add sub-folder, Add apps, Move up, Move down, Delete;
 * - a sub-folder: the same, minus Add sub-folder;
 * - a row: Rename, Move to…, Remove (only Move to… in Other, where nothing is stored to rename or remove).
 */
@Composable
internal fun modulesActions(state: ModulesOverlayState, modules: ModulesConfig, onEdit: (ModulesEdit) -> Unit): (ModulesMenu) -> List<MenuAction> {
    val rename = stringResource(R.string.modules_rename)
    val addFolder = stringResource(R.string.modules_add_folder)
    val addApps = stringResource(R.string.modules_add_apps)
    val up = stringResource(R.string.modules_move_up)
    val down = stringResource(R.string.modules_move_down)
    val delete = stringResource(R.string.modules_delete)
    val moveTo = stringResource(R.string.modules_move_to)
    val remove = stringResource(R.string.modules_remove)
    fun act(label: String, tag: String, run: () -> Unit) = MenuAction(label, "modules-action-$tag") { run() }
    fun edit(e: ModulesEdit) { state.close(); onEdit(e) }
    fun node(id: String, folder: Boolean): List<MenuAction> {
        val name = modules.nameOf(id) ?: return emptyList()
        return listOfNotNull(
            act(rename, "rename") { state.open = ModulesOverlay.Name(rename, name) { ModulesEdit.Rename(id, it) } },
            if (folder) null else act(addFolder, "add-folder") { state.open = ModulesOverlay.Name(addFolder, "") { ModulesEdit.AddFolder(id, it) } },
            act(addApps, "add-apps") { state.open = ModulesOverlay.Picker(id) },
            act(up, "move-up") { edit(ModulesEdit.Move(id, -1)) },
            act(down, "move-down") { edit(ModulesEdit.Move(id, 1)) },
            act(delete, "delete") { state.open = ModulesOverlay.Confirm(id, name) },
        )
    }
    return { menu ->
        when (menu) {
            is ModulesMenu.Category -> node(menu.id, folder = false)
            is ModulesMenu.Folder -> node(menu.id, folder = true)
            is ModulesMenu.Row -> {
                val line = menu.line
                val move = act(moveTo, "move-to") {
                    state.open = ModulesOverlay.Target { target ->
                        edit(if (line.parentId == OTHER_ID) ModulesEdit.AddApps(target, listOf(line.key)) else ModulesEdit.MoveRow(line.id, target))
                    }
                }
                if (line.parentId == OTHER_ID) listOf(move)
                else listOf(
                    act(rename, "rename") { state.open = ModulesOverlay.Name(rename, line.label) { ModulesEdit.Rename(line.id, it) } },
                    move,
                    act(remove, "remove") { edit(ModulesEdit.Delete(line.id)) },
                )
            }
        }
    }
}

/** Draws whatever [state] has open: the ⋮ menu, a hold menu, the name sheet, the category chooser, the picker or a delete check. */
@Composable
internal fun ModulesOverlays(
    state: ModulesOverlayState,
    visible: List<AppEntry>,
    modules: ModulesConfig,
    icons: IconLoader,
    onEdit: (ModulesEdit) -> Unit,
) {
    val actions = modulesActions(state, modules, onEdit)
    val otherName = stringResource(R.string.modules_other)
    when (val open = state.open) {
        null -> Unit
        ModulesOverlay.Options -> {
            val addApps = stringResource(R.string.modules_add_apps)
            val addCategory = stringResource(R.string.modules_add_category)
            val edit = stringResource(R.string.modules_edit_categories)
            ItemMenu(
                title = stringResource(R.string.modules_options),
                actions = listOf(
                    MenuAction(addApps, "modules-action-add-apps") { state.open = ModulesOverlay.Target { state.open = ModulesOverlay.Picker(it) } },
                    MenuAction(addCategory, "modules-action-add-category") {
                        state.open = ModulesOverlay.Name(addCategory, "") { ModulesEdit.AddCategory(it) }
                    },
                    MenuAction(edit, "modules-action-edit-categories") {
                        state.open = ModulesOverlay.Target { id ->
                            val isFolder = modules.categories.none { it.id == id }
                            state.show(if (isFolder) ModulesMenu.Folder(id) else ModulesMenu.Category(id))
                        }
                    },
                ),
                onDismiss = state::close,
            )
        }
        is ModulesOverlay.Menu -> {
            val title = when (val m = open.menu) {
                is ModulesMenu.Category -> modules.nameOf(m.id)
                is ModulesMenu.Folder -> modules.nameOf(m.id)
                is ModulesMenu.Row -> m.line.label
            } ?: otherName
            ItemMenu(title = title, actions = actions(open.menu), onDismiss = state::close)
        }
        is ModulesOverlay.Name -> NameSheet(open.title, open.initial, onSave = { state.close(); onEdit(open.save(it)) }, onDismiss = state::close)
        is ModulesOverlay.Target -> TargetSheet(modules, onPick = open.onPick, onDismiss = state::close)
        is ModulesOverlay.Picker -> PickerSheet(visible, icons, onDone = { keys -> state.close(); onEdit(ModulesEdit.AddApps(open.targetId, keys)) }, onDismiss = state::close)
        is ModulesOverlay.Actions -> ItemMenu(title = open.title, actions = open.actions, onDismiss = state::close)
        is ModulesOverlay.Confirm -> ItemMenu(
            title = stringResource(R.string.modules_delete_confirm, open.name),
            actions = listOf(
                MenuAction(stringResource(R.string.modules_delete), "modules-delete-confirm") { state.close(); onEdit(ModulesEdit.Delete(open.id)) },
                MenuAction(stringResource(R.string.modules_cancel), "modules-delete-cancel") { state.close() },
            ),
            onDismiss = state::close,
        )
    }
}

/** A scrim with a pack panel on it; Back or a tap on the scrim closes it. */
@Composable
private fun Sheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    BackHandler(onBack = onDismiss)
    val tokens = RewindTheme.current.tokens
    val closeLabel = stringResource(R.string.modules_close)
    Box(Modifier.fillMaxSize().consumeNestedScrollLeftovers(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().background(tokens.background.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        content()
    }
}

@Composable
private fun NameSheet(title: String, initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    Sheet(onDismiss) {
        PackPanel(Modifier.padding(24.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(16.dp)) {
                PanelTitle(title)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(MODULE_NAME_MAX) },
                    label = { Text(stringResource(R.string.modules_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("modules-name-field"),
                )
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("modules-name-cancel")) { Text(stringResource(R.string.modules_cancel)) }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { onSave(text.trim()) },
                        enabled = text.isNotBlank(),
                        modifier = Modifier.testTag("modules-name-save"),
                    ) { Text(stringResource(R.string.modules_save)) }
                }
            }
        }
    }
}

/** "Choose a category": every category, each followed by its sub-folders, indented. */
@Composable
private fun TargetSheet(modules: ModulesConfig, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val title = stringResource(R.string.modules_pick_target)
    val tokens = RewindTheme.current.tokens
    val entries = remember(modules) {
        modules.categories.flatMap { c -> listOf(Triple(c.id, c.name, 0)) + c.folders.map { Triple(it.id, it.name, 1) } }
    }
    Sheet(onDismiss) {
        PackPanel(Modifier.padding(24.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(vertical = 12.dp)) {
                PanelTitle(title)
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(entries, key = { it.first }) { (id, name, depth) ->
                        Text(
                            name, color = tokens.surfaceText, fontSize = 16.sp,
                            modifier = Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag("modules-target-$id")
                                .semantics { role = Role.Button }
                                .clickable { onPick(id) }
                                .padding(start = 16.dp + 24.dp * depth, end = 16.dp, top = 12.dp, bottom = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Tick several apps, then Done adds them all at once, in the order ticked. */
@Composable
private fun PickerSheet(visible: List<AppEntry>, icons: IconLoader, onDone: (List<AppKey>) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val picked = remember { mutableStateListOf<AppKey>() }
    val rows = remember(visible, query) { pickerRows(visible, query) }
    val title = stringResource(R.string.modules_add_apps)
    Sheet(onDismiss) {
        PackPanel(Modifier.padding(16.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(vertical = 12.dp)) {
                PanelTitle(title)
                SearchField(query = query, onQueryChange = { query = it }, onSearch = {}, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(rows, key = { "${it.key.packageName}/${it.key.className}/${it.key.userSerial}" }) { app ->
                        val on = app.key in picked
                        val toggle = { if (on) picked.remove(app.key) else picked.add(app.key); Unit }
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = comfortTarget)
                                .testTag("modules-pick-${app.key.packageName}/${app.key.className}/${app.key.userSerial}")
                                .clickable(onClick = toggle).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppRow(app.key, app.label, icons, modifier = Modifier.weight(1f))
                            Checkbox(checked = on, onCheckedChange = { toggle() })
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.modules_cancel)) }
                    TextButton(onClick = { onDone(picked.toList()) }, enabled = picked.isNotEmpty(), modifier = Modifier.testTag("modules-pick-done")) {
                        Text(stringResource(R.string.modules_done, picked.size))
                    }
                }
            }
        }
    }
}
