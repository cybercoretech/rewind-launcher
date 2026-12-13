package net.cybercoretech.rewind.home

import net.cybercoretech.rewind.model.WIDGET_UNBOUND
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.model.StripWidget
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModulesEdit
import net.cybercoretech.rewind.model.applyModules
import net.cybercoretech.rewind.model.hasModulesPage
import net.cybercoretech.rewind.model.removePage
import net.cybercoretech.rewind.model.withModulesPage
import net.cybercoretech.rewind.model.MODULES_PAGE_ID
import net.cybercoretech.rewind.model.ModulesContent
import org.junit.Assert.assertFalse
import kotlinx.coroutines.test.advanceUntilIdle
import net.cybercoretech.rewind.model.decodeBackup
import net.cybercoretech.rewind.model.BackupRead
import android.graphics.Rect
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import net.cybercoretech.rewind.apps.AppLauncher
import net.cybercoretech.rewind.apps.DefaultAppsResolver
import net.cybercoretech.rewind.apps.InstalledCheck
import net.cybercoretech.rewind.catalog.AppCatalog
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.CatalogEvent
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.data.ConfigStore
import net.cybercoretech.rewind.data.LoadResult
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.defaultConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.saveTheme
import net.cybercoretech.rewind.theme.ui.PackLoad
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.cybercoretech.rewind.exports.ExportRefresher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = TestScope(StandardTestDispatcher())
    private val dispatcher get() = StandardTestDispatcher(scope.testScheduler)

    private val dialer = AppKey("com.dialer", "Main", 0)
    private val sms = AppKey("com.sms", "Main", 0)
    private val events = MutableSharedFlow<CatalogEvent>(extraBufferCapacity = 16)
    private val launched = mutableListOf<AppKey>()
    private val installed = mutableSetOf<Pair<String, Long>>()
    private lateinit var store: ConfigStore

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        store = ConfigStore(tmp.newFolder("files"))
    }

    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm(
        quietMs: Long = 500,
        packs: (String) -> PackLoad = { PackLoad.Ok(BuiltInPacks.PLAIN) },
        refresher: ExportRefresher = ExportRefresher {},
    ) = HomeViewModel(
        store = store,
        catalog = object : AppCatalog { override val events = this@HomeViewModelTest.events },
        defaults = DefaultAppsResolver { listOf(dialer, sms) },
        launcher = object : AppLauncher {
            override fun launch(key: AppKey, bounds: Rect?) { launched += key }
            override fun appInfo(key: AppKey) = Unit
            override fun uninstall(key: AppKey) = Unit
        },
        installed = InstalledCheck { pkg, user -> (pkg to user) in installed },
        packs = packs,
        packNotice = { "Theme \"$it\" couldn't be loaded, so Plain is used." },
        io = dispatcher,
        pruneQuietMs = quietMs,
        exports = refresher,
    )

    private fun entry(k: AppKey, label: String) = AppEntry(k, label, ProfileKind.PERSONAL)

    private fun loaded(): RewindConfig = (store.load() as LoadResult.Loaded).config

    @Test fun missingConfigCreatesDefault() = scope.runTest {
        val vm = vm()
        runCurrent()
        assertEquals(defaultConfig(listOf(dialer, sms)).withModulesPage(), vm.state.value!!.config)
        assertEquals(defaultConfig(listOf(dialer, sms)).withModulesPage(), loaded())
        assertNull(vm.state.value!!.notice)
    }

    @Test fun corruptConfigShowsNotice() = scope.runTest {
        File(tmp.root, "files/config.json").writeText("{ not json")
        val vm = vm()
        runCurrent()
        assertEquals(
            "Your layout file couldn't be read, so Rewind started fresh. The old file was kept.",
            vm.state.value!!.notice,
        )
        assertEquals(defaultConfig(listOf(dialer, sms)).withModulesPage(), loaded())
        vm.dismissNotice()
        assertNull(vm.state.value!!.notice)
    }

    @Test fun unreadableConfigIsNeverOverwritten() = scope.runTest {
        val file = File(tmp.root, "files/config.json")
        val unreadable = ConfigStore(file.parentFile, reader = { throw java.io.IOException("denied") })
        store.save(defaultConfig(listOf(sms)))
        store = unreadable
        val vm = vm()
        runCurrent()
        assertNotNull(vm.state.value!!.notice)
        vm.apply { it.copy(favouritesLimit = 3) }
        runCurrent()
        assertEquals(defaultConfig(listOf(sms)), ConfigStore(file.parentFile).let { (it.load() as LoadResult.Loaded).config })
    }

    @Test fun catalogEventsReconcile() = scope.runTest {
        store.save(defaultConfig(listOf(dialer, sms)))
        val vm = vm()
        runCurrent()
        events.emit(CatalogEvent.Snapshot(0, ProfileKind.PERSONAL, listOf(entry(dialer, "Phone"), entry(sms, "Messages"))))
        runCurrent()
        events.emit(CatalogEvent.PackageRemoved(0, "com.sms"))
        runCurrent()
        val favourites = (loaded().pages[0].content as ListContent).favourites
        assertEquals(listOf(dialer), favourites)
        assertEquals(listOf(dialer), vm.state.value!!.visible.map { it.key })
    }

    @Test fun hiddenAppsAreRemovedFromVisibleState() = scope.runTest {
        val vm = vm()
        runCurrent()
        events.emit(CatalogEvent.Snapshot(
            0,
            ProfileKind.PERSONAL,
            listOf(entry(dialer, "Phone"), entry(sms, "Messages")),
        ))
        runCurrent()
        vm.apply { it.copy(hiddenApps = listOf(sms)) }
        runCurrent()
        assertEquals(listOf(dialer), vm.state.value!!.visible.map { it.key })
        assertEquals(listOf(sms), vm.state.value!!.hidden.map { it.key })
    }

    @Test fun applySavesAndUpdatesState() = scope.runTest {
        val vm = vm()
        runCurrent()
        vm.apply { it.copy(favouritesLimit = 7) }
        runCurrent()
        assertEquals(7, vm.state.value!!.config.favouritesLimit)
        assertEquals(7, loaded().favouritesLimit)
    }

    @Test fun launchDelegatesToLauncher() = scope.runTest {
        val vm = vm()
        runCurrent()
        vm.launch(dialer, null)
        assertEquals(listOf(dialer), launched)
    }

    @Test fun pruneRunsOnceAfterSnapshotBurstSettles() = scope.runTest {
        store.save(defaultConfig(listOf(dialer, sms)))
        installed += "com.dialer" to 0L // dialer is installed but its snapshot lacks it; sms is truly gone
        val vm = vm(quietMs = 500)
        runCurrent()
        events.emit(CatalogEvent.Snapshot(0, ProfileKind.PERSONAL, emptyList()))
        runCurrent()
        events.emit(CatalogEvent.Snapshot(10, ProfileKind.WORK, emptyList()))
        advanceTimeBy(400)
        runCurrent()
        assertEquals("not yet: the burst is still settling", listOf(dialer, sms), loaded().dock)
        advanceTimeBy(200)
        runCurrent()
        val saved = loaded()
        assertEquals(listOf(dialer), saved.dock)
        assertEquals(listOf(dialer), (saved.pages[0].content as ListContent).favourites)
        assertEquals(saved, vm.state.value!!.config)
        // a later snapshot does not prune again
        installed.clear()
        events.emit(CatalogEvent.Snapshot(0, ProfileKind.PERSONAL, emptyList()))
        advanceTimeBy(2000)
        runCurrent()
        assertEquals(listOf(dialer), loaded().dock)
    }

    @Test fun saveFailureShowsNoticeAndKeepsLatestConfig() = scope.runTest {
        File(tmp.root, "files/config.json.tmp").mkdirs() // the temp file cannot be created: every save throws
        val vm = vm()
        runCurrent()
        assertEquals(SAVE_FAILED_NOTICE, vm.state.value!!.notice)
        vm.apply { it.copy(favouritesLimit = 9) }
        runCurrent()
        assertEquals(9, vm.state.value!!.config.favouritesLimit)
        assertEquals(SAVE_FAILED_NOTICE, vm.state.value!!.notice)
        // the loop survived the failures: it still saves once the problem is gone
        File(tmp.root, "files/config.json.tmp").delete()
        vm.apply { it.copy(favouritesLimit = 8) }
        runCurrent()
        assertEquals(8, loaded().favouritesLimit)
    }

    @Test fun pendingSaveIsFlushedWhenViewModelIsCleared() = scope.runTest {
        val owner = ViewModelStore()
        val vm = ViewModelProvider(owner, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = vm() as T
        })[HomeViewModel::class.java]
        runCurrent()
        vm.apply { it.copy(favouritesLimit = 5) }
        owner.clear() // before the saves loop ran
        runCurrent()
        assertEquals(5, loaded().favouritesLimit)
    }

    @Test fun brokenPackFallsBackWithNotice() = scope.runTest {
        val vm = vm(packs = { PackLoad.Fallback(BuiltInPacks.PLAIN, "phosphor", "x") })
        runCurrent()
        val state = vm.state.value!!
        assertEquals(BuiltInPacks.PLAIN, state.pack)
        assertTrue("notice names the pack: ${state.notice}", state.notice!!.contains("phosphor"))
    }

    private val mine = BuiltInPacks.PLAIN.copy(id = "my-0000000a", name = "Mine", palette = BuiltInPacks.PLAIN.palette.copy(accent = "#22e6ff"))

    @Test fun customPackIdLoadsWithoutCatalog() = scope.runTest {
        val asked = mutableListOf<String>()
        val vm = vm(packs = { id -> asked += id; PackLoad.Ok(BuiltInPacks.PLAIN) })
        runCurrent()
        vm.apply { it.saveTheme(mine, basedOn = "plain") }
        assertEquals(mine, vm.state.value!!.pack)
        runCurrent()
        assertEquals(listOf("neon-grid"), asked)
        assertEquals(mine, vm.state.value!!.pack)
    }

    @Test fun editingAMyThemeRefreshesExports() = scope.runTest {
        var calls = 0
        val vm = vm(refresher = { calls++ })
        runCurrent()
        vm.apply { it.saveTheme(mine, basedOn = "plain") }
        runCurrent()
        assertEquals(1, calls)
        assertEquals(listOf(mine.id), loaded().customPacks.map { it.jsonObject.getValue("pack").jsonObject.getValue("id").jsonPrimitive.content })
    }

    @Test fun failedWidgetRedrawIsNotASaveFailure() = scope.runTest {
        val vm = vm(refresher = { throw IllegalArgumentException("bitmap too large") })
        runCurrent()
        vm.apply { it.saveTheme(mine, basedOn = "plain") }
        runCurrent()
        assertNull(vm.state.value!!.notice)
        assertEquals(1, loaded().customPacks.size)
    }

    @Test fun otherSavesDoNotRefreshExports() = scope.runTest {
        var calls = 0
        val vm = vm(refresher = { calls++ })
        runCurrent()
        val before = vm.state.value!!.config
        val home = before.pages.first { it.id != before.homePageId }.id
        vm.apply { it.copy(homePageId = home) }
        runCurrent()
        assertEquals(home, loaded().homePageId)
        assertEquals(0, calls)
    }

    @Test fun savingInUseCustomReapplies() = scope.runTest {
        val vm = vm()
        runCurrent()
        vm.apply { it.saveTheme(mine, basedOn = "plain") }
        val edited = mine.copy(palette = mine.palette.copy(accent = "#ff2bd6"))
        vm.apply { it.saveTheme(edited) }
        runCurrent()
        assertEquals(edited, vm.state.value!!.pack)
    }

    @Test fun unusableCustomPackIdFallsBackWithNotice() = scope.runTest {
        val vm = vm(packs = { PackLoad.Fallback(BuiltInPacks.PLAIN, it, "unknown pack id") })
        runCurrent()
        vm.apply { it.saveTheme(mine, basedOn = "plain") }
        val raw = vm.state.value!!.config.customPacks.single()
        val broken = kotlinx.serialization.json.JsonObject(
            raw.jsonObject + ("pack" to kotlinx.serialization.json.JsonObject(raw.jsonObject.getValue("pack").jsonObject + ("sparkle" to kotlinx.serialization.json.JsonPrimitive(1))))
        )
        vm.apply { it.copy(customPacks = listOf(broken)) }
        runCurrent()
        assertEquals(BuiltInPacks.PLAIN, vm.state.value!!.pack)
        assertTrue(vm.state.value!!.notice!!.contains("my-0000000a"))
    }

    @Test fun packReloadsOnlyWhenThePackIdChanges() = scope.runTest {
        val asked = mutableListOf<String>()
        val vm = vm(packs = { id -> asked += id; PackLoad.Ok(BuiltInPacks.PLAIN) })
        runCurrent()
        assertEquals(listOf("neon-grid"), asked)
        vm.apply { it.copy(showGridLabels = !it.showGridLabels) }
        assertEquals(listOf("neon-grid"), asked)
        vm.apply { it.copy(packId = "phosphor") }
        runCurrent()
        assertEquals(listOf("neon-grid", "phosphor"), asked)
    }

    @Test fun aPackChangeLoadsOffTheMainThread() = scope.runTest {
        val asked = mutableListOf<String>()
        val vm = vm(packs = { id -> asked += id; PackLoad.Ok(BuiltInPacks.PLAIN) })
        runCurrent()
        vm.apply { it.copy(packId = "phosphor") }
        // apply returned without reading the pack: the read is queued on the io dispatcher.
        assertEquals(listOf("neon-grid"), asked)
        runCurrent()
        assertEquals(listOf("neon-grid", "phosphor"), asked)
    }

    @Test fun theFirstStateAlreadyCarriesTheConfiguredPack() = scope.runTest {
        val neon = BuiltInPacks.PLAIN.copy(id = "neon-grid", name = "Neon Grid")
        val vm = vm(packs = { PackLoad.Ok(neon) })
        val seen = mutableListOf<HomeUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.filterNotNull().toList(seen) }
        runCurrent()
        assertEquals("no Plain frame before the pack", neon, seen.first().pack)
    }

    @Test fun aGoodPackClearsAnOldPackNotice() = scope.runTest {
        val vm = vm(packs = { id -> if (id == "phosphor") PackLoad.Fallback(BuiltInPacks.PLAIN, id, "x") else PackLoad.Ok(BuiltInPacks.PLAIN) })
        runCurrent()
        vm.apply { it.copy(packId = "phosphor") }
        runCurrent()
        assertTrue(vm.state.value!!.notice!!.contains("phosphor"))
        vm.apply { it.copy(packId = "beveled") }
        runCurrent()
        assertNull(vm.state.value!!.notice)
    }

    @Test fun switchingBetweenTwoBrokenPacksShowsOnlyTheNewestNotice() = scope.runTest {
        val vm = vm(packs = { PackLoad.Fallback(BuiltInPacks.PLAIN, it, "x") })
        runCurrent()
        vm.apply { it.copy(packId = "beveled") }
        runCurrent()
        assertEquals("Theme \"beveled\" couldn't be loaded, so Plain is used.", vm.state.value!!.notice)
    }

    @Test fun aGoodPackKeepsOtherNotices() = scope.runTest {
        File(tmp.root, "files/config.json").writeText("{ not json")
        val vm = vm()
        runCurrent()
        vm.apply { it.copy(packId = "beveled") }
        runCurrent()
        assertEquals(CORRUPT_NOTICE, vm.state.value!!.notice)
    }

    @Test fun dismissedFallbackNoticeStaysDismissedUntilThePackChangesAgain() = scope.runTest {
        val vm = vm(packs = { PackLoad.Fallback(BuiltInPacks.PLAIN, it, "x") })
        runCurrent()
        vm.dismissNotice()
        vm.apply { it.copy(showGridLabels = !it.showGridLabels) }
        assertNull(vm.state.value!!.notice)
        vm.apply { it.copy(packId = "beveled") }
        runCurrent()
        assertTrue(vm.state.value!!.notice!!.contains("beveled"))
    }

    @Test fun corruptConfigAndPackFallbackNoticesAreJoined() = scope.runTest {
        File(tmp.root, "files/config.json").writeText("{ not json")
        val vm = vm(packs = { PackLoad.Fallback(BuiltInPacks.PLAIN, it, "x") })
        runCurrent()
        val notice = vm.state.value!!.notice!!
        assertTrue(notice, notice.startsWith(CORRUPT_NOTICE))
        assertTrue(notice, notice.endsWith("Theme \"neon-grid\" couldn't be loaded, so Plain is used."))
        assertTrue(notice, notice.contains("$CORRUPT_NOTICE Theme"))
    }

    // ---- import and undo ----

    private val camera = AppKey("com.camera", "Main", 0)

    private suspend fun TestScope.started(): HomeViewModel {
        installed += "com.dialer" to 0L
        installed += "com.sms" to 0L
        store.save(defaultConfig(listOf(dialer, sms)))
        val vm = vm()
        runCurrent()
        events.emit(CatalogEvent.Snapshot(0, ProfileKind.PERSONAL, listOf(entry(dialer, "Phone"), entry(sms, "Messages"))))
        advanceUntilIdle()
        return vm
    }

    @Test fun importReplacesAndKeepsTheOld() = scope.runTest {
        val vm = started()
        val old = vm.state.value!!.config
        val imported = old.copy(favouritesLimit = 7, dock = listOf(sms))
        assertTrue(vm.importConfig(imported))
        runCurrent()
        assertEquals(imported, vm.state.value!!.config)
        assertEquals(imported, loaded())
        assertEquals(old, store.kept())
        assertTrue(vm.canUndoImport.value)
    }

    @Test fun undoRestoresTheKeptSetup() = scope.runTest {
        val vm = started()
        val old = vm.state.value!!.config
        vm.importConfig(old.copy(favouritesLimit = 7))
        runCurrent()
        assertTrue(vm.undoImport())
        runCurrent()
        assertEquals(old, vm.state.value!!.config)
        assertEquals(old, loaded())
        assertFalse(vm.canUndoImport.value)
        assertFalse(vm.undoImport())
    }

    private fun withWidget(c: RewindConfig, id: Int) = c.copy(
        pages = c.pages.map { if (it.content is ListContent) it.copy(widgets = listOf(StripWidget("s$id", WidgetRef(id, "com.w/.Clock", 0), 2))) else it },
    )

    @Test fun importForgetsIds() = scope.runTest {
        val vm = started()
        val old = vm.state.value!!.config
        assertTrue(vm.importConfig(withWidget(old, 7)))
        runCurrent()
        val strip = vm.state.value!!.config.pages.first { it.content is ListContent }.widgets.single()
        assertEquals(WIDGET_UNBOUND, strip.widget.appWidgetId)
        assertEquals("com.w/.Clock", strip.widget.provider)
    }

    @Test fun widgetIdsInUseCoverTheSetupKeptForUndo() = scope.runTest {
        val vm = started()
        vm.apply { withWidget(it, 5) }
        runCurrent()
        assertEquals(setOf(5), vm.widgetIdsInUse())
        vm.importConfig(vm.state.value!!.config.copy(favouritesLimit = 7))
        runCurrent()
        assertEquals("the old setup's widgets survive until undo is gone", setOf(5), vm.widgetIdsInUse())
        assertTrue(vm.undoImport())
        runCurrent()
        assertEquals(setOf(5), vm.widgetIdsInUse())
    }

    @Test fun undoWidgetIdsSurviveARestart() = scope.runTest {
        store.keep(withWidget(defaultConfig(listOf(dialer, sms)).withModulesPage(), 6))
        val vm = started()
        assertEquals(setOf(6), vm.widgetIdsInUse())
    }

    @Test fun heldWidgetIdsStayInUseUntilReleased() = scope.runTest {
        val vm = started()
        val release = vm.holdWidgetIds(setOf(9))
        assertEquals(setOf(9), vm.widgetIdsInUse())
        release()
        assertEquals(emptySet<Int>(), vm.widgetIdsInUse())
    }

    @Test fun widgetIdsInUseUnknownWhenTheFileWasUnreadable() = scope.runTest {
        val file = File(tmp.root, "files/config.json")
        store.save(defaultConfig(listOf(sms)))
        store = ConfigStore(file.parentFile, reader = { throw java.io.IOException("denied") })
        val vm = vm()
        runCurrent()
        assertNull(vm.widgetIdsInUse())
    }

    @Test fun importAbortsWhenKeepFails() = scope.runTest {
        store = ConfigStore(tmp.newFolder("ro"), keeper = { _, _ -> throw java.io.IOException("read-only") })
        val vm = started()
        val old = vm.state.value!!.config
        assertFalse(vm.importConfig(old.copy(favouritesLimit = 7)))
        runCurrent()
        assertEquals(old, vm.state.value!!.config)
        assertFalse(vm.canUndoImport.value)
    }

    @Test fun importLeavesOutMissingApps() = scope.runTest {
        val vm = started()
        vm.importConfig(vm.state.value!!.config.copy(dock = listOf(dialer, camera)))
        runCurrent()
        assertEquals(listOf(dialer), vm.state.value!!.config.dock)
    }

    @Test fun summaryNamesMissingApps() = scope.runTest {
        val vm = started()
        val s = vm.summarize(vm.state.value!!.config.copy(dock = listOf(dialer, camera)), "t")
        assertEquals(listOf(camera), s.missing)
    }

    @Test fun exportTextIsTheShownConfig() = scope.runTest {
        val vm = started()
        vm.apply { it.copy(favouritesLimit = 9) }
        val read = decodeBackup(vm.exportText("2026-12-05T18:30", "1.0")!!)
        assertEquals(9, (read as BackupRead.Ok).config.favouritesLimit)
    }

    @Test fun startAddsTheModulesPageOnceAndSaves() = scope.runTest {
        store.save(defaultConfig(listOf(dialer, sms)))
        val vm = vm()
        runCurrent()
        val shown = vm.state.value!!.config
        assertEquals(listOf("page-1", MODULES_PAGE_ID, "page-2"), shown.pages.map { it.id })
        assertEquals(ModulesContent, shown.pages[1].content)
        assertEquals(shown, loaded())
        assertTrue(store.file.readText().contains("\"modulesPageAdded\":true"))
    }

    @Test fun aRemovedModulesPageStaysRemovedAfterARestart() = scope.runTest {
        store.save(defaultConfig(listOf(dialer, sms)).withModulesPage().removePage(MODULES_PAGE_ID))
        vm()
        runCurrent()
        assertFalse(loaded().hasModulesPage)
    }

    @Test fun importAddsTheModulesPageToAnOldBackup() = scope.runTest {
        val vm = started()
        val oldBackup = defaultConfig(listOf(dialer, sms))
        assertTrue(vm.importConfig(oldBackup))
        runCurrent()
        assertTrue(vm.state.value!!.config.hasModulesPage)
        assertTrue(loaded().modulesPageAdded)
    }

    @Test fun modulesPageSurvivesARestart() = scope.runTest {
        val vm = started()
        vm.apply { it.applyModules(ModulesEdit.SetUp(autoSort = false, apps = emptyList())) }
        vm.apply { it.applyModules(ModulesEdit.AddCategory("AI")) }
        runCurrent()
        val ai = vm.state.value!!.config.modules.categories.single().id
        vm.apply { it.applyModules(ModulesEdit.AddApps(ai, listOf(sms))).copy(modulesPageSelected = ai) }
        advanceUntilIdle()
        val again = vm()
        advanceUntilIdle()
        val back = again.state.value!!.config
        assertTrue(back.hasModulesPage)
        assertEquals(listOf(sms), back.modules.categories.single().rows.map { (it as AppModuleRow).key })
        assertEquals(ai, back.modulesPageSelected)
    }
}
