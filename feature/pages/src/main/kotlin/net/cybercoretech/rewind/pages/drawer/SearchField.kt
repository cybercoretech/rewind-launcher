package net.cybercoretech.rewind.pages.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import net.cybercoretech.rewind.theme.ui.RewindTheme
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.pages.R

/** The drawer's search box. The IME action (Search) reports [onSearch]; the field is labelled "Search apps". */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = FocusRequester(),
) {
    val label = stringResource(R.string.drawer_search_label)
    val textColor = RewindTheme.current.tokens.surfaceText
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = TextStyle(color = textColor, fontFamily = RewindTheme.current.body, fontSize = 18.sp),
        cursorBrush = SolidColor(textColor),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).focusRequester(focusRequester)
            .testTag("drawer-search").semantics { contentDescription = label },
        decorationBox = { field ->
            Box(Modifier.fillMaxWidth().background(textColor.copy(alpha = 0.12f), RoundedCornerShape(24.dp)).padding(horizontal = 20.dp, vertical = 12.dp)) {
                if (query.isEmpty()) Text(stringResource(R.string.drawer_search_hint), color = textColor.copy(alpha = 0.75f), fontSize = 18.sp)
                field()
            }
        },
    )
}
