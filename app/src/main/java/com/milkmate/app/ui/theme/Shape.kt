package com.milkmate.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val MilkMateShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/** Consistent 4dp-based spacing system used across every screen. */
object Spacing {
    val xxs = 4.dp
    val xs = 6.dp
    val sm = 10.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
    val xxl = 40.dp
}

/** Shared elevation values for the "professional shadow" look. */
object Elevation {
    val card = 6.dp
    val raised = 12.dp
    val bar = 8.dp
}
