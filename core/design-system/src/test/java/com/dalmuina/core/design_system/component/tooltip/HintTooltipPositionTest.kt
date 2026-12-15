package com.dalmuina.core.design_system.component.tooltip

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class HintTooltipPositionTest {
    private val popup = IntSize(200, 100)
    private val spacing = 8
    private val topInset = 72
    private val bottomInset = 96

    private fun offset(
        anchor: IntRect,
        window: IntSize = IntSize(360, 800),
        popup: IntSize = this.popup,
    ) = hintTooltipOffset(anchor, window, popup, topInset, bottomInset, spacing)

    @Test
    fun fitsAboveTheAnchorWhenThereIsRoom() {
        // Above: 400 - 8 - 100 = 292, which is below the top inset (72) and bottom inset limit, so it fits.
        assertEquals(IntOffset(80, 292), offset(IntRect(100, 400, 260, 440)))
    }

    @Test
    fun opensBelowWhenItDoesNotFitAbove() {
        // Above would start at 100 - 8 - 100 = -8, inside the status bar, so it goes below: 140 + 8 = 148.
        assertEquals(IntOffset(80, 148), offset(IntRect(100, 100, 260, 140)))
    }

    @Test
    fun movesUpWhenBelowWouldCrossTheBottomInset() {
        // Window 300 tall: below would start at 158 and end at 258, past 300 - 96 = 204, so it moves up to 104.
        assertEquals(IntOffset(80, 104), offset(IntRect(100, 130, 260, 150), window = IntSize(360, 300)))
    }

    @Test
    fun centresHorizontallyAndKeepsTheWindowEdges() {
        assertEquals(0, offset(IntRect(0, 400, 20, 440)).x)
        assertEquals(160, offset(IntRect(340, 400, 360, 440)).x)
    }

    @Test
    fun alignsRightEdgeWithAnchorWhenCentredWouldOverflowRight() {
        // Window 720 wide, anchor 402..688 (a FAB near the right edge), popup 640 wide.
        // Centred would start at 545 - 320 = 225 and end past 720, so the right edges line up: 688 - 640 = 48.
        assertEquals(
            48,
            hintTooltipOffset(IntRect(402, 400, 688, 440), IntSize(720, 800), IntSize(640, 100), topInset, bottomInset, spacing).x,
        )
    }

    @Test
    fun alignsLeftEdgeWithAnchorWhenCentredWouldOverflowLeft() {
        // Window 720 wide, anchor 20..100, popup 640 wide. Centred would start at 60 - 320 = -260,
        // so the left edges line up: 20.
        assertEquals(
            20,
            hintTooltipOffset(IntRect(20, 400, 100, 440), IntSize(720, 800), IntSize(640, 100), topInset, bottomInset, spacing).x,
        )
    }

    @Test
    fun keepsTheBottomAboveTheNavigationBarOfTheFullWindow() {
        // Full window 720x1280 with a 64px status bar and 96px navigation bar. Below the anchor would start at
        // 804, so the popup moves up to 1280 - 96 - 398 = 786 and its bottom sits at 1184, not at the visible height.
        val window = IntSize(720, 1280)
        val popupHeight = IntSize(600, 398)
        assertEquals(IntOffset(60, 786), hintTooltipOffset(IntRect(60, 400, 660, 800), window, popupHeight, 64, 96, spacing))
    }

    @Test
    fun movesRightOfTheLeftInsetWhenTheLeftEdgeIsReserved() {
        // Landscape with a side navigation bar: 48px reserved on the left. Anchor at 0..20 would put the popup at 0.
        assertEquals(
            48,
            hintTooltipOffset(
                IntRect(0, 400, 20, 440),
                IntSize(720, 800),
                IntSize(200, 100),
                topInset,
                bottomInset,
                spacing,
                leftInset = 48,
            ).x,
        )
    }

    @Test
    fun movesLeftOfTheRightInsetWhenTheRightEdgeIsReserved() {
        // 80px reserved on the right: the popup must end at 720 - 80 = 640, so x = 640 - 200 = 440 (not 520).
        assertEquals(
            440,
            hintTooltipOffset(
                IntRect(700, 400, 720, 440),
                IntSize(720, 800),
                IntSize(200, 100),
                topInset,
                bottomInset,
                spacing,
                rightInset = 80,
            ).x,
        )
    }

    @Test
    fun staysInsideTheSafeAreaWhenItFitsNeitherAboveNorBelow() {
        // Window 800 with 72px top and 96px bottom insets, popup 600 tall: above (-304) and below (344) both
        // cross the insets, so it is placed at the lowest safe position, 800 - 96 - 600 = 104, bottom 704.
        assertEquals(IntOffset(80, 104), offset(IntRect(100, 300, 260, 340), window = IntSize(360, 800), popup = IntSize(200, 600)))
    }
}
