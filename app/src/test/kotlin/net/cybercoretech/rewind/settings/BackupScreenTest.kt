package net.cybercoretech.rewind.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import java.io.ByteArrayInputStream
import java.io.InputStream
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BackupRead
import net.cybercoretech.rewind.model.BackupSummary
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.defaultConfig
import net.cybercoretech.rewind.model.encodeBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class BackupScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()
    private val cfg: RewindConfig = defaultConfig(listOf(AppKey("com.a", "Main", 0)))

    private fun show(canUndo: Boolean = false, picked: BackupRead? = null, summary: BackupSummary? = null) = rule.setContent {
        BackupScreen(
            canUndo = canUndo, picked = picked, summary = summary, message = null,
            onExport = { calls += "export" }, onPick = { calls += "pick" }, onConfirm = { calls += "confirm" },
            onCancelPick = { calls += "cancel" }, onUndo = { calls += "undo" }, onClose = {},
        )
    }

    @Test fun exportAndImportCallBack() {
        show()
        rule.onNodeWithTag("backup-export").performClick()
        rule.onNodeWithTag("backup-import").performClick()
        rule.onNodeWithTag("backup-privacy").assertExists()
        assertEquals(listOf("export", "pick"), calls)
    }

    @Test fun summaryShowsBeforeReplacing() {
        val missing = listOf(AppKey("com.x", "Main", 0), AppKey("com.y", "Main", 0))
        show(picked = BackupRead.Ok(cfg, "2026-12-05T18:30"), summary = BackupSummary("2026-12-05T18:30", 3, 4, missing))
        rule.onNodeWithTag("backup-summary").assertTextContains("3 pages", substring = true)
            .assertTextContains("4 dock apps", substring = true).assertTextContains("2 apps", substring = true)
        assertTrue(calls.isEmpty())
        rule.onNodeWithTag("backup-replace").performScrollTo().performClick()
        assertEquals(listOf("confirm"), calls)
    }

    @Test fun summaryShowsThemesOfYours() {
        show(picked = BackupRead.Ok(cfg, "t"), summary = BackupSummary("t", 3, 4, emptyList(), themes = 3))
        rule.onNodeWithTag("backup-summary").assertTextContains("3 themes of yours", substring = true)
    }

    @Test fun noThemesLineWhenNone() {
        show(picked = BackupRead.Ok(cfg, "t"), summary = BackupSummary("t", 3, 4, emptyList()))
        val text = rule.onNodeWithTag("backup-summary").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString { it.text }
        assertTrue(text, "themes of yours" !in text && "theme of yours" !in text)
    }

    @Test fun refusalsShowTheirMessage() {
        show(picked = BackupRead.Newer)
        rule.onNodeWithTag("backup-message").assertTextContains("This backup was made by a newer Rewind. Update Rewind, then import it.")
        rule.onNodeWithTag("backup-replace").assertDoesNotExist()
    }

    @Test fun undoOnlyWhenAvailable() {
        var undo by androidx.compose.runtime.mutableStateOf(false)
        rule.setContent {
            BackupScreen(undo, null, null, null, {}, {}, {}, {}, { calls += "undo" }, {})
        }
        rule.onNodeWithTag("backup-undo").assertDoesNotExist()
        undo = true
        rule.onNodeWithTag("backup-undo").performClick()
        assertEquals(listOf("undo"), calls)
    }

    @Test fun oversizedFileIsRefused() {
        val big = object : InputStream() {
            var left = BACKUP_CAP + 1L
            override fun read(): Int = if (left-- > 0) ' '.code else -1
        }
        assertEquals(BackupRead.Damaged(BACKUP_TOO_LARGE), readBackup({ big }))
        assertEquals(BackupRead.Damaged(BACKUP_UNREADABLE), readBackup({ null }))
        assertEquals(BackupRead.NotABackup, readBackup({ ByteArrayInputStream(byteArrayOf(0xC3.toByte(), 0x28)) }))
        assertEquals(BackupRead.Ok(cfg, "t"), readBackup({ ByteArrayInputStream(encodeBackup(cfg, "t", "1").toByteArray()) }))
    }
}
