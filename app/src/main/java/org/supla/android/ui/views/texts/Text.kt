package org.supla.android.ui.views.texts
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

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import org.supla.android.core.shared.invoke
import org.supla.core.shared.infrastructure.LocalizedString

@Composable
fun HeadlineLarge(
  stringRes: Int,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  maxLines: Int = Int.MAX_VALUE
) =
  HeadlineLarge(
    text = stringResource(stringRes),
    modifier = modifier,
    color = color,
    maxLines = maxLines
  )

@Composable
fun HeadlineLarge(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  maxLines: Int = Int.MAX_VALUE
) =
  Text(
    text = text,
    style = MaterialTheme.typography.headlineLarge,
    color = color,
    modifier = modifier,
    maxLines = maxLines
  )

@Composable
fun HeadlineMedium(
  stringRes: Int,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  maxLines: Int = Int.MAX_VALUE,
  textAlign: TextAlign? = null
) =
  HeadlineMedium(
    text = stringResource(stringRes),
    modifier = modifier,
    color = color,
    maxLines = maxLines,
    textAlign = textAlign
  )

@Composable
fun HeadlineMedium(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  maxLines: Int = Int.MAX_VALUE,
  textAlign: TextAlign? = null
) =
  Text(
    text = text,
    style = MaterialTheme.typography.headlineMedium,
    color = color,
    modifier = modifier,
    maxLines = maxLines,
    textAlign = textAlign
  )

@Composable
fun HeadlineSmall(
  stringRes: Int,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  maxLines: Int = Int.MAX_VALUE,
  overflow: TextOverflow = TextOverflow.Ellipsis,
  textAlign: TextAlign? = null
) =
  HeadlineSmall(
    text = stringResource(stringRes),
    color = color,
    modifier = modifier,
    maxLines = maxLines,
    overflow = overflow,
    textAlign = textAlign
  )

@Composable
fun HeadlineSmall(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  maxLines: Int = Int.MAX_VALUE,
  overflow: TextOverflow = TextOverflow.Ellipsis,
  textAlign: TextAlign? = null
) =
  Text(
    text = text,
    style = MaterialTheme.typography.headlineSmall,
    color = color,
    modifier = modifier,
    maxLines = maxLines,
    overflow = overflow,
    textAlign = textAlign
  )

@Composable
fun LabelLarge(
  @StringRes stringRes: Int,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Start
) =
  LabelLarge(text = stringResource(id = stringRes), color = color, textAlign = textAlign, modifier = modifier)

@Composable
fun LabelLarge(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Start
) =
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = color,
    textAlign = textAlign,
    modifier = modifier
  )

@Composable
fun LabelMedium(
  @StringRes stringRes: Int,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign? = null,
  overflow: TextOverflow = TextOverflow.Ellipsis,
  maxLines: Int = Int.MAX_VALUE
) =
  LabelMedium(
    text = stringResource(id = stringRes),
    modifier = modifier,
    color = color,
    textAlign = textAlign,
    overflow = overflow,
    maxLines = maxLines
  )

@Composable
fun LabelMedium(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign? = null,
  overflow: TextOverflow = TextOverflow.Ellipsis,
  maxLines: Int = Int.MAX_VALUE
) =
  Text(
    text = text,
    style = MaterialTheme.typography.labelMedium,
    color = color,
    textAlign = textAlign,
    modifier = modifier,
    overflow = overflow,
    maxLines = maxLines
  )

@Composable
fun TitleLarge(
  @StringRes stringRes: Int,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Start,
  overflow: TextOverflow = TextOverflow.Clip,
  maxLines: Int = Int.MAX_VALUE
) =
  TitleLarge(
    text = stringResource(id = stringRes),
    modifier = modifier,
    color = color,
    textAlign = textAlign,
    overflow = overflow,
    maxLines = maxLines,
  )

@Composable
fun TitleLarge(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Start,
  overflow: TextOverflow = TextOverflow.Clip,
  maxLines: Int = Int.MAX_VALUE
) =
  Text(
    text = text,
    modifier = modifier,
    style = MaterialTheme.typography.titleLarge,
    color = color,
    textAlign = textAlign,
    overflow = overflow,
    maxLines = maxLines
  )

@Composable
fun TitleMedium(@StringRes stringRes: Int, color: Color = MaterialTheme.colorScheme.onSurface, textAlign: TextAlign = TextAlign.Start) =
  TitleMedium(text = stringResource(id = stringRes), color = color, textAlign = textAlign)

@Composable
fun TitleMedium(text: String, color: Color = MaterialTheme.colorScheme.onSurface, textAlign: TextAlign = TextAlign.Start) =
  Text(
    text = text,
    style = MaterialTheme.typography.titleMedium,
    color = color,
    textAlign = textAlign
  )

@Composable
fun TitleSmall(@StringRes stringRes: Int, color: Color = MaterialTheme.colorScheme.onSurface, textAlign: TextAlign = TextAlign.Start) =
  TitleSmall(text = stringResource(id = stringRes), color = color, textAlign = textAlign)

@Composable
fun TitleSmall(text: String, color: Color = MaterialTheme.colorScheme.onSurface, textAlign: TextAlign = TextAlign.Start) =
  Text(
    text = text,
    style = MaterialTheme.typography.titleSmall,
    color = color,
    textAlign = textAlign
  )

@Composable
fun BodyLarge(
  stringRes: Int,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Center,
  overflow: TextOverflow = TextOverflow.Clip,
  maxLines: Int = Int.MAX_VALUE
) =
  BodyLarge(
    text = stringResource(id = stringRes),
    color = color,
    textAlign = textAlign,
    overflow = overflow,
    maxLines = maxLines
  )

@Composable
fun BodyLarge(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Center,
  overflow: TextOverflow = TextOverflow.Clip,
  maxLines: Int = Int.MAX_VALUE
) =
  Text(
    text = text,
    modifier = modifier,
    style = MaterialTheme.typography.bodyLarge,
    color = color,
    textAlign = textAlign,
    overflow = overflow,
    maxLines = maxLines
  )

@Composable
fun BodyMedium(
  stringRes: Int,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Center
) =
  BodyMedium(
    text = stringResource(id = stringRes),
    modifier = modifier,
    color = color,
    textAlign = textAlign
  )

@Composable
fun BodyMedium(
  localizedString: LocalizedString,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Center
) =
  BodyMedium(
    text = localizedString(LocalContext.current),
    color = color,
    textAlign = textAlign,
    modifier = modifier
  )

@Composable
fun BodyMedium(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Center
) =
  Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = color,
    textAlign = textAlign,
    modifier = modifier
  )

@Composable
fun BodySmall(
  stringRes: Int,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Center
) =
  BodySmall(
    text = stringResource(stringRes),
    modifier = modifier,
    color = color,
    textAlign = textAlign
  )

@Composable
fun BodySmall(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.onSurface,
  textAlign: TextAlign = TextAlign.Center
) =
  Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = color,
    textAlign = textAlign,
    modifier = modifier
  )
