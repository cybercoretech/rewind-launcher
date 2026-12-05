package net.cybercoretech.rewind.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The id of the built-in Other category. It is never stored: Other is every visible app placed nowhere. */
const val OTHER_ID = "other"

/** The longest name a category, sub-folder or row may have. */
const val MODULE_NAME_MAX = 40

/**
 * The Modules drawer: the owner's categories, in order. [setUp] is false until the first-run question
 * (auto-sort or start empty) is answered. [showOther] shows the built-in Other category at the bottom.
 */
@Serializable
data class ModulesConfig(
    val setUp: Boolean = false,
    val categories: List<ModuleCategory> = emptyList(),
    val showOther: Boolean = true,
)

/** A top-level category: its sub-folders come first in the drawer, then its own rows. */
@Serializable
data class ModuleCategory(
    val id: String,
    val name: String,
    val glyph: String? = null,
    val rows: List<ModuleRow> = emptyList(),
    val folders: List<ModuleFolder> = emptyList(),
)

/** A sub-folder of a category. It has no folders of its own, so the tree is at most two levels deep. */
@Serializable
data class ModuleFolder(
    val id: String,
    val name: String,
    val glyph: String? = null,
    val rows: List<ModuleRow> = emptyList(),
)

/** One entry in a category or sub-folder. [name] overrides the label shown; null shows the default. */
@Serializable
sealed interface ModuleRow {
    val id: String
    val name: String?
}

/** A row that opens an app. */
@Serializable
@SerialName("app")
data class AppModuleRow(override val id: String, val key: AppKey, override val name: String? = null) : ModuleRow

private fun nameError(name: String?): String? =
    if (name != null && (name.isBlank() || name.length > MODULE_NAME_MAX)) "modules name '$name' is blank or over $MODULE_NAME_MAX characters" else null

/** The first problem in the Modules section, or null. */
internal fun ModulesConfig.modulesError(): String? {
    val ids = mutableListOf<String>()
    for (c in categories) {
        if (c.id == OTHER_ID) return "modules category id '$OTHER_ID' is reserved"
        nameError(c.name)?.let { return it }
        ids += c.id
        val rows = c.rows + c.folders.flatMap { f -> f.rows }
        for (f in c.folders) {
            nameError(f.name)?.let { return it }
            ids += f.id
        }
        for (r in rows) {
            nameError(r.name)?.let { return it }
            ids += r.id
        }
    }
    ids.groupBy { it }.entries.firstOrNull { it.value.size > 1 }?.let { return "duplicate modules id '${it.key}'" }
    return null
}
