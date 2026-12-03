package com.jb.voyageur.core.ui.theme

import androidx.compose.material3.Typography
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

val NotoSerif = FontFamily(
    Font(R.font.noto_serif_regular, FontWeight.Normal),
    Font(R.font.noto_serif_bold, FontWeight.Bold)
)

// Set of Material typography styles to start with, all using NotoSerif
val Typography = Typography().let { defaultTypography ->
    Typography(
        displayLarge = defaultTypography.displayLarge.copy(fontFamily = NotoSerif),
        displayMedium = defaultTypography.displayMedium.copy(fontFamily = NotoSerif),
        displaySmall = defaultTypography.displaySmall.copy(fontFamily = NotoSerif),
        headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = NotoSerif),
        headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = NotoSerif),
        headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = NotoSerif),
        titleLarge = defaultTypography.titleLarge.copy(fontFamily = NotoSerif),
        titleMedium = defaultTypography.titleMedium.copy(fontFamily = NotoSerif),
        titleSmall = defaultTypography.titleSmall.copy(fontFamily = NotoSerif),
        bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = NotoSerif),
        bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = NotoSerif),
        bodySmall = defaultTypography.bodySmall.copy(fontFamily = NotoSerif),
        labelLarge = defaultTypography.labelLarge.copy(fontFamily = NotoSerif),
        labelMedium = defaultTypography.labelMedium.copy(fontFamily = NotoSerif),
        labelSmall = defaultTypography.labelSmall.copy(fontFamily = NotoSerif)
    )
}
