package net.cybercoretech.rewind.icons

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
