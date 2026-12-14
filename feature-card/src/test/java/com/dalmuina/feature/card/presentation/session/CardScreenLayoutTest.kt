package com.dalmuina.feature.card.presentation.session

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dalmuina.core.design_system.theme.DeckFlowTheme
import com.dalmuina.feature.card.R
import com.dalmuina.feature.card.component.COUNTDOWN_RING_TEST_TAG
import com.dalmuina.feature.card.model.CardUi
import com.dalmuina.feature.card.presentation.timer.TimerState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import kotlin.math.abs
import kotlin.time.Duration.Companion.minutes

private const val CONTAINER_TAG = "session_container"
private const val TIME_TEXT = "15:00"
private const val FIFTEEN_MINUTES_MILLIS = 15 * 60_000L

/** Controls column height (104dp) at density 2, as in the xhdpi qualifiers. */
private const val CONTROLS_COLUMN_PX = 208f
private const val OVERTIME_TEXT = "125:38:53"
private val OVERTIME_125_HOURS =
    TimerState(
        totalMillis = FIFTEEN_MINUTES_MILLIS,
        remainingMillis = 0L,
        isOvertime = true,
        elapsedMillis = FIFTEEN_MINUTES_MILLIS + (125L * 3600 + 38 * 60 + 53) * 1000L,
    )
