package com.example.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

// Strict enterprise shape tokens:
// Cards / sheets / dialogs: 12dp
// Buttons: 10dp
// Chips / inputs / thumbnails: 8dp
@Immutable
data class FieldSyncShapeTokens(
    val card: CornerBasedShape = RoundedCornerShape(12.dp),
    val button: CornerBasedShape = RoundedCornerShape(10.dp),
    val chip: CornerBasedShape = RoundedCornerShape(8.dp),
    val input: CornerBasedShape = RoundedCornerShape(8.dp),
    val thumbnail: CornerBasedShape = RoundedCornerShape(8.dp),
    val sheet: CornerBasedShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
)

val DefaultFieldSyncShapes = FieldSyncShapeTokens()

val FieldSyncMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(12.dp),
)
