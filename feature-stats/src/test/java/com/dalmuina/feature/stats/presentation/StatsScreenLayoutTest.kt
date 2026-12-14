package com.dalmuina.feature.stats.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.feature.stats.R
import com.dalmuina.feature.stats.model.CardOptionUi
import com.dalmuina.feature.stats.model.MonthHeatmapDayUi
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val CONTAINER_TAG = "stats_container"

/** March 2026 starts on a Sunday and has 31 days, so it spans six calendar rows. */
private const val YEAR = 2026
private const val MONTH = 3
private const val DAYS_IN_MONTH = 31

/** Day numbers of consecutive weeks in the Monday-first grid: they all sit in the first column. */
private val FIRST_COLUMN_WEEKS = listOf(2, 9, 16, 23, 30)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
class StatsScreenLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context get() = RuntimeEnvironment.getApplication()

    private fun setScreen(
        width: Dp = 360.dp,
        height: Dp = 392.dp,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
                DeckFlowTheme {
                    Box(modifier = Modifier.testTag(CONTAINER_TAG).size(width, height)) {
                        StatsScreen(
                            state = stateForMarch2026(),
                            onActivitySelected = {},
                            onPreviousMonth = {},
                            onNextMonth = {},
                        )
                    }
                }
            }
        }
    }

    private fun stateForMarch2026() =
        StatsState(
            activityOptions = listOf(CardOptionUi(id = 1, name = "Reading")),
            selectedCardId = 1,
            year = YEAR,
            month = MONTH,
            heatmapDays =
                (1..DAYS_IN_MONTH).map { day ->
                    MonthHeatmapDayUi(
                        dayOfMonth = day,
                        dayStart = 0L,
                        totalSpentMillis = 0L,
                        completedCount = 0,
                        level = 0,
                    )
                },
            hasPreviousData = true,
            hasNextMonth = true,
        )

    // Unclipped on purpose: boundsInRoot is cut to the scroll viewport, which would hide the rows that need scrolling.
    private fun boundsOf(node: SemanticsNodeInteraction): Rect {
        val semantics = node.fetchSemanticsNode()
        return Rect(semantics.positionInRoot, Size(semantics.size.width.toFloat(), semantics.size.height.toFloat()))
    }

    private fun dayCell(day: Int) = boundsOf(composeRule.onNodeWithText(day.toString()))

    @Test
    fun six_week_month_on_short_screen_keeps_weeks_apart_and_scrolls_to_legend() {
        setScreen(height = 392.dp)
        val container = boundsOf(composeRule.onNodeWithTag(CONTAINER_TAG))

        FIRST_COLUMN_WEEKS.zipWithNext().forEach { (previous, next) ->
            val previousCell = dayCell(previous)
            val nextCell = dayCell(next)
            assertTrue(
                "Week of $next (top ${nextCell.top}) overlaps week of $previous (bottom ${previousCell.bottom})",
                nextCell.top >= previousCell.bottom - 0.5f,
            )
            assertTrue(
                "Week of $next is ${nextCell.top - previousCell.top}px below week of $previous, less than a ${previousCell.height}px cell",
                nextCell.top - previousCell.top >= previousCell.height - 0.5f,
            )
        }

        val legendMax = composeRule.onNodeWithText(context.getString(R.string.stats_legend_max))
        legendMax.performScrollTo()
        val max = boundsOf(legendMax)
        assertTrue("Max $max is not fully inside $container after scrolling", isInside(max, container))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h800dp-xhdpi")
    fun six_week_month_on_tall_screen_fits_without_scrolling() {
        setScreen(width = 411.dp, height = 800.dp)
        val container = boundsOf(composeRule.onNodeWithTag(CONTAINER_TAG))

        listOf(1, 30, DAYS_IN_MONTH).forEach { day ->
            val cell = dayCell(day)
            assertTrue("Day $day $cell is not inside $container", isInside(cell, container))
        }
        val max = boundsOf(composeRule.onNodeWithText(context.getString(R.string.stats_legend_max)))
        assertTrue("Max $max is not inside $container", isInside(max, container))
    }

    private fun isInside(
        inner: Rect,
        outer: Rect,
    ) = inner.left >= outer.left &&
        inner.top >= outer.top &&
        inner.right <= outer.right &&
        inner.bottom <= outer.bottom
}
