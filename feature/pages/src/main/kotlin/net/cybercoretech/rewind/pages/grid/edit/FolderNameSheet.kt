package net.cybercoretech.rewind.pages.grid.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.FOLDER_NAME_MAX
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme

/**
 * A folder's name box over a scrim: starts at [initial], capped at [FOLDER_NAME_MAX]; Save (disabled while blank)
 * hands [onSave] the trimmed text. Back, Cancel or the scrim call [onDismiss].
 */
@Composable
internal fun FolderNameSheet(title: String, initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    var text by remember { mutableStateOf(initial.take(FOLDER_NAME_MAX)) }
    val tokens = RewindTheme.current.tokens
    val closeLabel = stringResource(R.string.grid_cancel)
    Box(Modifier.fillMaxSize().consumeNestedScrollLeftovers(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().background(tokens.background.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        PackPanel(Modifier.testTag("folder-name-sheet").padding(24.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(16.dp)) {
                PanelTitle(title)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(FOLDER_NAME_MAX) },
                    label = { Text(stringResource(R.string.grid_folder_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("folder-name-field"),
                )
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("folder-name-cancel")) { Text(stringResource(R.string.grid_cancel)) }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { onSave(text.trim()) },
                        enabled = text.isNotBlank(),
                        modifier = Modifier.testTag("folder-name-save"),
                    ) { Text(stringResource(R.string.grid_save)) }
                }
            }
        }
    }
}
