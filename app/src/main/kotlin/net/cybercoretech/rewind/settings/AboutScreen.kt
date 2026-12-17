package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.theme.ui.RewindTheme

private const val REPO = "https://github.com/cybercoretech/rewind-launcher"

/** The contact address the About screen offers. */
internal const val ABOUT_EMAIL = "cybercore.sh@gmail.com"

/** One link on the About screen: its label, its test tag and the address it opens in the browser. */
internal data class AboutLink(@StringRes val label: Int, val tag: String, val url: String)

internal val ABOUT_LINKS = listOf(
    AboutLink(R.string.about_website, "about-website", "https://rewind-launcher.pages.dev/"),
    AboutLink(R.string.about_source, "about-source", REPO),
    AboutLink(R.string.about_changelog, "about-changelog", "$REPO/blob/main/CHANGELOG.md"),
    AboutLink(R.string.about_issues, "about-issues", "$REPO/issues"),
    AboutLink(R.string.about_privacy, "about-privacy", "$REPO/blob/main/PRIVACY.md"),
    AboutLink(R.string.about_fdroid, "about-fdroid", "https://cybercoretech.github.io/fdroid/#app=net.cybercoretech.rewind"),
)

/** The bundled fonts (SIL Open Font License 1.1): name, test-tag id and licence file under assets/licenses. */
internal val ABOUT_FONTS = listOf(
    Triple("Exo 2", "exo2", "OFL-Exo2.txt"),
    Triple("IBM Plex Mono", "ibmplexmono", "OFL-IBMPlexMono.txt"),
    Triple("Orbitron", "orbitron", "OFL-Orbitron.txt"),
    Triple("Silkscreen", "silkscreen", "OFL-Silkscreen.txt"),
    Triple("VT323", "vt323", "OFL-VT323.txt"),
)

/**
 * About Rewind: the version, the project's links (each opened by [open] in the browser; Rewind itself never goes
 * online), the contact address, the privacy promise and the licences, with each bundled font's licence text on tap.
 * [open] returns false when nothing on the phone can handle the link, and the screen says so.
 */
@Composable
fun AboutScreen(version: String, open: (Intent) -> Boolean, onClose: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onClose)
    val tokens = RewindTheme.current.tokens
    val text = tokens.surfaceText
    var failed by remember { mutableStateOf(false) }
    var licence by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    fun go(intent: Intent) { failed = !open(intent) }

    Column(
        modifier.fillMaxSize().testTag("about").background(tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.about_title),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("about-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Rewind", color = text, fontFamily = RewindTheme.current.display, fontSize = 32.sp)
            Text(stringResource(R.string.about_version, version), color = text.copy(alpha = 0.8f), fontSize = 15.sp)
            Text(stringResource(R.string.about_tagline), Modifier.padding(top = 8.dp), color = text, fontSize = 16.sp)
        }
        if (failed) Text(
            stringResource(R.string.about_cannot_open),
            Modifier.testTag("about-error").padding(horizontal = 16.dp, vertical = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = tokens.accent, fontSize = 15.sp,
        )

        Heading(R.string.about_links)
        ABOUT_LINKS.forEach { link ->
            LinkRow(stringResource(link.label), link.url.removePrefix("https://"), link.tag) {
                go(Intent(Intent.ACTION_VIEW, link.url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE))
            }
        }

        Heading(R.string.about_contact)
        LinkRow(stringResource(R.string.about_email), ABOUT_EMAIL, "about-email") {
            go(Intent(Intent.ACTION_SENDTO, "mailto:$ABOUT_EMAIL".toUri()))
        }

        Heading(R.string.about_privacy_heading)
        Body(stringResource(R.string.about_privacy_body))

        Heading(R.string.about_licences)
        Body(stringResource(R.string.about_licence_body))
        ABOUT_FONTS.forEach { (name, id, file) ->
            LinkRow(name, stringResource(R.string.about_font_licence), "about-font-$id", external = false) {
                licence = if (licence?.startsWith(file) == true) null
                else file + "\n" + runCatching { context.assets.open("licenses/$file").bufferedReader().use { it.readText() } }.getOrDefault("")
            }
            licence?.takeIf { it.startsWith(file) }?.let { t ->
                Text(
                    t.substringAfter('\n'),
                    Modifier.testTag("about-licence-text").padding(horizontal = 16.dp, vertical = 8.dp),
                    color = text, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp,
                )
            }
        }
        Text(
            stringResource(R.string.about_copyright),
            Modifier.padding(16.dp),
            color = text.copy(alpha = 0.8f), fontSize = 14.sp,
        )
    }
}

@Composable
private fun Heading(@StringRes label: Int) = Text(
    stringResource(label),
    Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp).semantics { heading() },
    color = RewindTheme.current.tokens.surfaceText, fontWeight = FontWeight.SemiBold, fontSize = 18.sp,
)

@Composable
private fun Body(value: String) = Text(
    value, Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    color = RewindTheme.current.tokens.surfaceText, fontSize = 15.sp, lineHeight = 21.sp,
)

/** A tappable row: [label] above [detail]; [external] rows show ↗ (they leave Rewind). */
@Composable
private fun LinkRow(label: String, detail: String, tag: String, external: Boolean = true, onClick: () -> Unit) {
    val text = RewindTheme.current.tokens.surfaceText
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = text, fontSize = 17.sp)
            Text(detail, color = text.copy(alpha = 0.75f), fontSize = 13.sp)
        }
        if (external) Text("↗", Modifier.clearAndSetSemantics { }, color = text, fontSize = 17.sp)
    }
}
