package com.dalmuina.core.design_system.component.tooltip

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

/**
 * Where a hint tooltip opens, in the coordinates of the window that holds the anchor. [windowSize] is that
 * full window, and the insets are the system bars that overlap it.
 *
 * Horizontally it is centred on the anchor when that fits. If the centred popup would overflow the right side
 * of the safe area, its right edge is aligned with the anchor's right edge. If it would overflow the left side,
 * its left edge is aligned with the anchor's left edge. The result is then clamped to the safe area.
 *
 * Vertically it opens above the anchor when it fits below [topInset]. Otherwise it opens below the anchor and
 * moves up as needed so that its bottom stays above [bottomInset]. If it fits neither way, it is placed at the
 * lowest position that keeps it below [topInset], which is inside the safe area whenever the popup fits in it.
 */
internal fun hintTooltipOffset(
    anchor: IntRect,
    windowSize: IntSize,
    popupSize: IntSize,
    topInset: Int,
    bottomInset: Int,
    spacing: Int,
    leftInset: Int = 0,
    rightInset: Int = 0,
): IntOffset {
    val safeRight = windowSize.width - rightInset
    val centredX = anchor.left + anchor.width / 2 - popupSize.width / 2
    val alignedX =
        when {
            centredX + popupSize.width > safeRight -> anchor.right - popupSize.width
            centredX < leftInset -> anchor.left
            else -> centredX
        }
    val x = alignedX.coerceAtMost(safeRight - popupSize.width).coerceAtLeast(leftInset)

    val aboveY = anchor.top - spacing - popupSize.height
    val y =
        if (aboveY >= topInset) {
            aboveY
        } else {
            val belowY = anchor.bottom + spacing
            val lowestY = windowSize.height - bottomInset - popupSize.height
            belowY.coerceAtMost(lowestY).coerceAtLeast(topInset)
        }
    return IntOffset(x, y)
}
