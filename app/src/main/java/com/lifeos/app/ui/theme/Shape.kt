package com.lifeos.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object LifeOSRadius {
    val small = 14.dp
    val medium = 18.dp
    val large = 24.dp
    val xlarge = 30.dp

    /** Full-width bottom sheet / capture surface radius. */
    val sheet = 34.dp
    val pill = 50.dp
}

val LifeOSShapes = Shapes(
    extraSmall = RoundedCornerShape(LifeOSRadius.small),
    small = RoundedCornerShape(LifeOSRadius.medium),
    medium = RoundedCornerShape(LifeOSRadius.large),
    large = RoundedCornerShape(LifeOSRadius.xlarge),
    extraLarge = RoundedCornerShape(LifeOSRadius.sheet),
)

fun lifeOSRounded(radius: androidx.compose.ui.unit.Dp): RoundedCornerShape = RoundedCornerShape(radius)
