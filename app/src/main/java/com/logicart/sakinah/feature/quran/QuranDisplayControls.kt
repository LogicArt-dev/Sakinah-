package com.logicart.sakinah.feature.quran

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.QuranFontChoice
import com.logicart.sakinah.core.quran.WordSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranDisplaySettingsSection(
    fontFamily: QuranFontChoice,
    wordSpacing: WordSpacing,
    onSelectFontFamily: (QuranFontChoice) -> Unit,
    onSelectWordSpacing: (WordSpacing) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakinahThemeExt.colors

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.quran_font_family),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = colors.muted
        )
        Spacer(modifier = Modifier.height(8.dp))
        val fontOptions = listOf(
            QuranFontChoice.AMIRI to stringResource(R.string.quran_font_amiri),
            QuranFontChoice.SYSTEM to stringResource(R.string.quran_font_system)
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("quran_font_family_segmented")
        ) {
            fontOptions.forEachIndexed { index, (choice, label) ->
                SegmentedButton(
                    selected = fontFamily == choice,
                    onClick = { onSelectFontFamily(choice) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = fontOptions.size
                    ),
                    modifier = Modifier.testTag("quran_font_option_${choice.name.lowercase()}")
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.quran_word_spacing),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = colors.muted
        )
        Spacer(modifier = Modifier.height(8.dp))
        val spacingOptions = listOf(
            WordSpacing.TIGHT to stringResource(R.string.quran_spacing_tight),
            WordSpacing.NORMAL to stringResource(R.string.quran_spacing_normal),
            WordSpacing.WIDE to stringResource(R.string.quran_spacing_wide)
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("quran_word_spacing_segmented")
        ) {
            spacingOptions.forEachIndexed { index, (spacing, label) ->
                SegmentedButton(
                    selected = wordSpacing == spacing,
                    onClick = { onSelectWordSpacing(spacing) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = spacingOptions.size
                    ),
                    modifier = Modifier.testTag("quran_spacing_option_${spacing.name.lowercase()}")
                ) {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
