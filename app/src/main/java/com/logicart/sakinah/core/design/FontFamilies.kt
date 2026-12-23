package com.logicart.sakinah.core.design

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.logicart.sakinah.R

// Arabic fonts (per LogicArt Brand Book)
val CairoFamily = FontFamily(
    Font(R.font.cairo_bold, weight = FontWeight.Bold),
    Font(R.font.cairo_bold, weight = FontWeight.SemiBold)
)

val TajawalFamily = FontFamily(
    Font(R.font.tajawal_regular, weight = FontWeight.Normal),
    Font(R.font.tajawal_medium, weight = FontWeight.Medium)
)

// English fonts (per LogicArt Brand Book)
val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk_semibold, weight = FontWeight.SemiBold),
    Font(R.font.space_grotesk_semibold, weight = FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, weight = FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, weight = FontWeight.Medium)
)

// Quran font (preserved from Phase 3A)
val QuranFontFamily = FontFamily(
    Font(R.font.amiri_quran, weight = FontWeight.Normal)
)
