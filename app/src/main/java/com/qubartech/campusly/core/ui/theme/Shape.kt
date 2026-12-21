package com.qubartech.campusly.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),   // chips, small badges
    small      = RoundedCornerShape(10.dp),  // text fields, small cards
    medium     = RoundedCornerShape(16.dp),  // most cards, dialogs
    large      = RoundedCornerShape(24.dp),  // bottom sheets, hero cards
    extraLarge = RoundedCornerShape(32.dp)   // nav bar, full-bleed panels
)
