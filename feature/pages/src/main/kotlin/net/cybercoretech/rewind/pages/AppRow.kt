package net.cybercoretech.rewind.pages

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import net.cybercoretech.rewind.theme.ui.badges.badgeState

/** Size of the icon tile in an [AppRow]. */
val AppRowIconSize = 40.dp

/**
 * One app as a row: its icon tile (with its badge, from [LocalBadges]), a gap, then its name in the pack's body
 * font at 18 sp, regular weight. Shared by the List drawer and the Modules drawer so the two always match. The
 * caller adds the tap handling and padding through [modifier].
 */
@Composable
fun AppRow(
    key: AppKey,
    label: String,
    icons: IconLoader,
    modifier: Modifier = Modifier,
    textColor: Color = RewindTheme.current.tokens.surfaceText,
) {
    val badges = LocalBadges.current
    val count = if (badges.settings.enabled) badges.countOf(key) else 0
    Row(
        modifier.then(if (count > 0) Modifier.semantics { stateDescription = badgeState(count, badges.settings.content) } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BadgedImage(key, AppRowIconSize * LocalHomeScale.current.icon, icons, count)
        Spacer(Modifier.width(16.dp))
        Text(
            label, color = textColor, fontFamily = RewindTheme.current.body, fontSize = 18.sp, fontWeight = FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
