package com.lyrismet.incadent.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyrismet.incadent.core.designsystem.AppPalette
import com.lyrismet.incadent.core.designsystem.AppShapes
import com.lyrismet.incadent.core.designsystem.interFontFamily

private const val DIMMED_ALPHA = 0.5f

/**
 * a short code typed into separate cells (a room code) - one hidden field takes the keys, the cells only draw it.
 * [dividerAfter] puts a dash after that many cells so a code reads in two halves, [error] outlines the filled cells.
 */
@Composable
fun AppCodeCells(
    code: String,
    length: Int,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    dividerAfter: Int? = null,
    enabled: Boolean = true,
    error: Boolean = false,
    onDone: () -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        // the cursor always sits after the last character, the cells have no caret of their own to move
        value = TextFieldValue(code, TextRange(code.length)),
        onValueChange = { onChange(it.text) },
        modifier = modifier.fillMaxWidth().focusRequester(focus),
        enabled = enabled,
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else DIMMED_ALPHA),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(length) { index ->
                    if (dividerAfter != null && index == dividerAfter) CodeDash()
                    CodeCell(code.getOrNull(index), active = enabled && index == code.length, error = error)
                }
            }
        },
    )
}

@Composable
private fun RowScope.CodeCell(
    char: Char?,
    active: Boolean,
    error: Boolean,
) {
    val border =
        when {
            active -> AppPalette.Gold
            error && char != null -> AppPalette.MaroonBright.copy(alpha = 0.6f)
            else -> AppPalette.Border
        }
    Box(
        modifier =
            Modifier
                .weight(1f)
                .height(52.dp)
                .appCard(AppShapes.Field, AppPalette.Background, border),
        contentAlignment = Alignment.Center,
    ) {
        if (char != null) {
            Text(
                text = char.toString(),
                style = TextStyle(fontFamily = interFontFamily(), fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
                color = AppPalette.TextHeading,
            )
        } else if (active) {
            Box(Modifier.size(width = 1.5.dp, height = 22.dp).background(AppPalette.Gold))
        }
    }
}

@Composable
private fun CodeDash() {
    Box(Modifier.width(8.dp).height(2.dp).background(AppPalette.Border))
}
