package com.leetlingo.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.leetlingo.app.R

// Exact Helvetica Font Family loaded directly from the bundled TTFs:
// - helvetica_regular.ttf
// - helvetica_bold.ttf
// - helvetica_bold_oblique.ttf
// - helvetica_oblique.ttf
val HelveticaFontFamily = FontFamily(
    Font(R.font.helvetica_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.helvetica_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.helvetica_bold, FontWeight.Black, FontStyle.Normal),
    Font(R.font.helvetica_oblique, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.helvetica_bold_oblique, FontWeight.Bold, FontStyle.Italic)
)

// Celebration / Hero headlines (Duolingo H1 scale)
val HelveticaHero = TextStyle(
    fontFamily = HelveticaFontFamily,
    fontWeight = FontWeight.Black,
    fontSize = 30.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.6).sp
)

// Primary section & card titles (Duolingo H2 scale)
val HelveticaTitle = TextStyle(
    fontFamily = HelveticaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 30.sp,
    letterSpacing = (-0.4).sp
)

// Card headings, option titles, tab indicators
val HelveticaSubtitle = TextStyle(
    fontFamily = HelveticaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 17.sp,
    lineHeight = 23.sp,
    letterSpacing = (-0.25).sp
)

// Crisp readable body copy (Duolingo 16–17sp rhythm)
val HelveticaBody = TextStyle(
    fontFamily = HelveticaFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 23.sp,
    letterSpacing = (-0.15).sp
)

// Eyebrow tags, stat labels, helper captions
val HelveticaSmall = TextStyle(
    fontFamily = HelveticaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = (-0.05).sp
)

// Chunky 3D button label
val HelveticaButton = TextStyle(
    fontFamily = HelveticaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 17.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.15).sp
)
