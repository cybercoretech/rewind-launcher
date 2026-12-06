package net.cybercoretech.rewind.icons

import net.cybercoretech.rewind.catalog.AppCategory
import net.cybercoretech.rewind.model.REWIND_GLYPHS

private const val GLYPH_PREFIX = "rw_glyph_"

/**
 * The drawable name [filter] gives to (pkg, cls): the exact component if listed, else the first entry of the same package
 * in file order (the filter is insertion-ordered), else null.
 */
fun matchDrawable(pkg: String, cls: String, filter: Map<Pair<String, String>, String>): String? =
    filter[pkg to cls] ?: filter.entries.firstOrNull { it.key.first == pkg }?.value

/**
 * The glyph name (a `rw_glyph_` drawable without its prefix) for (pkg, cls): [matchDrawable] first, else the glyph whose
 * role app (glyph -> package, in [roles]) is [pkg], else null.
 */
fun matchGlyph(
    pkg: String,
    cls: String,
    filter: Map<Pair<String, String>, String>,
    roles: Map<String, String>,
): String? =
    matchDrawable(pkg, cls, filter)?.removePrefix(GLYPH_PREFIX)
        ?: roles.entries.firstOrNull { it.value == pkg }?.key

/**
 * The fuller rule: [matchDrawable], then the default role app ([roles]: glyph -> package), then the first glyph in
 * [anyRole]'s iteration order (glyph -> every package that can play it) whose set holds [pkg], then [categoryGlyph].
 */
fun matchGlyph(
    pkg: String,
    cls: String,
    filter: Map<Pair<String, String>, String>,
    roles: Map<String, String>,
    anyRole: Map<String, Set<String>>,
    category: AppCategory?,
): String? =
    matchGlyph(pkg, cls, filter, roles)
        ?: anyRole.entries.firstOrNull { pkg in it.value }?.key
        ?: categoryGlyph(category)

/** The glyph an Android app category implies, when Rewind has that glyph; null for categories that imply none. */
fun categoryGlyph(category: AppCategory?): String? = when (category) {
    AppCategory.GAME -> "games"
    AppCategory.AUDIO -> "music"
    AppCategory.VIDEO -> "video"
    AppCategory.IMAGE -> "gallery"
    AppCategory.SOCIAL -> "social"
    AppCategory.NEWS -> "news"
    AppCategory.MAPS -> "maps"
    else -> null
}?.takeIf { it in REWIND_GLYPHS }