private const val LONG_NAME = "Reading a long activity name that wraps onto two lines"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
class CardScreenLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context get() = RuntimeEnvironment.getApplication()

    private fun cards(firstName: String = "Reading") =
        listOf(
            CardUi(
                id = 1,
                name = firstName,
                duration = 15.minutes,
                isCompleted = false,
                isPostponed = false,
                description = "Read chapter 3 and take notes.",
            ),
            CardUi(id = 2, name = "Writing", duration = 15.minutes, isCompleted = false, isPostponed = false),
        )

    // Read by the composition, so a test can hide the hint without recomposing from scratch.
    private val hintVisible = mutableStateOf(false)

    private fun setScreen(
        width: Dp = 360.dp,
        height: Dp = 456.dp,
        fontScale: Float = 1f,
        firstName: String = "Reading",
        oneCard: Boolean = false,
        showSwipeHint: Boolean = false,
        timer: TimerState = TimerState(totalMillis = FIFTEEN_MINUTES_MILLIS, remainingMillis = FIFTEEN_MINUTES_MILLIS),
    ) {
        hintVisible.value = showSwipeHint
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                DeckFlowTheme {
                    Box(modifier = Modifier.testTag(CONTAINER_TAG).size(width, height)) {
                        CardScreen(
                            deckName = "Morning routine",
                            cards = cards(firstName).let { if (oneCard) it.take(1) else it },
                            timerState = timer,
                            doneCount = 0,
                            totalCount = 3,
                            today = LocalDate.of(2026, 12, 14),
                            todayMinutes = 22,
                            streakDays = 7,
                            onSwiped = {},
                            onPlay = {},
                            onReset = {},
                            showSwipeHint = hintVisible.value,
                            onDismissSwipeHint = {},
                        )
                    }
                }
            }
        }
    }

    // Unclipped on purpose: boundsInRoot is cut to the scroll viewport, which would hide controls that need scrolling.
    private fun boundsOf(node: SemanticsNodeInteraction): Rect {
        val semantics = node.fetchSemanticsNode()
        return Rect(semantics.positionInRoot, Size(semantics.size.width.toFloat(), semantics.size.height.toFloat()))
    }

    private fun controls(name: String = "Reading"): Map<String, SemanticsNodeInteraction> =
        mapOf(
            "streak" to composeRule.onNodeWithText(context.resources.getQuantityString(R.plurals.streak_days, 7, 7)),
            "name" to composeRule.onNodeWithText(name),
            "time" to composeRule.onNodeWithText(TIME_TEXT),
            "play" to composeRule.onNodeWithContentDescription(context.getString(R.string.timer_play_cd)),
            "reset" to composeRule.onNodeWithContentDescription(context.getString(R.string.timer_reset_cd)),
            "later" to composeRule.onNodeWithText(context.getString(R.string.later_label)),
            "done" to composeRule.onNodeWithText(context.getString(R.string.done_label)),
        )

    private fun overlappingPairs(bounds: Map<String, Rect>): List<String> {
        val keys = bounds.keys.toList()
        return keys.indices.flatMap { i ->
            (i + 1 until keys.size).mapNotNull { j ->
                val a = keys[i]
                val b = keys[j]
                if (bounds.getValue(a).overlaps(bounds.getValue(b))) "$a x $b" else null
            }
        }
    }

    private fun assertAllInsideAndNoOverlap(
        nodes: Map<String, SemanticsNodeInteraction>,
        container: Rect,
    ) {
        val bounds = nodes.mapValues { boundsOf(it.value) }
        val outside =
            bounds.filterValues { b ->
                b.left < container.left ||
                    b.top < container.top ||
                    b.right > container.right ||
                    b.bottom > container.bottom
            }
        assertTrue("Outside the $container box: $outside (all: $bounds)", outside.isEmpty())

        val overlaps = overlappingPairs(bounds)
        assertTrue("Overlapping elements: $overlaps (all: $bounds)", overlaps.isEmpty())
    }

    @Test
    fun compact_456dp_font1_shows_every_control_without_scrolling() {
        setScreen()
        val container = boundsOf(composeRule.onNodeWithTag(CONTAINER_TAG))
        val nodes = controls()

        assertAllInsideAndNoOverlap(nodes, container)
        assertTrue(
            "Footer hint must be absent",
            composeRule.onAllNodesWithText(context.getString(R.string.swipe_footer_hint)).fetchSemanticsNodes().isEmpty(),
        )

        val timeWidth = boundsOf(nodes.getValue("time")).width
        val ringWidth = boundsOf(composeRule.onNodeWithTag(COUNTDOWN_RING_TEST_TAG)).width
        assertTrue("Time text ($timeWidth px) must be narrower than the ring ($ringWidth px)", timeWidth < ringWidth)
    }

    @Test
    fun compact_456dp_font1_long_two_line_name_keeps_controls_visible() {
        setScreen(firstName = LONG_NAME)
        val container = boundsOf(composeRule.onNodeWithTag(CONTAINER_TAG))
        val nodes = controls(name = LONG_NAME)

        assertAllInsideAndNoOverlap(nodes, container)
    }

    @Test
    fun compact_456dp_font2_done_is_reachable_by_scrolling_without_overlaps() {
        setScreen(fontScale = 2f)
        composeRule.onNodeWithText(context.getString(R.string.done_label)).performScrollTo()
        val container = boundsOf(composeRule.onNodeWithTag(CONTAINER_TAG))
        val nodes = controls()

        val done = boundsOf(nodes.getValue("done"))
        assertTrue("Done still outside the box after scrolling: $done in $container", done.bottom <= container.bottom)

        val overlaps = overlappingPairs(nodes.mapValues { boundsOf(it.value) })
        assertTrue("Overlapping elements: $overlaps", overlaps.isEmpty())
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h700dp-xhdpi")
    fun regular_700dp_shows_footer_hint_and_separates_play_from_pills() {
        setScreen(height = 700.dp)
        composeRule.onNodeWithText(context.getString(R.string.swipe_footer_hint)).assertIsDisplayed()

        val play = boundsOf(composeRule.onNodeWithContentDescription(context.getString(R.string.timer_play_cd)))
        val later = boundsOf(composeRule.onNodeWithText(context.getString(R.string.later_label)))
        val done = boundsOf(composeRule.onNodeWithText(context.getString(R.string.done_label)))
        assertTrue("Play $play overlaps Later $later", !play.overlaps(later))
        assertTrue("Play $play overlaps Done $done", !play.overlaps(done))

        // At 52sp the time text is narrower than the 208dp ring's box, which is where it used to drift off-centre.
        val ring = boundsOf(composeRule.onNodeWithTag(COUNTDOWN_RING_TEST_TAG))
        val ringCenter = ring.left + ring.width / 2f
        assertTrue("Time text is off the ring centre", abs(textCenterX(composeRule.onNodeWithText(TIME_TEXT)) - ringCenter) < 1f)
    }

    @Test
    fun compact_456dp_font13_one_line_name_fits_without_scrolling_and_time_is_centred() {
        setScreen(fontScale = 1.3f)
        val container = boundsOf(composeRule.onNodeWithTag(CONTAINER_TAG))
        val nodes = controls()
        assertAllInsideAndNoOverlap(nodes, container)

        val ring = boundsOf(composeRule.onNodeWithTag(COUNTDOWN_RING_TEST_TAG))
        assertTrue("Ring ${ring.height}px is shorter than the controls column (${CONTROLS_COLUMN_PX}px)", ring.height >= CONTROLS_COLUMN_PX)
        val ringCenter = ring.left + ring.width / 2f
        val timeCenter = textCenterX(nodes.getValue("time"))
        assertTrue("Time text centre $timeCenter is off the ring centre $ringCenter", abs(timeCenter - ringCenter) < 1f)
    }

    @Test
    fun compact_456dp_font20_two_line_name_scrolls_and_keeps_header_and_controls_apart() {
        setScreen(fontScale = 2f, firstName = LONG_NAME)
        composeRule.onNodeWithText(context.getString(R.string.done_label)).performScrollTo()
        val container = boundsOf(composeRule.onNodeWithTag(CONTAINER_TAG))
        val nodes =
            controls(name = LONG_NAME) +
                ("date" to composeRule.onNodeWithText("December", substring = true)) +
                ("count" to composeRule.onNodeWithText(context.resources.getQuantityString(R.plurals.session_progress, 0, 0, 3)))

        val done = boundsOf(nodes.getValue("done"))
        // The scroll stops as soon as Done is on screen, so its bottom edge may sit just below the fold.
        assertTrue("Done $done is not reachable inside $container after scrolling", done.center.y in container.top..container.bottom)
        val overlaps = overlappingPairs(nodes.mapValues { boundsOf(it.value) })
        assertTrue("Overlapping elements: $overlaps", overlaps.isEmpty())
        val date = boundsOf(nodes.getValue("date"))
        val count = boundsOf(nodes.getValue("count"))
        assertTrue("Date ${date.right} and count ${count.left} need a gap of at least 8dp", count.left - date.right >= 16f)
        assertTrue("Count wraps onto several lines", textLineCount(nodes.getValue("count")) == 1)
        val ring = boundsOf(composeRule.onNodeWithTag(COUNTDOWN_RING_TEST_TAG))
        assertTrue("Ring ${ring.height}px is shorter than the controls column (${CONTROLS_COLUMN_PX}px)", ring.height >= CONTROLS_COLUMN_PX)
        val ringCenter = ring.left + ring.width / 2f
        assertTrue("Time text is off the ring centre", abs(textCenterX(nodes.getValue("time")) - ringCenter) < 1f)
    }

    private fun textLineCount(node: SemanticsNodeInteraction): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        node
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts.single().lineCount
    }

    private fun controlBounds(): Map<String, Rect> =
        mapOf(
            "ring" to boundsOf(composeRule.onNodeWithTag(COUNTDOWN_RING_TEST_TAG, useUnmergedTree = true)),
            "play" to boundsOf(composeRule.onNodeWithContentDescription(context.getString(R.string.timer_play_cd), useUnmergedTree = true)),
            "reset" to
                boundsOf(composeRule.onNodeWithContentDescription(context.getString(R.string.timer_reset_cd), useUnmergedTree = true)),
            "later" to boundsOf(composeRule.onNodeWithText(context.getString(R.string.later_label), useUnmergedTree = true)),
            "done" to boundsOf(composeRule.onNodeWithText(context.getString(R.string.done_label), useUnmergedTree = true)),
        )

    /** Shows the hint, records the controls, hides the hint and checks that nothing moved. */
    private fun assertHintDoesNotMoveControls() {
        composeRule.waitForIdle()
        val withHint = controlBounds()
        composeRule.runOnIdle { hintVisible.value = false }
        composeRule.waitForIdle()
        val withoutHint = controlBounds()
        val moved = withHint.keys.filter { !nearlyEqual(withHint.getValue(it), withoutHint.getValue(it)) }
        assertTrue("Controls moved when the hint was dismissed: $moved; with hint $withHint, without $withoutHint", moved.isEmpty())
    }

    private fun nearlyEqual(
        a: Rect,
        b: Rect,
    ) = listOf(a.left - b.left, a.top - b.top, a.width - b.width, a.height - b.height).all { abs(it) <= 1f }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h780dp-xhdpi")
    fun hint_does_not_move_controls_regular_411x780_two_cards() {
        setScreen(width = 411.dp, height = 780.dp, showSwipeHint = true)
        assertHintDoesNotMoveControls()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h780dp-xhdpi")
    fun hint_does_not_move_controls_regular_411x780_one_card() {
        setScreen(width = 411.dp, height = 780.dp, oneCard = true, showSwipeHint = true)
        assertHintDoesNotMoveControls()
    }

    @Test
    fun hint_does_not_move_controls_compact_360x456_two_cards() {
        setScreen(showSwipeHint = true)
        assertHintDoesNotMoveControls()
    }

    @Test
    fun hint_does_not_move_controls_compact_360x456_one_card() {
        setScreen(oneCard = true, showSwipeHint = true)
        assertHintDoesNotMoveControls()
    }

    @Test
    fun compact_456dp_font10_overtime_125_hours_is_not_clipped_and_fits_the_ring() {
        setScreen(timer = OVERTIME_125_HOURS)
        assertOvertimeTimeFits()
    }

    @Test
    fun compact_456dp_font20_overtime_125_hours_is_not_clipped_and_fits_the_ring() {
        setScreen(fontScale = 2f, timer = OVERTIME_125_HOURS)
        assertOvertimeTimeFits()
    }

    @Test
    fun compact_420dp_font20_two_line_name_overtime_125_hours_is_not_clipped() {
        setScreen(height = 420.dp, fontScale = 2f, firstName = LONG_NAME, timer = OVERTIME_125_HOURS)
        assertOvertimeTimeFits()
    }

    private fun assertOvertimeTimeFits() {
        val time = composeRule.onNodeWithText(OVERTIME_TEXT)
        val layouts = mutableListOf<TextLayoutResult>()
        time
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        assertFalse("$OVERTIME_TEXT is clipped", layouts.single().hasVisualOverflow)
        val ring = boundsOf(composeRule.onNodeWithTag(COUNTDOWN_RING_TEST_TAG))
        val text = boundsOf(time)
        assertTrue("$OVERTIME_TEXT (${text.width}px) is not narrower than the ring (${ring.width}px)", text.width < ring.width)
    }

    @Test
    fun compact_420dp_font10_two_line_name_keeps_ring_or_controls_apart() {
        setScreen(height = 420.dp, firstName = LONG_NAME)
        val nodes = controls(name = LONG_NAME)
        val ring = boundsOf(composeRule.onNodeWithTag(COUNTDOWN_RING_TEST_TAG))
        val overlaps = overlappingPairs(nodes.mapValues { boundsOf(it.value) })
        assertTrue(
            "Ring ${ring.height}px is shorter than the controls column (${CONTROLS_COLUMN_PX}px) and controls overlap: $overlaps",
            ring.height >= CONTROLS_COLUMN_PX || overlaps.isEmpty(),
        )
    }

    /** Horizontal centre of the drawn text line, in root coordinates. */
    private fun textCenterX(node: SemanticsNodeInteraction): Float {
        val semantics = node.fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        semantics.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val line = layouts.single()
        return semantics.positionInRoot.x + (line.getLineLeft(0) + line.getLineRight(0)) / 2f
    }
}
