package com.jb.voyageur.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jb.voyageur.R

val Luminari = FontFamily(
    Font(R.font.luminari)
)

val HeuresDraconiques = FontFamily(
    Font(R.font.heures_draconiques, FontWeight.Normal)
)

// Set of Material typography styles to start with, all using FontFamily.Serif
val Typography = Typography().let { defaultTypography ->
    Typography(
        displayLarge = defaultTypography.displayLarge.copy(fontFamily = FontFamily.Serif),
        displayMedium = defaultTypography.displayMedium.copy(fontFamily = FontFamily.Serif),
        displaySmall = defaultTypography.displaySmall.copy(fontFamily = FontFamily.Serif),
        headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = FontFamily.Serif),
        headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = FontFamily.Serif),
        headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = FontFamily.Serif),
        titleLarge = defaultTypography.titleLarge.copy(fontFamily = FontFamily.Serif),
        titleMedium = defaultTypography.titleMedium.copy(fontFamily = FontFamily.Serif),
        titleSmall = defaultTypography.titleSmall.copy(fontFamily = FontFamily.Serif),
        bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = FontFamily.Serif),
        bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = FontFamily.Serif),
        bodySmall = defaultTypography.bodySmall.copy(fontFamily = FontFamily.Serif),
        labelLarge = defaultTypography.labelLarge.copy(fontFamily = FontFamily.Serif),
        labelMedium = defaultTypography.labelMedium.copy(fontFamily = FontFamily.Serif),
        labelSmall = defaultTypography.labelSmall.copy(fontFamily = FontFamily.Serif)
    )
}
