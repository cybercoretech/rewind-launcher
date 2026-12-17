package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.BackupRead
import net.cybercoretech.rewind.model.BackupSummary
import net.cybercoretech.rewind.model.decodeBackup
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** The largest file Import reads; a real backup is a few tens of KB. */
internal const val BACKUP_CAP = 4 * 1024 * 1024

/** [BackupRead.Damaged] reasons [readBackup] gives when it never got to the contents. */
internal const val BACKUP_TOO_LARGE = "too-large"
internal const val BACKUP_UNREADABLE = "unreadable"

/** Reads a picked file (at most [cap] bytes, UTF-8) and decodes it; never throws. */
internal fun readBackup(open: () -> InputStream?, cap: Int = BACKUP_CAP): BackupRead {
    val bytes = try {
        open()?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                if (out.size() > cap) return BackupRead.Damaged(BACKUP_TOO_LARGE)
            }
            out.toByteArray()
        } ?: return BackupRead.Damaged(BACKUP_UNREADABLE)
    } catch (_: IOException) {
        return BackupRead.Damaged(BACKUP_UNREADABLE)
    } catch (_: SecurityException) {
        return BackupRead.Damaged(BACKUP_UNREADABLE)
    }
    val text = try {
        Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        return BackupRead.NotABackup
    }
    return decodeBackup(text)
}

/**
 * Settings → Backup & restore. Stateless: [picked] is the file chosen for import (its [summary] once counted), shown
 * with Replace and Cancel, or its refusal; [message] is the last result line. Back cancels a pick, else closes.
 */
@Composable
fun BackupScreen(
    canUndo: Boolean,
    picked: BackupRead?,
    summary: BackupSummary?,
    message: String?,
    onExport: () -> Unit,
    onPick: () -> Unit,
    onConfirm: () -> Unit,
    onCancelPick: () -> Unit,
    onUndo: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = if (picked != null) onCancelPick else onClose)
    val text = RewindTheme.current.tokens.surfaceText
    Column(
        modifier.fillMaxSize().testTag("backup-screen").background(RewindTheme.current.tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_backup),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("backup-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        Text(stringResource(R.string.backup_intro), Modifier.padding(horizontal = 16.dp), color = text.copy(alpha = 0.8f), fontSize = 15.sp)
        ActionRow(R.string.backup_export, R.string.backup_export_hint, "backup-export", onExport)
        ActionRow(R.string.backup_import, R.string.backup_import_hint, "backup-import", onPick)
        if (canUndo) ActionRow(R.string.backup_undo, R.string.backup_undo_hint, "backup-undo", onUndo)

        when (picked) {
            null -> Unit
            is BackupRead.Ok -> Column(
                Modifier.padding(16.dp).fillMaxWidth().border(1.dp, text.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.backup_confirm_title), color = text, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Text(summaryText(summary), Modifier.testTag("backup-summary"), color = text, fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(R.string.backup_replace, "backup-replace", primary = true, onConfirm)
                    Button(R.string.backup_cancel, "backup-cancel", primary = false, onCancelPick)
                }
            }
            else -> Message(refusal(picked))
        }
        message?.let { Message(it) }
        Text(
            stringResource(R.string.backup_privacy),
            Modifier.testTag("backup-privacy").padding(16.dp),
            color = text.copy(alpha = 0.75f), fontSize = 13.sp,
        )
    }
}

@Composable
private fun summaryText(s: BackupSummary?): String {
    if (s == null) return stringResource(R.string.backup_counting)
    val lines = mutableListOf<String>()
    s.created?.let { lines += stringResource(R.string.backup_made, it.replace('T', ' ')) }
    lines += pluralStringResource(R.plurals.backup_pages, s.pages, s.pages) + " · " +
        pluralStringResource(R.plurals.backup_dock_apps, s.dockApps, s.dockApps)
    if (s.themes > 0) lines += pluralStringResource(R.plurals.backup_themes, s.themes, s.themes)
    if (s.missing.isNotEmpty()) {
        lines += pluralStringResource(R.plurals.backup_missing, s.missing.size, s.missing.size, s.missing.joinToString { it.packageName })
    }
    return lines.joinToString("\n")
}

@Composable
private fun refusal(read: BackupRead): String = when (read) {
    BackupRead.NotABackup -> stringResource(R.string.backup_not_a_backup)
    BackupRead.Newer -> stringResource(R.string.backup_newer)
    is BackupRead.Damaged -> when (read.reason) {
        BACKUP_TOO_LARGE -> stringResource(R.string.backup_too_large)
        BACKUP_UNREADABLE -> stringResource(R.string.backup_unreadable)
        else -> stringResource(R.string.backup_damaged)
    }
    is BackupRead.Ok -> ""
}

@Composable
private fun Message(text: String) {
    Text(
        text,
        Modifier.testTag("backup-message").padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
        color = RewindTheme.current.tokens.surfaceText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
    )
}

@Composable
private fun ActionRow(label: Int, hint: Int, tag: String, onClick: () -> Unit) {
    val text = RewindTheme.current.tokens.surfaceText
    Column(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(stringResource(label), color = text, fontSize = 16.sp)
        Text(stringResource(hint), color = text.copy(alpha = 0.7f), fontSize = 13.sp)
    }
}

@Composable
private fun Button(label: Int, tag: String, primary: Boolean, onClick: () -> Unit) {
    val text = RewindTheme.current.tokens.surfaceText
    Text(
        stringResource(label),
        Modifier.testTag(tag).heightIn(min = comfortTarget)
            .border(1.dp, text.copy(alpha = if (primary) 1f else 0.4f), RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
        color = text, fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal, fontSize = 15.sp,
    )
}
