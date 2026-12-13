package net.cybercoretech.rewind.home

import net.cybercoretech.rewind.model.forgetWidgetIds
import net.cybercoretech.rewind.model.allWidgetIds
import net.cybercoretech.rewind.catalog.resolveStale
import net.cybercoretech.rewind.model.withModulesPage
import net.cybercoretech.rewind.model.BackupSummary
import net.cybercoretech.rewind.model.backupSummary
import net.cybercoretech.rewind.model.encodeBackup
import android.graphics.Rect
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.cybercoretech.rewind.apps.AppLauncher
import net.cybercoretech.rewind.apps.DefaultAppsResolver
import net.cybercoretech.rewind.apps.InstalledCheck
import net.cybercoretech.rewind.catalog.AppCatalog
import net.cybercoretech.rewind.catalog.CatalogEvent
import net.cybercoretech.rewind.catalog.CatalogState
import net.cybercoretech.rewind.catalog.pruneUninstalled
import net.cybercoretech.rewind.catalog.reconcile
import net.cybercoretech.rewind.data.ConfigStore
import net.cybercoretech.rewind.exports.ExportRefresher
import net.cybercoretech.rewind.data.LoadResult
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.defaultConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.usableCustomPack
import net.cybercoretech.rewind.theme.ui.PackLoad

private const val TAG = "Rewind"
internal const val CORRUPT_NOTICE = "Your layout file couldn't be read, so Rewind started fresh. The old file was kept."
internal const val UNREADABLE_NOTICE = "Your layout file couldn't be read just now, so Rewind is using a temporary layout and won't change the file."
internal const val SAVE_FAILED_NOTICE = "Your layout couldn't be saved."

/**
 * Owns the layout: loads [store] once, reconciles it with the [catalog] and saves every change.
 *
 * [io] must be single-threaded (the app passes `Dispatchers.IO.limitedParallelism(1)`) because [ConfigStore] is
 * not thread-safe; all store access runs there. Everything else runs on the main thread. [state] is null until
 * the first load has finished.
 *
 * Cold-start prune: no removal event arrives for packages uninstalled while Rewind was not running, so after the
 * first catalog snapshot burst has been quiet for [pruneQuietMs] the config is pruned once (per view model) with
 * [pruneUninstalled]. The quiet period stands in for "a snapshot arrived for every profile": the catalog does not
 * say how many profiles to expect, and [InstalledCheck] keeps items of profiles whose snapshot is still missing.
 *
 * Theme: [packs] loads a pack by id (the app passes the asset-backed catalog), always on [io]. The first pack is
 * loaded with the config, so the first state already carries it; later it is re-loaded whenever
 * [RewindConfig.packId] changes, and only the newest request is applied. A failed load applies Plain and sets a
 * notice made by [packNotice] (the app resolves the string resource there, since this class has no Context). That
 * notice belongs to the current pack: it replaces the previous pack's notice, and a good load clears it, while
 * other notices stay.
 */
