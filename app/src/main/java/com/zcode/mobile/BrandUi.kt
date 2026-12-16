package com.zcode.mobile

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal const val BrandMarkAspect = 615f / 472f
internal val BrandMarkHeight = 22.dp
internal val BrandMarkWidth = BrandMarkHeight * BrandMarkAspect
internal val BrandGap = 6.dp
internal val BrandWordmarkFontSize = 19.sp
internal val BrandWordmarkLineHeight = 22.sp
internal val BrandFontFamily = FontFamily(Font(R.font.space_grotesk_bold, weight = FontWeight.Bold))
internal val BrandWordmarkStyle = TextStyle(
    fontFamily = BrandFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = BrandWordmarkFontSize,
    lineHeight = BrandWordmarkLineHeight,
    letterSpacing = 0.sp,
)
