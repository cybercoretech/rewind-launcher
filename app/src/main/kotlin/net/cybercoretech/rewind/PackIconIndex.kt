package net.cybercoretech.rewind

import net.cybercoretech.rewind.apps.icons.IconPackRepository
import net.cybercoretech.rewind.icons.matchDrawable
import net.cybercoretech.rewind.model.AppKey

/**
 * What Change icon reads from an icon pack: its icon names and its match for one app. The last pack's index is kept,
 * so opening a pack reads its appfilter once for both. Blocking: call off the main thread.
 */
class PackIconIndex(private val repo: IconPackRepository) {
    private var last: Pair<String, Map<Pair<String, String>, String>>? = null

    @Synchronized
    private fun filter(pack: String): Map<Pair<String, String>, String> =
        last?.takeIf { it.first == pack }?.second ?: repo.load(pack).also { last = pack to it }

    fun names(pack: String): List<String> = filter(pack).values.distinct().sorted()

    fun match(pack: String, key: AppKey): String? = matchDrawable(key.packageName, key.className, filter(pack))
}
