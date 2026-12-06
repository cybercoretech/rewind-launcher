# Backup and Restore (Part 1) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Settings → Backup & restore exports the setup to a file anywhere the system picker offers and imports one back, with a summary first and Undo after.

**Architecture:** `core/model` gains the backup file format (encode, decode with typed refusals, summary). `ConfigStore` keeps the pre-import config in a second file. `HomeViewModel` gains `importConfig`/`undoImport`, running the cold-start clean-up on imported configs. The app gains `BackupScreen` and wires `CreateDocument`/`OpenDocument` in `MainActivity` through `HomeActions`.

**Tech Stack:** Kotlin 2.2.21, kotlinx.serialization, Jetpack Compose, ActivityResultContracts, Robolectric (sdk 35).

**Spec:** `docs/superpowers/specs/2026-12-05-backup-restore-design.md`

## Global Constraints

- No new permissions; INTERNET stays forbidden (privacy gate).
- Backup JSON: `{"format":"rewind-backup","version":1,"created":"<local yyyy-MM-dd'T'HH:mm>","app":"<versionName>","config":{…}}`; a bare config is accepted on import.
- Messages (exact): "This isn't a Rewind backup." · "This backup was made by a newer Rewind. Update Rewind, then import it." · "This backup is damaged and can't be used." · "Too large to be a Rewind backup." · "Couldn't save the backup there." · "Couldn't read that file."
- Size cap 4 MB (4 * 1024 * 1024 bytes) on import.
- Kept file: `files/config.before-import.json`, written atomically before the import's save.
- Every new string in `launcher_strings.xml`. Commit footer: `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code`, blank line, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, then `tools/privacy-gate.sh apk` on the debug and release APKs.

## Review Focus

1. A backup with unknown keys (from a newer build) is "newer", not "damaged" — Task 1 `unknownKeysMeanNewer`.
2. The kept-file write fails → the current setup is untouched and the import reports failure — Task 2 `importAbortsWhenKeepFails`.
3. Imported config naming apps not installed: summary counts them, import leaves them out at once — Task 1 `summaryCountsMissingApps`, Task 2 `importLeavesOutMissingApps`.
4. Export while a save is pending writes the newest config — Task 2 `exportTextIsTheShownConfig`.
5. A huge or binary file picked by mistake is refused without crashing — Task 3 `oversizedFileIsRefused`.

---

### Task 1: Backup file format

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Backup.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/BackupTest.kt`

**Interfaces:**
- Produces:
  - `fun encodeBackup(config: RewindConfig, created: String, app: String): String`
  - `sealed interface BackupRead { data class Ok(val config: RewindConfig, val created: String?) ; data object NotABackup ; data object Newer ; data class Damaged(val reason: String) }`
  - `fun decodeBackup(text: String): BackupRead`
  - `data class BackupSummary(val created: String?, val pages: Int, val dockApps: Int, val missing: List<AppKey>)`
  - `fun RewindConfig.backupSummary(created: String?, isInstalled: (AppKey) -> Boolean): BackupSummary`

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun roundTrip()               // decodeBackup(encodeBackup(cfg,"2026-12-05T18:30","1.0")) == Ok(cfg,"2026-12-05T18:30")
@Test fun bareConfigIsAccepted()    // decodeBackup(RewindJson.encodeToString(cfg)) == Ok(cfg, null)
@Test fun notJsonOrOtherJson()      // "hello", "{\"a\":1}", "[]" → NotABackup
@Test fun newerFormatVersion()      // version 2 → Newer
@Test fun unknownKeysMeanNewer()    // config object with an extra "futureSetting":true → Newer
@Test fun invalidConfigIsDamaged()  // homePageId naming no page → Damaged(reason non-empty)
@Test fun summaryCountsMissingApps()// dock [a,b], grid app c; isInstalled = {it != b} → pages 1, dockApps 2, missing [b]
```

