package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BADGE_COLORS
import net.cybercoretech.rewind.model.BadgeContent
import net.cybercoretech.rewind.model.BadgeLook
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.BadgeShape
import net.cybercoretech.rewind.model.BadgeSize
import net.cybercoretech.rewind.model.BadgeType
import net.cybercoretech.rewind.model.Corner
import net.cybercoretech.rewind.model.RetroLook
import net.cybercoretech.rewind.onboarding.rememberOnResume
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.BadgeFrame
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.badges.BadgeEnv
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges

private val PREVIEW_COUNTS = listOf(1, 7, 128)
private val PREVIEW_ICON = 56.dp
internal val COLOR_NAMES = listOf(
    R.string.badges_color_pink, R.string.badges_color_cyan, R.string.badges_color_purple, R.string.badges_color_green,
    R.string.badges_color_yellow, R.string.badges_color_red, R.string.badges_color_white,
)

/** Row tag for [value] in [group]: `badges-<group>-<value>`, the enum name in lower case with dashes. */
private fun tag(group: String, value: Enum<*>) = "badges-$group-${value.name.lowercase().replace('_', '-')}"

/**
 * The badge settings, with a live preview of one icon at 1, 7 and 128 waiting. Stateless: each change is a transform
 * handed to [onApply]; [onClose] (or Back) leaves. Options that cannot apply are hidden: everything but the switch
 * while badges are off, the colour and shape rows unless the look is custom, the retro rows unless it is retro,
 * and the corner rows for the ring and under-bar.
 */
@Composable
fun BadgeSettingsScreen(
    settings: BadgeSettings,
    onApply: ((BadgeSettings) -> BadgeSettings) -> Unit,
    onClose: () -> Unit,
    icons: IconLoader,
    modifier: Modifier = Modifier,
    isListenerEnabled: (() -> Boolean)? = null,
    onOpenListenerSettings: (() -> Unit)? = null,
    highlight: String? = null,
) {
    BackHandler(onBack = onClose)
    val text = RewindTheme.current.tokens.surfaceText
    Column(
        modifier.fillMaxSize().testTag("badge-settings").background(RewindTheme.current.tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_badges),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("badges-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        Preview(settings, icons)
        SettingBlock("badges-show", highlight) {
            SwitchRow(R.string.badges_show, "badges-enabled", settings.enabled) { on -> onApply { it.copy(enabled = on) } }
        }
        if (settings.enabled) BadgeOptions(settings, onApply, highlight)
        if (isListenerEnabled != null && onOpenListenerSettings != null) SettingBlock("previews", highlight) {
            PreviewsRow(isListenerEnabled, onOpenListenerSettings)
        }
        ResetSectionButton(
            section = stringResource(R.string.settings_section_badges),
            changes = listOf(
                stringResource(R.string.badges_show), stringResource(R.string.badges_content), stringResource(R.string.badges_look),
                stringResource(R.string.badges_type), stringResource(R.string.badges_size),
            ),
        ) { onApply { BadgeSettings() } }
    }
}

/** Notification previews: whether Rewind may read notifications, and the system page where that is changed. */
@Composable
private fun PreviewsRow(isListenerEnabled: () -> Boolean, onOpen: () -> Unit) {
    val text = RewindTheme.current.tokens.surfaceText
    val on by rememberOnResume(isListenerEnabled)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("settings-previews")
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.settings_previews), Modifier.weight(1f), color = text, fontSize = 16.sp)
        Text(
            stringResource(if (on) R.string.settings_previews_on else R.string.settings_previews_off),
            Modifier.testTag("settings-previews-state"), color = text.copy(alpha = 0.75f), fontSize = 16.sp,
        )
    }
}

