package com.dalmuina.core.design_system.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dalmuina.core.design_system.R

// Add to core/design_system/src/main/res/font/ (from fonts.google.com, OFL license):
//   figtree_regular.ttf, figtree_medium.ttf, figtree_semibold.ttf, figtree_bold.ttf
//   fraunces_regular.ttf
val Figtree =
    FontFamily(
        Font(R.font.figtree_regular, FontWeight.Normal),
        Font(R.font.figtree_medium, FontWeight.Medium),
        Font(R.font.figtree_semibold, FontWeight.SemiBold),
        Font(R.font.figtree_bold, FontWeight.Bold),
    )
val Fraunces = FontFamily(Font(R.font.fraunces_regular, FontWeight.Normal))

private val defaultTypography = Typography()

val DeckFlowTypography =
    Typography(
        displayLarge = defaultTypography.displayLarge.copy(fontFamily = Figtree),
        displaySmall = defaultTypography.displaySmall.copy(fontFamily = Figtree),
        headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = Figtree),
        titleSmall = defaultTypography.titleSmall.copy(fontFamily = Figtree),
        bodySmall = defaultTypography.bodySmall.copy(fontFamily = Figtree),
        // Screen titles ("Morning routine", "Decks", "Stats")
        headlineMedium = TextStyle(fontFamily = Fraunces, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.3).sp),
        // Activity name on the card, dialog titles
        headlineSmall = TextStyle(fontFamily = Fraunces, fontSize = 26.sp, lineHeight = 32.sp),
        titleLarge = TextStyle(fontFamily = Fraunces, fontSize = 22.sp, lineHeight = 28.sp),
        // Timer 15:00 -> use with fontFeatureSettings = "tnum"
        displayMedium =
            TextStyle(
                fontFamily = Figtree,
                fontWeight = FontWeight.Medium,
                fontSize = 52.sp,
                lineHeight = 56.sp,
                letterSpacing = (-1).sp,
                fontFeatureSettings = "tnum",
            ),
        titleMedium = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
        bodyLarge = TextStyle(fontFamily = Figtree, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = Figtree, fontSize = 15.sp, lineHeight = 22.sp),
        labelLarge = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
        // "ACTIVITY", "CARDS" overlines
        labelSmall =
            TextStyle(
                fontFamily = Figtree,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 1.9.sp,
            ),
    )