class HomeViewModel(
    private val store: ConfigStore,
    private val catalog: AppCatalog,
    private val defaults: DefaultAppsResolver,
    private val launcher: AppLauncher,
    private val installed: InstalledCheck,
    private val packs: (String) -> PackLoad,
    private val packNotice: (failedId: String) -> String,
    private val io: CoroutineDispatcher,
    private val pruneQuietMs: Long = 500,
    /** Told after a save that changed the My themes (widgets on other launchers draw from them). Runs on [io]. */
    private val exports: ExportRefresher = ExportRefresher {},
) : ViewModel() {
    private val _state = MutableStateFlow<HomeUiState?>(null)
    val state: StateFlow<HomeUiState?> = _state

    private val _canUndoImport = MutableStateFlow(false)
    /** True while the setup from before the last import is kept. */
    val canUndoImport: StateFlow<Boolean> = _canUndoImport

    private val _catalogEvents = MutableSharedFlow<CatalogEvent>(extraBufferCapacity = Int.MAX_VALUE)

    /** Every catalog event as it arrives (even before the first load); the themed icon cache drops what it makes stale. */
    val catalogEvents: SharedFlow<CatalogEvent> = _catalogEvents

    private var catalogState = CatalogState()
    /** False after an unreadable file: it was left untouched and must stay that way. */
    @Volatile private var persist = true
    private var pruned = false
    /** The My themes in the file as last saved or loaded; null before the first load. Read and written on [io]. */
    @Volatile private var savedPacks: List<kotlinx.serialization.json.JsonElement>? = null
    /** The pack id [pack] was loaded for; null before the first publish. */
    private var packId: String? = null
    private var pack: ThemePack = BuiltInPacks.PLAIN
    /** True while [pack] came from the config's own themes; losing it (deleted, now unreadable) reloads [packId]. */
    private var customInUse = false
    /** The current pack's fallback notice, kept apart so a later pack can replace or clear it. */
    private var packNoticeText: String? = null
    /** Notices that are not about the pack (corrupt file, save failed ...). Volatile: a failed save sets it on [io]. */
    @Volatile private var otherNotice: String? = null
    private var packJob: Job? = null
    private var pruneJob: Job? = null
    /** The newest config not yet written; a signal wakes the saves loop. Not a channel of configs: an element handed to a suspended receiver would be lost if the scope is cancelled first. */
    private val pending = AtomicReference<RewindConfig?>(null)
    private val saveSignal = Channel<Unit>(Channel.CONFLATED)

    private fun save(config: RewindConfig) {
        pending.set(config)
        saveSignal.trySend(Unit)
    }

    init {
        viewModelScope.launch(io) {
            for (signal in saveSignal) pending.getAndSet(null)?.let(::saveQuietly)
        }
        viewModelScope.launch {
            start()
            catalog.events.collect(::onEvent)
        }
    }

    /** Never throws: one bad save must not end the saves loop or crash the app. Runs on [io]. */
    private fun saveQuietly(config: RewindConfig) {
        if (!persist) return
        try {
            store.save(config)
        } catch (e: Exception) {
            Log.w(TAG, "Saving the layout failed", e)
            // update is atomic: a plain read-modify-write here (io thread) could overwrite a newer state from main.
            _state.update {
                otherNotice = SAVE_FAILED_NOTICE
                it?.copy(notice = shownNotice())
            }
            return
        }
        val packs = config.customPacks
        val changed = savedPacks != null && packs != savedPacks
        savedPacks = packs
        // The file is saved; a widget that can't be redrawn is not a failed save.
        if (changed) runCatching { exports.themesChanged() }.onFailure { Log.w(TAG, "Redrawing widgets on other launchers failed", it) }
    }

    /** The scope is cancelled before this runs, so a change still waiting in the channel is saved here. */
    override fun onCleared() {
        val unsaved = pending.getAndSet(null) ?: return
        CoroutineScope(io + NonCancellable).launch { saveQuietly(unsaved) }
    }

    private suspend fun start() {
        val loaded = withContext(io) {
            when (val result = store.load()) {
                is LoadResult.Loaded -> Startup(result.config, null, save = false)
                LoadResult.Missing -> Startup(defaultConfig(defaults.resolve()), null, save = true)
                is LoadResult.Corrupt -> Startup(defaultConfig(defaults.resolve()), CORRUPT_NOTICE, save = true)
                is LoadResult.Unreadable -> Startup(defaultConfig(defaults.resolve()), UNREADABLE_NOTICE, save = false, persist = false)
            }.let { s ->
                // The one-time Modules page upgrade; saved when it changed anything (and the file may be written).
                val upgraded = s.config.withModulesPage()
                s.copy(config = upgraded, save = s.save || (upgraded != s.config && s.persist))
            }.let { it.copy(pack = loadPack(it.config)) }
        }
        persist = loaded.persist
        savedPacks = loaded.config.customPacks
        val kept = withContext(io) { store.kept() }
        _canUndoImport.value = kept != null
        // The setup kept for undo comes back with its widgets, so their host ids aren't orphans.
        undoWidgetIds = kept?.allWidgetIds() ?: emptySet()
        otherNotice = loaded.notice
        packId = loaded.config.packId
        customInUse = loaded.config.usableCustomPack(loaded.config.packId) != null
        loaded.pack?.let(::takePack)
        publish(loaded.config)
        if (loaded.save) save(loaded.config)
    }

    private data class Startup(
        val config: RewindConfig,
        val notice: String?,
        val save: Boolean,
        val persist: Boolean = true,
        val pack: PackLoad? = null,
    )

    /** The owner's usable theme with that id, read from the config without touching disk; else the catalog. */
    private fun loadPack(config: RewindConfig): PackLoad =
        config.usableCustomPack(config.packId)?.let { PackLoad.Ok(it) } ?: packs(config.packId)

    private fun shownNotice(): String? = listOfNotNull(otherNotice, packNoticeText).joinToString(" ").ifEmpty { null }

    private fun takePack(load: PackLoad) {
        when (load) {
            is PackLoad.Ok -> {
                pack = load.pack
                packNoticeText = null
            }
            is PackLoad.Fallback -> {
                pack = BuiltInPacks.PLAIN
                packNoticeText = packNotice(load.failedId)
            }
        }
    }

    private fun publish(config: RewindConfig) {
        val custom = config.usableCustomPack(config.packId)
        if (custom != null) {
            // The owner's theme is already in the config: applied at once, and again whenever its content changes.
            packJob?.cancel()
            packId = config.packId
            customInUse = true
            pack = custom
            packNoticeText = null
        } else if (config.packId != packId || customInUse) {
            customInUse = false
            val id = config.packId
            packId = id
            packJob?.cancel()
            packJob = viewModelScope.launch {
                val load = withContext(io) { packs(id) }
                if (packId != id) return@launch
                takePack(load)
                _state.value = _state.value?.copy(pack = pack, notice = shownNotice())
            }
        }
        val available = catalogState.visibleApps(Locale.getDefault())
        val hiddenKeys = config.hiddenApps.toSet()
        _state.value = HomeUiState(
            config = config,
            apps = catalogState.entries,
            visible = available.filterNot { it.key in hiddenKeys },
            hidden = available.filter { it.key in hiddenKeys },
            notice = shownNotice(),
            pack = pack,
        )
    }

    private fun onEvent(event: CatalogEvent) {
        _catalogEvents.tryEmit(event)
        val current = _state.value ?: return
        catalogState = catalogState.reduce(event)
        val next = current.config.reconcile(event, catalogState)
        publish(next)
        if (next != current.config) save(next)
        if (event is CatalogEvent.Snapshot && !pruned) {
            pruneJob?.cancel()
            pruneJob = viewModelScope.launch {
                delay(pruneQuietMs)
                pruned = true
                val config = _state.value?.config ?: return@launch
                val cleaned = config.pruneUninstalled(catalogState) { pkg, user -> installed.isInstalled(pkg, user) }
                if (cleaned != config) {
                    publish(cleaned)
                    save(cleaned)
                }
            }
        }
    }

    /** Applies [op] to the config, publishes it and saves it. */
    fun apply(op: (RewindConfig) -> RewindConfig) {
        val current = _state.value ?: return
        val next = op(current.config)
        if (next == current.config) return
        publish(next)
        save(next)
    }

    /**
     * Replaces the setup with [config] from a backup. The setup in use is kept first for [undoImport]; if that fails
     * nothing changes and this returns false. Apps not installed here are left out and renamed ones remapped at once,
     * as a cold start would. An explicit replace may write over an unreadable config file.
     */
    suspend fun importConfig(config: RewindConfig): Boolean {
        val current = _state.value ?: return false
        val state = catalogState
        val ok = withContext(io) {
            try {
                store.keep(current.config)
                true
            } catch (e: Exception) {
                Log.w(TAG, "Keeping the setup before an import failed", e)
                false
            }
        }
        if (!ok) return false
        val cleaned = withContext(io) {
            // Widget host ids belong to the install that made them: restored widgets ask to be set up again.
            config.forgetWidgetIds().withModulesPage().resolveStale(state).pruneUninstalled(state) { pkg, user -> installed.isInstalled(pkg, user) }
        }
        undoWidgetIds = current.config.allWidgetIds()
        persist = true
        publish(cleaned)
        save(cleaned)
        _canUndoImport.value = true
        return true
    }

    /** Puts back the setup kept by the last [importConfig]; false if none is kept. */
    suspend fun undoImport(): Boolean {
        val kept = withContext(io) { store.kept() }
        if (kept == null) {
            _canUndoImport.value = false
            return false
        }
        publish(kept)
        save(kept)
        withContext(io) { runCatching { store.dropKept() } }
        _canUndoImport.value = false
        undoWidgetIds = emptySet()
        return true
    }

    private val holds = mutableListOf<Set<Int>>()
    private val _heldWidgetIds = MutableStateFlow<Set<Int>>(emptySet())

    /** Ids held by an Undo still on offer (see [holdWidgetIds]); orphan cleanup runs again when it changes. */
    val heldWidgetIds: StateFlow<Set<Int>> = _heldWidgetIds

    /**
     * Keeps [ids] in use while an Undo that would bring them back is on offer (Remove page, Change type).
     * Returns the release; call it once the Undo is gone. Main thread.
     */
    fun holdWidgetIds(ids: Set<Int>): () -> Unit {
        holds += ids
        _heldWidgetIds.value = holds.flatten().toSet()
        var released = false
        return {
            if (!released) {
                released = true
                holds.remove(ids)
                _heldWidgetIds.value = holds.flatten().toSet()
            }
        }
    }

    /** The widget host ids of the setup kept for [undoImport]: not orphans while it can come back. */
    @Volatile private var undoWidgetIds: Set<Int> = emptySet()

    /**
     * Every widget host id in use: the config's and the setup kept for undo. Null before the config has loaded or
     * when the file was unreadable, so orphan cleanup never deletes widgets of a config it can't see.
     */
    fun widgetIdsInUse(): Set<Int>? {
        val config = _state.value?.config ?: return null
        if (!persist) return null
        return config.allWidgetIds() + undoWidgetIds + _heldWidgetIds.value
    }

    /** What [config] from a backup holds; an app counts as installed if the catalog lists it or the system has its package. */
    suspend fun summarize(config: RewindConfig, created: String?): BackupSummary {
        val state = catalogState
        return withContext(io) {
            config.backupSummary(created) { it in state.entries || installed.isInstalled(it.packageName, it.userSerial) }
        }
    }

    /** The backup file of the setup shown now, or null before it has loaded. */
    fun exportText(created: String, app: String): String? = _state.value?.config?.let { encodeBackup(it, created, app) }

    fun launch(key: AppKey, bounds: Rect?) = launcher.launch(key, bounds)

    fun appInfo(key: AppKey) = launcher.appInfo(key)

    fun dismissNotice() {
        otherNotice = null
        packNoticeText = null
        _state.value = _state.value?.copy(notice = null)
    }
}
