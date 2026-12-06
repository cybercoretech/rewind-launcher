package net.cybercoretech.rewind.catalog

import net.cybercoretech.rewind.model.FolderLabel
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModuleFolder
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.ModulesContent
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.GridItem
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.validationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReconcileTest {
    private fun entry(pkg: String, cls: String, label: String, user: Long = 0, kind: ProfileKind = ProfileKind.PERSONAL) =
        AppEntry(AppKey(pkg, cls, user), label, kind)

    private fun snapshot(user: Long, kind: ProfileKind, vararg e: AppEntry) = CatalogEvent.Snapshot(user, kind, e.toList())

    /** A grid page holding [keys] as plain app items in reading order. */
    private fun gridWith(vararg keys: AppKey) = RewindConfig(
        pages = listOf(
            Page(
                "g",
                GridContent(items = keys.mapIndexed { i, k -> AppItem("i$i", Cell(i % 5 * 2, i / 5 * 2), k) }),
            ),
        ),
        homePageId = "g",
    )

    private fun RewindConfig.grid() = (pages.single { it.id == "g" }.content as GridContent).items

    @Test fun uninstallRemovesEverywhere() {
        val gone1 = AppKey("p", "A", 0)
        val gone2 = AppKey("p", "B", 0)
        val keep = AppKey("q", "Q", 0)
        val other = AppKey("p", "A", 10)
        val cfg = RewindConfig(
            pages = listOf(
                Page("l", ListContent(listOf(gone1, keep, gone2, other))),
                Page(
                    "g",
                    GridContent(
                        items = listOf<GridItem>(
                            AppItem("a", Cell(0, 0), gone1),
                            FolderItem("f2", Cell(2, 0), "Two", listOf(gone2, keep)),
                            FolderItem("f3", Cell(4, 0), "Three", listOf(gone1, keep, other)),
                            FolderItem("f0", Cell(6, 0), "Dead", listOf(gone1, gone2)),
                        ),
                    ),
                ),
            ),
            homePageId = "l",
            dock = listOf(gone1, keep),
        )
        val event = CatalogEvent.PackageRemoved(0, "p")
        val out = cfg.reconcile(event, CatalogState().reduce(event))
        assertEquals(ListContent(listOf(keep, other)), out.pages[0].content)
        assertEquals(listOf(keep), out.dock)
        val items = (out.pages[1].content as GridContent).items
        assertEquals(AppItem("f2", Cell(2, 0), keep), items.first { it.id == "f2" })
        assertEquals(listOf(keep, other), (items.first { it.id == "f3" } as FolderItem).apps)
        assertEquals(2, items.size)
        assertEquals(setOf(keep, other), out.allAppKeys())
        assertNull(out.validationError())
    }

    @Test fun unavailableProfileKeepsSlots() {
        val state = CatalogState().reduce(snapshot(10, ProfileKind.WORK, entry("w", "W", "Work", 10, ProfileKind.WORK)))
        val cfg = gridWith(AppKey("w", "W", 10))
        val event = CatalogEvent.ProfileAvailability(10, false)
        val after = state.reduce(event)
        assertEquals(cfg, cfg.reconcile(event, after))
        assertEquals(emptyList<AppEntry>(), after.visibleApps())
    }

    @Test fun removalNotAppliedToUnavailableProfile() {
        val cfg = gridWith(AppKey("p", "A", 10), AppKey("p", "A", 0))
        val state = CatalogState().reduce(CatalogEvent.ProfileAvailability(10, false))
        val out = cfg.reconcile(CatalogEvent.PackageRemoved(10, "p"), state)
        assertEquals(cfg, out)
        val out0 = cfg.reconcile(CatalogEvent.PackageRemoved(0, "p"), state)
        assertEquals(setOf(AppKey("p", "A", 10)), out0.allAppKeys())
    }

    @Test fun componentRenameFollowsPackage() {
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "New", "P")))
        val out = gridWith(AppKey("p", "Old", 0)).resolveStale(state)
        assertEquals(setOf(AppKey("p", "New", 0)), out.allAppKeys())
    }

    @Test fun reconcileUpsertFollowsRename() {
        val event = CatalogEvent.PackageUpserted(0, "p", listOf(entry("p", "New", "P")))
        val state = CatalogState().reduce(event)
        val out = gridWith(AppKey("p", "Old", 0)).reconcile(event, state)
        assertEquals(setOf(AppKey("p", "New", 0)), out.allAppKeys())
    }

    @Test fun staleWithMultipleCandidatesLeftAlone() {
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "N1", "P1"), entry("p", "N2", "P2")))
        val cfg = gridWith(AppKey("p", "Old", 0))
        assertEquals(cfg, cfg.resolveStale(state))
    }

    @Test fun staleOnUnavailableUserLeftAlone() {
        val state = CatalogState()
            .reduce(snapshot(10, ProfileKind.WORK, entry("p", "New", "P", 10, ProfileKind.WORK)))
            .reduce(CatalogEvent.ProfileAvailability(10, false))
        val cfg = gridWith(AppKey("p", "Old", 10))
        assertEquals(cfg, cfg.resolveStale(state))
    }

    @Test fun packagesUnavailableHidesEntriesButKeepsItems() {
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "A", "A"), entry("q", "Q", "Q")))
        val event = CatalogEvent.PackagesUnavailable(0, listOf("p"))
        val after = state.reduce(event)
        assertEquals(setOf(AppKey("q", "Q", 0)), after.entries.keys)
        val cfg = gridWith(AppKey("p", "A", 0))
        assertEquals(cfg, cfg.reconcile(event, after))
    }

    @Test fun staleNotRemappedWhilePackageUnavailable() {
        val state = CatalogState()
            .reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "A", "A")))
            .reduce(CatalogEvent.PackagesUnavailable(0, listOf("p")))
        val cfg = gridWith(AppKey("p", "A", 0))
        assertEquals(cfg, cfg.resolveStale(state))
    }

    @Test fun resolveStaleNeverCreatesDuplicateKeys() {
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "New", "P")))
        val cfg = gridWith(AppKey("p", "New", 0), AppKey("p", "Old1", 0), AppKey("p", "Old2", 0))
        val out = cfg.resolveStale(state)
        assertEquals(listOf(AppKey("p", "New", 0)), out.grid().map { (it as AppItem).key })
    }

    @Test fun resolveStaleDedupesListAndDock() {
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "New", "P")))
        val n = AppKey("p", "New", 0)
        val o = AppKey("p", "Old", 0)
        val cfg = RewindConfig(pages = listOf(Page("l", ListContent(listOf(n, o)))), homePageId = "l", dock = listOf(o, n))
        val out = cfg.resolveStale(state)
        assertEquals(ListContent(listOf(n)), out.pages[0].content)
        assertEquals(listOf(n), out.dock)
    }

    @Test fun snapshotResolvesStale() {
        val oldFav = AppKey("p", "Old", 0)
        val oldDock = AppKey("d", "Old", 0)
        val oldGrid = AppKey("g", "Old", 0)
        val work = AppKey("w", "Old", 10)
        val cfg = RewindConfig(
            pages = listOf(
                Page("l", ListContent(listOf(oldFav, work))),
                Page("g", GridContent(items = listOf<GridItem>(AppItem("a", Cell(0, 0), oldGrid)))),
            ),
            homePageId = "l",
            dock = listOf(oldDock),
        )
        val event = snapshot(
            0, ProfileKind.PERSONAL,
            entry("p", "New", "P"), entry("d", "New", "D"), entry("g", "New", "G"),
        )
        val state = CatalogState()
            .reduce(snapshot(10, ProfileKind.WORK, entry("w", "New", "W", 10, ProfileKind.WORK)))
            .reduce(CatalogEvent.ProfileAvailability(10, false))
            .reduce(event)
        val out = cfg.reconcile(event, state)
        assertEquals(ListContent(listOf(AppKey("p", "New", 0), work)), out.pages[0].content)
        assertEquals(listOf(AppKey("d", "New", 0)), out.dock)
        assertEquals(AppKey("g", "New", 0), (out.grid().single() as AppItem).key)
    }

    private fun placedEverywhere(k: AppKey) = RewindConfig(
        pages = listOf(
            Page("l", ListContent(listOf(k))),
            Page("g", GridContent(items = listOf<GridItem>(AppItem("a", Cell(0, 0), k)))),
        ),
        homePageId = "l",
        dock = listOf(k),
    )

    @Test fun pruneRemovesUninstalled() {
        val gone = AppKey("p", "A", 0)
        val keep = AppKey("q", "Q", 0)
        val cfg = placedEverywhere(gone).copy(dock = listOf(gone, keep))
        val state = CatalogState(entries = mapOf(keep to AppEntry(keep, "Q", ProfileKind.PERSONAL)))
        val out = cfg.pruneUninstalled(state) { _, _ -> false }
        assertEquals(ListContent(emptyList()), out.pages[0].content)
        assertEquals(emptyList<GridItem>(), out.grid())
        assertEquals(listOf(keep), out.dock)
    }

    @Test fun pruneKeepsInstalledButMissing() {
        val missing = AppKey("p", "A", 0)
        val cfg = placedEverywhere(missing)
        val asked = mutableListOf<Pair<String, Long>>()
        val out = cfg.pruneUninstalled(CatalogState()) { pkg, user -> asked += pkg to user; true }
        assertEquals(cfg, out)
        assertEquals(listOf("p" to 0L), asked)
    }

    @Test fun pruneKeepsUnavailableProfile() {
        val locked = AppKey("p", "A", 10)
        val cfg = placedEverywhere(locked)
        val out = cfg.pruneUninstalled(CatalogState(unavailableUsers = setOf(10L))) { _, _ -> false }
        assertEquals(cfg, out)
    }

    // ---- Modules ----

    private fun keysIn(rows: List<net.cybercoretech.rewind.model.ModuleRow>) = rows.map { (it as AppModuleRow).key }

    /** Two categories: "a" holds [aKeys] (plus a folder "f" holding [folderKeys]), "b" holds [bKeys]. */
    private fun modulesWith(aKeys: List<AppKey>, bKeys: List<AppKey> = emptyList(), folderKeys: List<AppKey> = emptyList()) = RewindConfig(
        pages = listOf(Page("l", ListContent(emptyList()))),
        homePageId = "l",
        modules = ModulesConfig(
            setUp = true,
            categories = listOf(
                ModuleCategory(
                    "a", "A",
                    rows = aKeys.mapIndexed { i, k -> AppModuleRow("a$i", k) },
                    folders = listOf(ModuleFolder("f", "F", rows = folderKeys.mapIndexed { i, k -> AppModuleRow("f$i", k) })),
                ),
                ModuleCategory("b", "B", rows = bKeys.mapIndexed { i, k -> AppModuleRow("b$i", k) }),
            ),
        ),
    )

    @Test fun uninstallDropsTheAppFromEveryCategory() {
        val gone = AppKey("p", "A", 0)
        val keep = AppKey("q", "Q", 0)
        val cfg = modulesWith(listOf(gone, keep), listOf(gone), listOf(gone))
        assertEquals(setOf(gone, keep), cfg.allAppKeys())
        val out = cfg.reconcile(CatalogEvent.PackageRemoved(0, "p"), CatalogState())
        val (a, b) = out.modules.categories
        assertEquals(listOf(keep), keysIn(a.rows))
        assertEquals(emptyList<AppKey>(), keysIn(a.folders.single().rows))
        assertEquals(emptyList<AppKey>(), keysIn(b.rows))
        assertEquals(2, out.modules.categories.size) // empty categories stay
        assertNull(out.validationError())
    }

    @Test fun workTwinSurvivesPersonalUninstall() {
        val personal = AppKey("p", "A", 0)
        val work = AppKey("p", "A", 10)
        val out = modulesWith(listOf(personal, work)).reconcile(CatalogEvent.PackageRemoved(0, "p"), CatalogState())
        assertEquals(listOf(work), keysIn(out.modules.categories[0].rows))
    }

    @Test fun unavailableProfileKeepsItsRows() {
        val cfg = modulesWith(listOf(AppKey("w", "W", 10)))
        val state = CatalogState().reduce(CatalogEvent.ProfileAvailability(10, false))
        assertEquals(cfg, cfg.reconcile(CatalogEvent.PackageRemoved(10, "w"), state))
    }

    @Test fun remapFollowsARenamedActivityInModules() {
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "New", "P")))
        val out = modulesWith(listOf(AppKey("p", "Old", 0)), folderKeys = listOf(AppKey("p", "Old", 0))).resolveStale(state)
        assertEquals(listOf(AppKey("p", "New", 0)), keysIn(out.modules.categories[0].rows))
        assertEquals(listOf(AppKey("p", "New", 0)), keysIn(out.modules.categories[0].folders.single().rows))
        assertEquals("a0", out.modules.categories[0].rows.single().id) // the row keeps its id (and custom name)
    }

    @Test fun remapNeverRepeatsARowInOneContainer() {
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "New", "P")))
        val out = modulesWith(listOf(AppKey("p", "Old", 0), AppKey("p", "New", 0))).resolveStale(state)
        assertEquals(listOf(AppKey("p", "New", 0)), keysIn(out.modules.categories[0].rows))
        assertNull(out.validationError())
    }

    @Test fun pruneUninstalledCoversModuleRows() {
        val gone = AppKey("p", "A", 0)
        val out = modulesWith(listOf(gone)).pruneUninstalled(CatalogState()) { _, _ -> false }
        assertEquals(emptyList<AppKey>(), keysIn(out.modules.categories[0].rows))
    }

    @Test fun reconcileLeavesTheModulesPageAlone() {
        val gone = AppKey("p", "A", 0)
        val cfg = RewindConfig(pages = listOf(Page("l", ListContent(listOf(gone))), Page("m", ModulesContent)), homePageId = "l")
        val event = CatalogEvent.PackageRemoved(0, "p")
        val out = cfg.reconcile(event, CatalogState().reduce(event))
        assertEquals(ModulesContent, out.pages[1].content)
        assertEquals(ListContent(emptyList()), out.pages[0].content)
    }

    @Test fun uninstallDropsTheFolderLabel() {
        val gone = AppKey("p", "A", 0); val k1 = AppKey("q", "Q", 0); val k2 = AppKey("r", "R", 0)
        val cfg = RewindConfig(
            pages = listOf(Page("g", GridContent(items = listOf<GridItem>(
                FolderItem("f", Cell(0, 0), "F", listOf(gone, k1, k2), labels = listOf(FolderLabel(gone, "Gone"), FolderLabel(k1, "Kept"))),
            )))),
            homePageId = "g",
        )
        val event = CatalogEvent.PackageRemoved(0, "p")
        val out = cfg.reconcile(event, CatalogState().reduce(event))
        assertEquals(listOf(FolderLabel(k1, "Kept")), (out.grid().single() as FolderItem).labels)
        assertNull(out.validationError())
    }

    @Test fun packageRenameCarriesLabels() {
        val old = AppKey("p", "Old", 0); val new = AppKey("p", "New", 0); val k = AppKey("q", "Q", 0)
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "New", "P"), entry("q", "Q", "Q")))
        val cfg = RewindConfig(
            pages = listOf(Page("g", GridContent(items = listOf<GridItem>(
                AppItem("a", Cell(0, 0), old, label = "Mine"),
                FolderItem("f", Cell(2, 0), "F", listOf(old, k), labels = listOf(FolderLabel(old, "Mine too"))),
            )))),
            homePageId = "g",
        )
        val items = cfg.resolveStale(state).grid()
        assertEquals(AppItem("a", Cell(0, 0), new, label = "Mine"), items[0])
        assertEquals(listOf(FolderLabel(new, "Mine too")), (items[1] as FolderItem).labels)
    }

    @Test fun uninstallDropsAHiddenApp() {
        val gone = AppKey("p", "A", 0); val k = AppKey("q", "Q", 0)
        val cfg = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l", hiddenApps = listOf(gone, k))
        val event = CatalogEvent.PackageRemoved(0, "p")
        assertEquals(listOf(k), cfg.reconcile(event, CatalogState().reduce(event)).hiddenApps)
    }

    @Test fun packageRenameCarriesHidden() {
        val old = AppKey("p", "Old", 0); val new = AppKey("p", "New", 0)
        val state = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "New", "P")))
        val cfg = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l", hiddenApps = listOf(old))
        assertEquals(listOf(new), cfg.resolveStale(state).hiddenApps)
    }
}