/** Everything but the switch: shown only while badges are on. */
@Composable
private fun BadgeOptions(settings: BadgeSettings, onApply: ((BadgeSettings) -> BadgeSettings) -> Unit, highlight: String?) {
    SettingBlock("badges-content", highlight) {
        Section(R.string.badges_content)
        listOf(BadgeContent.DOT to R.string.badges_content_dot, BadgeContent.NUMBER to R.string.badges_content_number, BadgeContent.GROWS to R.string.badges_content_grows)
            .forEach { (v, label) -> Choice(label, tag("content", v), settings.content == v) { onApply { it.copy(content = v) } } }
    }

    SettingBlock("badges-look", highlight) {
        Section(R.string.badges_look)
        listOf(BadgeLook.PACK to R.string.badges_look_pack, BadgeLook.HEAT to R.string.badges_look_heat, BadgeLook.CUSTOM to R.string.badges_look_custom, BadgeLook.RETRO to R.string.badges_look_retro)
            .forEach { (v, label) -> Choice(label, tag("look", v), settings.look == v) { onApply { it.copy(look = v) } } }
    }
    if (settings.look == BadgeLook.CUSTOM) {
        Section(R.string.badges_colour)
        BADGE_COLORS.forEachIndexed { i, hex ->
            Swatch(COLOR_NAMES[i], hex, settings.customColor.equals(hex, ignoreCase = true)) { onApply { it.copy(customColor = hex) } }
        }
        Section(R.string.badges_shape)
        listOf(BadgeShape.CIRCLE to R.string.badges_shape_circle, BadgeShape.SQUARE to R.string.badges_shape_square, BadgeShape.HEXAGON to R.string.badges_shape_hexagon, BadgeShape.DIAMOND to R.string.badges_shape_diamond)
            .forEach { (v, label) -> Choice(label, tag("shape", v), settings.customShape == v) { onApply { it.copy(customShape = v) } } }
    }
    if (settings.look == BadgeLook.RETRO) {
        Section(R.string.badges_retro)
        listOf(RetroLook.LED to R.string.badges_retro_led, RetroLook.BRACKET to R.string.badges_retro_bracket, RetroLook.PIXEL to R.string.badges_retro_pixel)
            .forEach { (v, label) -> Choice(label, tag("retro", v), settings.retro == v) { onApply { it.copy(retro = v) } } }
    }

    SettingBlock("badges-type", highlight) {
        Section(R.string.badges_type)
        listOf(BadgeType.BUBBLE to R.string.badges_type_bubble, BadgeType.RING to R.string.badges_type_ring, BadgeType.RIBBON to R.string.badges_type_ribbon, BadgeType.UNDERBAR to R.string.badges_type_underbar)
            .forEach { (v, label) -> Choice(label, tag("type", v), settings.type == v) { onApply { it.copy(type = v) } } }
    }

    SettingBlock("badges-size", highlight) {
        Section(R.string.badges_size)
        listOf(BadgeSize.SMALL to R.string.badges_size_small, BadgeSize.MEDIUM to R.string.badges_size_medium, BadgeSize.LARGE to R.string.badges_size_large)
            .forEach { (v, label) -> Choice(label, tag("size", v), settings.size == v) { onApply { it.copy(size = v) } } }
    }

    if (settings.type == BadgeType.BUBBLE || settings.type == BadgeType.RIBBON) {
        Section(R.string.badges_corner)
        listOf(Corner.TOP_LEFT to R.string.badges_corner_top_left, Corner.TOP_RIGHT to R.string.badges_corner_top_right, Corner.BOTTOM_LEFT to R.string.badges_corner_bottom_left, Corner.BOTTOM_RIGHT to R.string.badges_corner_bottom_right)
            .forEach { (v, label) -> Choice(label, tag("corner", v), settings.corner == v) { onApply { it.copy(corner = v) } } }
    }
}

/** Rewind's own icon three times, with 1, 7 and 128 waiting, drawn exactly as the home screen would. */
@Composable
private fun Preview(settings: BadgeSettings, icons: IconLoader) {
    val key = AppKey(LocalContext.current.packageName, "net.cybercoretech.rewind.MainActivity", 0)
    CompositionLocalProvider(LocalBadges provides BadgeEnv(settings) { 0 }) {
        Row(
            Modifier.fillMaxWidth().testTag("badges-preview").padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PREVIEW_COUNTS.forEach { n -> BadgeFrame(n, PREVIEW_ICON) { AppImage(key, PREVIEW_ICON, icons) } }
        }
    }
}

@Composable
internal fun Swatch(name: Int, hex: String, selected: Boolean, tag: String = "badges-color-${hex.removePrefix("#").lowercase()}", onSelect: () -> Unit) {
    val colour = Color(0xFF000000L or hex.substring(1).toLong(16))
    Row(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(tag)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Box(Modifier.size(20.dp).background(colour, CircleShape).border(1.dp, RewindTheme.current.tokens.surfaceText.copy(alpha = 0.4f), CircleShape))
        Text(stringResource(name), color = RewindTheme.current.tokens.surfaceText, fontSize = 16.sp)
    }
}

/** The Settings row's value: "Off", or what the badge shows and its look, e.g. "Grows with count · Theme pack". */
@Composable
internal fun badgesSummary(s: BadgeSettings): String {
    if (!s.enabled) return stringResource(R.string.settings_previews_off)
    val content = stringResource(
        when (s.content) {
            BadgeContent.DOT -> R.string.badges_content_dot
            BadgeContent.NUMBER -> R.string.badges_content_number
            BadgeContent.GROWS -> R.string.badges_content_grows
        },
    )
    val look = stringResource(
        when (s.look) {
            BadgeLook.PACK -> R.string.badges_look_pack
            BadgeLook.HEAT -> R.string.badges_look_heat
            BadgeLook.CUSTOM -> R.string.badges_look_custom
            BadgeLook.RETRO -> R.string.badges_look_retro
        },
    )
    return stringResource(R.string.badges_summary, content, look)
}
