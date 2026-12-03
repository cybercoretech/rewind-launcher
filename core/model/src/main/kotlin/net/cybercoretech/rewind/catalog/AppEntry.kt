// Vendored from Ghostdeck 34bb178:core/model/src/main/kotlin/net/cybercoretech/ghostdeck/catalog/AppEntry.kt
package net.cybercoretech.rewind.catalog

import net.cybercoretech.rewind.model.AppKey

enum class ProfileKind { PERSONAL, WORK, PRIVATE, OTHER }

data class AppEntry(val key: AppKey, val label: String, val profile: ProfileKind)
