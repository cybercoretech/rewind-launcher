// Vendored from Ghostdeck 34bb178:core/model/src/main/kotlin/net/cybercoretech/ghostdeck/model/Keys.kt
package net.cybercoretech.rewind.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class AppKey(val packageName: String, val className: String, val userSerial: Long)

object ItemIds {
    fun new(): String = UUID.randomUUID().toString()
}
