@file:OptIn(ExperimentalMaterial3Api::class)

package org.supla.android.ui.views.forms
/*
 Copyright (C) AC SOFTWARE SP. Z O.O.

 This program is free software; you can redistribute it and/or
 modify it under the terms of the GNU General Public License
 as published by the Free Software Foundation; either version 2
 of the License, or (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.supla.android.R
import org.supla.android.core.ui.theme.Distance
import org.supla.android.core.ui.theme.SuplaTheme
import org.supla.android.core.ui.theme.gray

@Composable
fun TextField(
  value: String,
  modifier: Modifier = Modifier,
  onValueChange: (String) -> Unit = { },
  onClicked: (() -> Unit)? = null,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  onKeyboardAction: KeyboardActionHandler? = null,
  textObfuscationMode: TextObfuscationMode? = null,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  isError: Boolean = false,
  textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
  singleLine: Boolean = false,
  label: @Composable (() -> Unit)? = null,
  placeholder: @Composable (() -> Unit)? = null,
  leadingIcon: @Composable (() -> Unit)? = null,
  trailingIcon: @Composable (() -> Unit)? = null,
  prefix: @Composable (() -> Unit)? = null,
  suffix: @Composable (() -> Unit)? = null,
  focusedColor: Color? = null,
  contentPadding: PaddingValues =
    if (label == null) {
      TextFieldDefaults.contentPaddingWithoutLabel()
    } else {
      TextFieldDefaults.contentPaddingWithLabel()
    }
) {
  var textFieldValue by remember { mutableStateOf(value.textFieldValueAtEnd()) }

  LaunchedEffect(value) {
    if (textFieldValue.text != value) {
      textFieldValue = value.textFieldValueAtEnd()
    }
  }

  TextField(
    value = textFieldValue,
    modifier = modifier,
    onValueChange = {
      textFieldValue = it
      if (it.text != value) {
        onValueChange(it.text)
      }
    },
    onClicked = onClicked,
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    textObfuscationMode = textObfuscationMode,
    enabled = enabled,
    readOnly = readOnly,
    isError = isError,
    textStyle = textStyle,
    singleLine = singleLine,
    label = label,
    placeholder = placeholder,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    prefix = prefix,
    suffix = suffix,
    focusedColor = focusedColor,
    contentPadding = contentPadding
  )
}

@Composable
fun TextField(
  value: TextFieldValue,
  modifier: Modifier = Modifier,
  onValueChange: (TextFieldValue) -> Unit = { },
  onClicked: (() -> Unit)? = null,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  onKeyboardAction: KeyboardActionHandler? = null,
  textObfuscationMode: TextObfuscationMode? = null,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  isError: Boolean = false,
  textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
  singleLine: Boolean = false,
  label: @Composable (() -> Unit)? = null,
  placeholder: @Composable (() -> Unit)? = null,
  leadingIcon: @Composable (() -> Unit)? = null,
  trailingIcon: @Composable (() -> Unit)? = null,
  prefix: @Composable (() -> Unit)? = null,
  suffix: @Composable (() -> Unit)? = null,
  focusedColor: Color? = null,
  contentPadding: PaddingValues =
    if (label == null) {
      TextFieldDefaults.contentPaddingWithoutLabel()
    } else {
      TextFieldDefaults.contentPaddingWithLabel()
    }
) {
  val colors = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    disabledContainerColor = MaterialTheme.colorScheme.surface,
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
    disabledTextColor = MaterialTheme.colorScheme.outline,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorCursorColor = MaterialTheme.colorScheme.error,
    errorIndicatorColor = Color.Transparent,
    unfocusedTrailingIconColor = MaterialTheme.colorScheme.gray,
    focusedTrailingIconColor = MaterialTheme.colorScheme.gray
  )
  val cursorColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground

  val shape = RoundedCornerShape(dimensionResource(id = R.dimen.radius_default))
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()

  if (onClicked != null) {
    LaunchedEffect(interactionSource) {
      interactionSource.interactions.collect {
        if (it is PressInteraction.Press) {
          onClicked()
        }
      }
    }
  }

  val borderColor = when {
    isError -> MaterialTheme.colorScheme.error
    isFocused && focusedColor != null -> focusedColor
    else -> colorResource(id = R.color.gray_lighter)
  }
  val textColor = when {
    enabled -> MaterialTheme.colorScheme.onBackground
    else -> MaterialTheme.colorScheme.outline
  }

  val fieldState = remember { TextFieldState(value.text, value.selection) }
  var lastReportedValue by remember { mutableStateOf(value) }
  val currentOnValueChange by rememberUpdatedState(onValueChange)

  LaunchedEffect(fieldState, value) {
    if (value != lastReportedValue) {
      if (fieldState.text.toString() != value.text || fieldState.selection != value.selection) {
        fieldState.edit {
          if (toString() != value.text) {
            replace(0, length, value.text)
          }
          selection = value.selection
        }
      }
      lastReportedValue = value
    }

    snapshotFlow {
      TextFieldValue(fieldState.text.toString(), fieldState.selection, fieldState.composition)
    }.collect {
      if (it != lastReportedValue) {
        lastReportedValue = it
        currentOnValueChange(it)
      }
    }
  }

  val fieldModifier = modifier
    .background(MaterialTheme.colorScheme.surface, shape)
    .border(width = 1.dp, color = borderColor, shape = shape)
  val fieldTextStyle = textStyle.merge(TextStyle(color = textColor))
  val cursorBrush = SolidColor(cursorColor)
  val lineLimits = if (singleLine || textObfuscationMode != null) {
    TextFieldLineLimits.SingleLine
  } else {
    TextFieldLineLimits.MultiLine()
  }
  val decorator = TextFieldDefaults.decorator(
    state = fieldState,
    enabled = enabled,
    lineLimits = lineLimits,
    outputTransformation = null,
    interactionSource = interactionSource,
    label = label?.let { content -> { content() } },
    placeholder = placeholder,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    prefix = prefix,
    suffix = suffix,
    isError = isError,
    colors = colors,
    contentPadding = contentPadding,
    container = {
      TextFieldDefaults.Container(
        enabled = enabled,
        isError = isError,
        interactionSource = interactionSource,
        colors = colors,
        shape = shape
      )
    }
  )

  if (textObfuscationMode == null) {
    BasicTextField(
      state = fieldState,
      modifier = fieldModifier,
      enabled = enabled,
      readOnly = readOnly,
      textStyle = fieldTextStyle,
      keyboardOptions = keyboardOptions,
      onKeyboardAction = onKeyboardAction,
      lineLimits = lineLimits,
      interactionSource = interactionSource,
      cursorBrush = cursorBrush,
      decorator = decorator
    )
  } else {
    BasicSecureTextField(
      state = fieldState,
      modifier = fieldModifier,
      enabled = enabled,
      readOnly = readOnly,
      textStyle = fieldTextStyle,
      keyboardOptions = keyboardOptions,
      onKeyboardAction = onKeyboardAction,
      interactionSource = interactionSource,
      cursorBrush = cursorBrush,
      decorator = decorator,
      textObfuscationMode = textObfuscationMode
    )
  }
}

private fun String.textFieldValueAtEnd() =
  TextFieldValue(text = this, selection = TextRange(length))

@Preview
@Composable
private fun Preview() {
  SuplaTheme {
    Column(verticalArrangement = Arrangement.spacedBy(Distance.default)) {
      TextField("Without label")
      TextField("With label", label = { Text("Label") })
      TextField("Disabled", enabled = false)
    }
  }
}
