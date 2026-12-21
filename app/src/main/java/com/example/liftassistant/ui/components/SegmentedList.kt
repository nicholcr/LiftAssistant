package com.example.liftassistant.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Shape for one row of a list drawn as a single rounded group with small gaps between rows:
 * the first row has large top corners, the last large bottom corners, the rest small corners.
 */
fun segmentShape(index: Int, count: Int): Shape {
    val outer = 20.dp
    val inner = 4.dp
    return RoundedCornerShape(
        topStart = if (index == 0) outer else inner,
        topEnd = if (index == 0) outer else inner,
        bottomStart = if (index == count - 1) outer else inner,
        bottomEnd = if (index == count - 1) outer else inner
    )
}

/** The gap between rows of a segmented list. */
val SegmentGap = 2.dp
