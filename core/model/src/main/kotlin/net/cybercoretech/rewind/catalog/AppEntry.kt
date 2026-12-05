// Vendored from Ghostdeck 34bb178:core/model/src/main/kotlin/net/cybercoretech/ghostdeck/catalog/AppEntry.kt
package net.cybercoretech.rewind.catalog

import net.cybercoretech.rewind.model.AppKey

enum class ProfileKind { PERSONAL, WORK, PRIVATE, OTHER }

/** Android's own app category tag ([android.content.pm.ApplicationInfo.category]), used by Modules auto-sort. */
enum class AppCategory { SOCIAL, AUDIO, VIDEO, IMAGE, PRODUCTIVITY, MAPS, NEWS, GAME, ACCESSIBILITY, UNDEFINED }

data class AppEntry(
    val key: AppKey,
    val label: String,
    val profile: ProfileKind,
    val category: AppCategory = AppCategory.UNDEFINED,
)
