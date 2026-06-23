package com.deepholistics.deepvitals.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val DeepVitalsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// Custom shapes for specific components
val BottomSheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
val CardShape = RoundedCornerShape(20.dp)
val ButtonShape = RoundedCornerShape(14.dp)
val ChipShape = RoundedCornerShape(24.dp)
val TextFieldShape = RoundedCornerShape(14.dp)
val SmallCardShape = RoundedCornerShape(12.dp)
val CircleShape = RoundedCornerShape(50)