- [ ] **Step 2: Run** `./gradlew :core:model:test --tests '*BackupTest'` — Expected: compile FAIL.
- [ ] **Step 3: Implement** the Interfaces. Decode: parse to `JsonObject` (not an object → NotABackup); `format` present → must equal `"rewind-backup"` and `version` ≤ 1 (else Newer), take `config`; else treat the whole object as a config only if it has `pages` and `homePageId` (else NotABackup). Config: strict `RewindJson` decode + `schema == 1` + `validationError() == null` → Ok; on failure, a lenient `Json(from = RewindJson) { ignoreUnknownKeys = true }` decode that succeeds → Newer, else Damaged(message). `missing` = `allAppKeys()` filtered by `!isInstalled`, distinct, in config order.
- [ ] **Step 4: Run** `./gradlew :core:model:test` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: Rewind backup file format`

### Task 2: Keep, import and undo

**Files:**
- Modify: `core/data/src/main/kotlin/net/cybercoretech/rewind/data/ConfigStore.kt`, `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeViewModel.kt`
- Test: `core/data/src/test/kotlin/.../ConfigStoreTest.kt`, `app/src/test/kotlin/.../home/HomeViewModelTest.kt`

**Interfaces:**
- Consumes: Task 1 types.
- Produces:
  - `ConfigStore.keep(config: RewindConfig)` (atomic write of `config.before-import.json`), `ConfigStore.kept(): RewindConfig?` (null if missing or unreadable/invalid), `ConfigStore.dropKept()`.
  - `HomeViewModel.importConfig(config: RewindConfig): Boolean` — keeps the current config (on `io`), then publishes and saves `config.pruneUninstalled(catalogState, installed::isInstalled)` after the same remap reconcile a snapshot gets; false and no change if keeping throws.
  - `HomeViewModel.undoImport(): Boolean` — publishes and saves `store.kept()`, then `dropKept()`; false if nothing kept.
  - `HomeViewModel.canUndoImport: StateFlow<Boolean>`; `HomeViewModel.exportText(created: String, app: String): String?` — `encodeBackup` of the current state's config.
  - All store calls run on `io` (ConfigStore is not thread-safe); `importConfig`/`undoImport` are `suspend`.

- [ ] **Step 1: Failing tests**

```kotlin
// ConfigStoreTest
@Test fun keptRoundTripsAndDrops()      // keep(c); kept()==c; dropKept(); kept()==null
@Test fun keptIgnoresAGarbageFile()     // write "x" to config.before-import.json → kept()==null
// HomeViewModelTest
@Test fun importReplacesAndKeepsTheOld()   // apply → A; importConfig(B) true; state==B; loaded()==B; canUndoImport true
@Test fun undoRestoresTheKeptSetup()        // import B; undoImport() true; state==A; canUndoImport false
@Test fun importAbortsWhenKeepFails()       // store whose dir is read-only for the kept file (inject a failing keep) → false; state A unchanged
@Test fun importLeavesOutMissingApps()      // B docks x (not installed per InstalledCheck) → state dock lacks x
@Test fun exportTextIsTheShownConfig()      // apply(change) then exportText(...) decodes to the changed config
```

- [ ] **Step 2: Run** `./gradlew :core:data:test --tests '*ConfigStoreTest' :app:testDebugUnitTest --tests '*HomeViewModelTest'` — Expected: compile FAIL.
- [ ] **Step 3: Implement** the Interfaces. Give `ConfigStore` an injectable `keeper: (File, String) -> Unit` (default: the same tmp/fsync/rename as `save`) so the abort test needs no filesystem tricks.
- [ ] **Step 4: Run** `./gradlew :core:data:test :app:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: import a setup with undo`

### Task 3: Backup & restore screen and file pickers

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/settings/BackupScreen.kt`
- Modify: `SettingsScreen.kt` (row `settings-backup` after Folders), `home/HomeScreen.kt`, `home/HomeActions` (where it is defined), `MainActivity.kt`, `res/values/launcher_strings.xml`
- Test: `app/src/test/kotlin/.../settings/BackupScreenTest.kt`, `HomeScreenTest.kt`

**Interfaces:**
- Consumes: Task 1 `decodeBackup`, `backupSummary`; Task 2 view-model functions.
- Produces:
  - `HomeActions` gains `exportBackup: () -> Unit = {}`, `pickBackup: () -> Unit = {}`, `importBackup: suspend (RewindConfig) -> Boolean = { false }`, `undoImport: suspend () -> Boolean = { false }`.
  - `internal fun readBackup(open: () -> InputStream?, cap: Int = 4 * 1024 * 1024): BackupRead` (null stream or IOException → `Damaged("unreadable")` shown as "Couldn't read that file."; more than `cap` bytes → refused as too large; non-UTF-8 → NotABackup).
  - `BackupScreen(canUndo: Boolean, picked: BackupRead?, summary: BackupSummary?, message: String?, onExport, onPick, onConfirm, onCancelPick, onUndo, onClose)`; tags `backup-screen`, `backup-export`, `backup-import`, `backup-undo` (only when `canUndo`), `backup-summary`, `backup-replace`, `backup-cancel`, `backup-message`, `backup-privacy`.
  - `MainActivity`: `registerForActivityResult(CreateDocument("application/json"))` writes `viewModel.exportText(...)` to the uri on `Dispatchers.IO`; `OpenDocument()` with `arrayOf("*/*")` reads via `readBackup { contentResolver.openInputStream(uri) }` and hands the result to the screen state.

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun exportAndImportCallBack()         // click backup-export, backup-import → callbacks counted
@Test fun summaryShowsBeforeReplacing()     // picked = Ok, summary(pages 3, dockApps 4, missing 2) → backup-summary text has "3", "4", "2"; onConfirm only after backup-replace
@Test fun refusalsShowTheirMessage()        // picked = Newer → backup-message == "This backup was made by a newer Rewind. Update Rewind, then import it."; no backup-replace
@Test fun undoOnlyWhenAvailable()           // canUndo false → no backup-undo; true → click calls onUndo
@Test fun oversizedFileIsRefused()          // readBackup on a 4 MB + 1 byte stream → refused, no OOM
@Test fun settingsOpensBackup()             // HomeScreenTest: Settings → settings-backup → backup-screen shown
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*BackupScreenTest' --tests '*HomeScreenTest'` — Expected: compile FAIL, then new tests FAIL.
- [ ] **Step 3: Implement** the Interfaces. Suggested file name from local time `rewind-backup-yyyy-MM-dd-HHmm.json`. After a successful import or undo the screen stays open showing the result line ("Setup restored." / "Previous setup restored.").
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: Backup & restore screen with export and import`

### Task 4: Docs, CI, phone check, PR

- [ ] **Step 1:** README section "💾 Backup & restore" (where it is, cloud apps via the system picker, privacy line, missing apps left out); `docs/device-checks.md` section `## Backup & restore` (export to phone storage and to one cloud app; import shows summary; replace; undo; newer/garbage file refused).
- [ ] **Step 2:** CI line + both privacy gates. Expected: BUILD SUCCESSFUL, gates exit 0.
- [ ] **Step 3:** S25 (`RFGL93GWEPV`): back up `files/config.json` over adb; install; export to Downloads via the picker; change one setting; import the export; confirm config equals the backup (`cmp`); undo; import a garbage file → refused; restore the adb backup if anything differs.
- [ ] **Step 4:** Commit `docs: backup and restore`; push `feat/backup-restore`; open the PR (no merge).
