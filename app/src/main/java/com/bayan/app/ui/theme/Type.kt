package com.bayan.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bayan.app.R

val TajawalFamily = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_bold, FontWeight.Bold),
)

val ScheherazadeFamily = FontFamily(
    Font(R.font.scheherazade_new_regular, FontWeight.Normal),
    Font(R.font.scheherazade_new_bold, FontWeight.Bold),
)

val BayanTypography = Typography(
    displayLarge  = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Bold,   fontSize = 52.sp),
    displayMedium = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Bold,   fontSize = 36.sp),
    headlineLarge = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Bold,   fontSize = 24.sp),
    headlineMedium= TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Bold,   fontSize = 20.sp),
    headlineSmall = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Bold,   fontSize = 18.sp),
    titleLarge    = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Bold,   fontSize = 18.sp),
    titleMedium   = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Bold,   fontSize = 16.sp),
    titleSmall    = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodyLarge     = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp),
    bodyMedium    = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall     = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge    = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    labelMedium   = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp),
    labelSmall    = TextStyle(fontFamily = TajawalFamily, fontWeight = FontWeight.Normal, fontSize = 10.sp),
)
