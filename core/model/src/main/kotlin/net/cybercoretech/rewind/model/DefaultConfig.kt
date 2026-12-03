package net.cybercoretech.rewind.model

private const val DOCK_SIZE = 5

/** Page 1 (home): a list of the first [RewindConfig.favouritesLimit] defaults; page 2: an empty grid. */
fun defaultConfig(defaults: List<AppKey>): RewindConfig {
    val limit = RewindConfig(pages = emptyList(), homePageId = "").favouritesLimit
    return RewindConfig(
        pages = listOf(
            Page("page-1", ListContent(defaults.take(limit))),
            Page("page-2", GridContent(items = emptyList())),
        ),
        homePageId = "page-1",
        dock = defaults.take(DOCK_SIZE),
    )
}
