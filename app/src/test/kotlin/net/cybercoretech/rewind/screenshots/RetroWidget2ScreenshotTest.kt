package net.cybercoretech.rewind.screenshots

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.apps.notifications.PreviewSource
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.StripWidget
import net.cybercoretech.rewind.model.WidgetItem
import net.cybercoretech.rewind.model.WidgetRef
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.grid.GridPage
import net.cybercoretech.rewind.pages.list.ListPage
import net.cybercoretech.rewind.pages.widgets.retro.CassetteReading
import net.cybercoretech.rewind.pages.widgets.retro.LocalRetroHost
import net.cybercoretech.rewind.pages.widgets.retro.LocalRetroMedia
import net.cybercoretech.rewind.pages.widgets.retro.MediaAccess
import net.cybercoretech.rewind.pages.widgets.retro.RetroHost
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.packBackdrop
import net.cybercoretech.rewind.widgets.WidgetPickerSheet
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Cassette player and Pager on a Grid page in five packs, in a List page's strip, and in the widget picker.
 * A tape is playing ("Take On Me", a-ha) and three apps have messages.
 * Goldens: `src/test/screenshots/retro2-grid-<pack>.png`, `retro2-list.png`, `retro2-picker.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class RetroWidget2ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val options = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F))

    private object Playing : MediaAccess {
        override fun watch(onChange: (CassetteReading) -> Unit): () -> Unit {
            onChange(CassetteReading.Tape("Take On Me", "a-ha", playing = true))
            return {}
        }
        override fun play() = Unit
        override fun pause() = Unit
        override fun previous() = Unit
        override fun next() = Unit
        override fun openPlayer() = Unit
    }

    private val names = mapOf("com.chat" to "Chat", "com.mail" to "Mail", "com.sms" to "Messages")
    private val host = RetroHost(
        notificationAccess = true,
        label = { pkg, _ -> names[pkg] ?: pkg },
        shown = { _, _ -> true },
        openNotification = {},
        openAccessSettings = {},
    )

    @Before fun setUp() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        NotificationPreviews.recompute(
            listOf(
                PreviewSource("k1", "com.chat", 0, "Ann", "On my way, see you at the mall", 9, false, false, true),
                PreviewSource("k2", "com.mail", 0, "Bob", "Lunch on Friday?", 7, false, false, true),
                PreviewSource("k3", "com.sms", 0, "Mum", "Call me when you can", 5, false, false, true),
            ),
        )
    }

    @After fun clear() = NotificationPreviews.recompute(emptyList())

    private object SolidIcons : IconLoader {
        override fun load(key: AppKey, sizePx: Int): ImageBitmap = ImageBitmap(sizePx, sizePx).also {
            Canvas(it).drawRect(Rect(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), Paint().apply { color = Color(0xFF00897B) })
        }
        override val generation: StateFlow<Int> = MutableStateFlow(0)
        override val drawsOwnTile: Boolean = false
    }

    private fun key(n: String) = AppKey("com.$n", "Main", 0)
    private val entries = listOf("Phone", "Camera", "Maps", "Mail").map { AppEntry(key(it.lowercase()), it, ProfileKind.PERSONAL) }
    private val apps = entries.associateBy { it.key }
    private fun ref(id: Int, kind: String) = WidgetRef(id, "rewind:$kind", 0)

    private fun shoot(name: String, packId: String = "plain", prepare: () -> Unit = {}, content: @Composable () -> Unit) {
        val read = { path: String -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        val pack = (PackCatalog(read).load(packId) as PackLoad.Ok).pack
        rule.setContent {
            CompositionLocalProvider(LocalRetroMedia provides Playing, LocalRetroHost provides host) {
                RewindTheme(pack, plainFont = false, reducedMotion = true) {
                    Box(Modifier.fillMaxSize().packBackdrop(RewindTheme.current)) { content() }
                }
            }
        }
        repeat(5) { Thread.sleep(50); rule.waitForIdle() }
        prepare()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = options)
    }

    private fun grid(packId: String) = shoot("retro2-grid-$packId", packId) {
        val content = GridContent(
            items = listOf(
                WidgetItem("w1", Cell(0, 0, 8, 4), ref(-2, "cassette")),
                WidgetItem("w2", Cell(0, 4, 8, 2), ref(-3, "pager")),
            ) + entries.mapIndexed { i, e -> AppItem("a$i", Cell(i * 2, 8), e.key) },
        )
        GridPage(content = content, apps = apps, editing = false, onLaunch = { _, _ -> }, onOpenFolder = {}, onEditEvent = {}, icons = SolidIcons, pickerApps = entries)
    }

    @Test fun gridPlain() = grid("plain")
    @Test fun gridPhosphor() = grid("phosphor")
    @Test fun gridBeveled() = grid("beveled")
    @Test fun gridVhs() = grid("vhs")
    @Test fun gridY2kChrome() = grid("y2k-chrome")

    @Test fun listStrip() = shoot("retro2-list") {
        ListPage(
            content = ListContent(entries.map { it.key }), apps = apps, visible = entries, previews = emptyMap(),
            onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> }, clock = { ZonedDateTime.of(2026, 12, 12, 22, 42, 0, 0, ZoneId.of("UTC")) },
            is24Hour = false, icons = SolidIcons,
            widgets = listOf(StripWidget("s1", ref(-2, "cassette"), 4), StripWidget("s2", ref(-3, "pager"), 2)),
        )
    }

    @Test fun picker() = shoot(
        "retro2-picker",
        prepare = { rule.onNodeWithTag("widget-picker-list").performScrollToNode(hasTestTag("widget-pick-rewind:pager")) },
    ) {
        WidgetPickerSheet(
            providers = emptyList(), cellDp = 82f to 120f, preview = { _, _ -> null }, busy = false, onPick = {}, onClose = {},
            onPickBuiltin = {},
        )
    }
}
