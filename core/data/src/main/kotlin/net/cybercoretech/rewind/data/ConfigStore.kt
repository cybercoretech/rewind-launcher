// Vendored from Ghostdeck 34bb178:core/data/src/main/kotlin/net/cybercoretech/ghostdeck/data/ConfigStore.kt
package net.cybercoretech.rewind.data

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.RewindJson
import net.cybercoretech.rewind.model.validationError

sealed interface LoadResult {
    data class Loaded(val config: RewindConfig) : LoadResult
    data object Missing : LoadResult

    /**
     * The file was unreadable, invalid, or from a newer schema. It was moved to [movedTo], never deleted;
     * [movedTo] is null when even the move failed (read-only or full storage) and the file is still in place.
     */
    data class Corrupt(val movedTo: File?, val reason: String) : LoadResult

    /** The file exists but could not be read (I/O error). It is left untouched so the next start can retry. */
    data class Unreadable(val reason: String) : LoadResult
}

/**
 * Persists the single [RewindConfig] document as `dir/config.json`.
 *
 * Writes are atomic (tmp file, fsync, rename). Not thread-safe: the caller must
 * serialise access (the app uses one single-threaded dispatcher).
 */
class ConfigStore(
    private val dir: File,
    private val clock: () -> Long = System::currentTimeMillis,
    /** Moves the corrupt file aside; injectable so tests need no filesystem permissions. Must not replace an existing target. */
    private val mover: (Path, Path) -> Unit = { from, to -> Files.move(from, to) },
    /** Reads the config file; injectable so tests can make an existing file unreadable. */
    private val reader: (File) -> String = File::readText,
    /** Writes the setup kept before an import; injectable so tests can make it fail. */
    private val keeper: (File, String) -> Unit = { target, text -> writeAtomically(target, File(target.path + ".tmp"), text) },
) {
    val file: File = File(dir, "config.json")
    private val tmp: File = File(dir, "config.json.tmp")

    fun load(): LoadResult {
        if (!file.exists()) return LoadResult.Missing
        val text = try {
            reader(file)
        } catch (e: IOException) {
            return LoadResult.Unreadable(e.message ?: e.javaClass.simpleName)
        }
        val reason = try {
            val config = RewindJson.decodeFromString(RewindConfig.serializer(), text)
            if (config.schema != 1) "unsupported schema ${config.schema}"
            else config.validationError() ?: return LoadResult.Loaded(config)
        } catch (e: Exception) {
            // SerializationException, and IllegalArgumentException from config validation (pages, home page, grid cells, folders).
            e.message ?: e.javaClass.simpleName
        }
        val stamp = clock()
        var aside = File(dir, "config.corrupt-$stamp.json")
        var n = 0
        while (aside.exists()) aside = File(dir, "config.corrupt-$stamp-${++n}.json")
        val moved = try {
            mover(file.toPath(), aside.toPath())
            aside
        } catch (_: Exception) {
            null // still report it: the caller starts fresh and shows the banner either way
        }
        return LoadResult.Corrupt(moved, reason)
    }

    fun save(config: RewindConfig) {
        dir.mkdirs()
        writeAtomically(file, tmp, RewindJson.encodeToString(RewindConfig.serializer(), config))
    }

    /** The setup in use before the last import, for Undo. */
    val keptFile: File = File(dir, "config.before-import.json")

    /** Keeps [config] for Undo before an import replaces it; throws if it can't be written (the import must not go ahead). */
    fun keep(config: RewindConfig) {
        dir.mkdirs()
        keeper(keptFile, RewindJson.encodeToString(RewindConfig.serializer(), config))
    }

    /** The kept setup, or null if there is none or it can't be read or used. */
    fun kept(): RewindConfig? = runCatching {
        if (!keptFile.exists()) return null
        RewindJson.decodeFromString(RewindConfig.serializer(), keptFile.readText()).takeIf { it.schema == 1 && it.validationError() == null }
    }.getOrNull()

    fun dropKept() {
        keptFile.delete()
    }
}

private fun writeAtomically(target: File, tmp: File, text: String) {
    FileOutputStream(tmp).use { out ->
        out.write(text.toByteArray())
        out.flush()
        out.fd.sync()
    }
    Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
}
