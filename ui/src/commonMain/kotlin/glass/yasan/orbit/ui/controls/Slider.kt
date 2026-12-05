package glass.yasan.orbit.ui.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import glass.yasan.orbit.ui.utils.systemGestureExclusionPadded
import androidx.compose.material3.ripple
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import glass.yasan.orbit.ui.OrbitTheme
import glass.yasan.orbit.ui.controls.internal.OrbitPreviews
import glass.yasan.orbit.ui.controls.internal.Preview
import glass.yasan.orbit.ui.foundation.ContentEmphasis
import glass.yasan.orbit.ui.foundation.LocalContentColor
import glass.yasan.orbit.ui.foundation.LocalTextStyle
import glass.yasan.orbit.ui.foundation.ProvideContentEmphasis
import glass.yasan.orbit.ui.foundation.ProvideMergedTextStyle
import glass.yasan.orbit.ui.foundation.contentColorFor
import kotlin.math.abs

/**
 * Slider component for a single float value.
 *
 * The [valueLabel] slot may stay empty, render the value outside Slider component.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueLabel: @Composable (Float) -> Unit,
    startLabel: @Composable () -> Unit,
    endLabel: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    enableSystemGestureExclusion: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    SliderContainer(
        valueLabel = { valueLabel(value) },
        startLabel = startLabel,
        endLabel = endLabel,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .sliderSemantics(value, enabled, onValueChange, onValueChangeFinished, valueRange, steps),
    ) {
        val state = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
        state.value = value

        androidx.compose.material3.Slider(
            state = state,
            modifier = Modifier.sliderSystemGestureExclusion(enableSystemGestureExclusion),
            onValueChange = onValueChange,
            enabled = enabled,
            onValueChangeFinished = onValueChangeFinished,
            interactionSource = interactionSource,
            thumb = {
                Thumb(
                    interactionSource = interactionSource,
                    enabled = enabled,
                )
            },
            track = { sliderState ->
                Track(sliderState, enabled)
            },
        )
    }
}

/**
 * Slider component for a single float value.
 *
 * The [valueLabel] slot may stay empty, render the value outside Slider component.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun RangeSlider(
    value: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    valueLabel: @Composable (ClosedFloatingPointRange<Float>) -> Unit,
    startLabel: @Composable () -> Unit,
    endLabel: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    enableSystemGestureExclusion: Boolean = true,
    startInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    endInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    SliderContainer(
        valueLabel = { valueLabel(value) },
        startLabel = startLabel,
        endLabel = endLabel,
        modifier = modifier.fillMaxWidth(),
    ) {
        val state = remember(steps, valueRange) {
            RangeSliderState(value.start, value.endInclusive, steps, valueRange)
        }
        state.startValue = value.start
        state.endValue = value.endInclusive

        androidx.compose.material3.RangeSlider(
            state = state,
            modifier = Modifier.sliderSystemGestureExclusion(enableSystemGestureExclusion),
            onValueChange = onValueChange,
            enabled = enabled,
            onValueChangeFinished = onValueChangeFinished,
            startThumbInteractionSource = startInteractionSource,
            endThumbInteractionSource = endInteractionSource,
            startThumb = {
                Thumb(
                    interactionSource = startInteractionSource,
                    enabled = enabled,
                )
            },
            endThumb = {
                Thumb(
                    interactionSource = endInteractionSource,
                    enabled = enabled,
                )
            },
            track = { sliderState ->
                Track(sliderState, enabled)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SliderContainer(
    valueLabel: @Composable () -> Unit,
    startLabel: @Composable () -> Unit,
    endLabel: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    slider: @Composable () -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CompositionLocalProvider(
                LocalContentColor provides OrbitTheme.colors.info.normal,
                LocalTextStyle provides LocalTextStyle.current.merge(OrbitTheme.typography.bodyNormal),
            ) {
                valueLabel()
            }
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides 0.dp,
            ) {
                slider()
            }
        }
        Row {
            Box(Modifier.weight(1f)) {
                ProvideContentEmphasis(ContentEmphasis.Minor) {
                    ProvideMergedTextStyle(
                        OrbitTheme.typography.bodyNormal,
                        content = startLabel,
                    )
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.TopEnd) {
                ProvideContentEmphasis(ContentEmphasis.Minor) {
                    ProvideMergedTextStyle(
                        OrbitTheme.typography.bodyNormal.copy(textAlign = TextAlign.End),
                        content = endLabel,
                    )
                }
            }
        }
    }
}

@Composable
private fun Thumb(
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbSize: DpSize = DpSize(24.dp, 24.dp),
) {
    val interactions = remember { mutableStateListOf<Interaction>() }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> interactions.add(interaction)
                is PressInteraction.Release -> interactions.remove(interaction.press)
                is PressInteraction.Cancel -> interactions.remove(interaction.press)
                is DragInteraction.Start -> interactions.add(interaction)
                is DragInteraction.Stop -> interactions.remove(interaction.start)
                is DragInteraction.Cancel -> interactions.remove(interaction.start)
            }
        }
    }

    val elevation = if (interactions.isNotEmpty()) {
        OrbitTheme.elevations.Level1
    } else {
        OrbitTheme.elevations.Level2
    }
    val thumbBgColor = rememberUpdatedState(
        if (enabled) {
            OrbitTheme.colors.info.normal
        } else {
            OrbitTheme.colors.surface.disabled
        },
    )

    Spacer(
        modifier
            .size(thumbSize)
            .indication(
                interactionSource = interactionSource,
                indication = ripple(
                    bounded = false,
                    radius = 40.dp / 2,
                ),
            )
            .hoverable(interactionSource = interactionSource)
            .surface(
                shape = CircleShape,
                backgroundColor = surfaceColorAtElevation(
                    color = OrbitTheme.colors.surface.main,
                    elevation = if (enabled) elevation else 0.dp,
                ),
                border = null,
                elevation = elevation,
            )
            .padding(8.dp)
            .background(thumbBgColor.value, CircleShape),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Track(
    sliderState: SliderState,
    enabled: Boolean,
) {
    Track(
        steps = sliderState.steps,
        activeRangeStart = { 0f },
        activeRangeEnd = {
            val valueRange = sliderState.trackRange
            calcFraction(
                valueRange.start,
                valueRange.endInclusive,
                sliderState.value.coerceIn(valueRange.start, valueRange.endInclusive),
            )
        },
        enabled = enabled,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Track(
    rangeSliderState: RangeSliderState,
    enabled: Boolean,
) {
    Track(
        steps = rangeSliderState.steps,
        activeRangeStart = {
            calcFraction(
                rangeSliderState.trackRange.start,
                rangeSliderState.trackRange.endInclusive,
                rangeSliderState.startValue,
            )
        },
        activeRangeEnd = {
            calcFraction(
                rangeSliderState.trackRange.start,
                rangeSliderState.trackRange.endInclusive,
                rangeSliderState.endValue,
            )
        },
        enabled = enabled,
    )
}

@Composable
private fun Track(
    steps: Int,
    activeRangeStart: () -> Float,
    activeRangeEnd: () -> Float,
    enabled: Boolean,
) {
    val activeTrackColor = when (enabled) {
        true -> OrbitTheme.colors.info.normal
        false -> OrbitTheme.colors.content.disabled.copy(alpha = 0.38f)
    }
    val inactiveTrackColor = when (enabled) {
        true -> OrbitTheme.colors.surface.strong
        false -> OrbitTheme.colors.surface.strong.copy(alpha = 0.38f)
    }
    val activeTickColor = when (enabled) {
        true -> contentColorFor(activeTrackColor).copy(alpha = 0.48f)
        false -> contentColorFor(OrbitTheme.colors.content.disabled).copy(alpha = 0.38f)
    }
    val inactiveTickColor = when (enabled) {
        true -> contentColorFor(inactiveTrackColor).copy(alpha = 0.38f)
        false -> contentColorFor(OrbitTheme.colors.surface.strong).copy(alpha = 0.24f)
    }
    val tickFractions = remember(steps) {
        if (steps == 0) floatArrayOf() else FloatArray(steps + 2) { it.toFloat() / (steps + 1) }
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(TrackHeight),
    ) {
        drawTrack(
            tickFractions,
            activeRangeStart(),
            activeRangeEnd(),
            inactiveTrackColor,
            activeTrackColor,
            inactiveTickColor,
            activeTickColor,
        )
    }
}

private fun calcFraction(a: Float, b: Float, pos: Float) =
    (if (b - a == 0f) 0f else (pos - a) / (b - a)).coerceIn(0f, 1f)

private fun DrawScope.drawTrack(
    tickFractions: FloatArray,
    activeRangeStart: Float,
    activeRangeEnd: Float,
    inactiveTrackColor: Color,
    activeTrackColor: Color,
    inactiveTickColor: Color,
    activeTickColor: Color,
) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val sliderLeft = Offset(0f - 9.9.dp.roundToPx(), center.y)
    val sliderRight = Offset(size.width + 9.9.dp.roundToPx(), center.y)
    val sliderStart = if (isRtl) sliderRight else sliderLeft
    val sliderEnd = if (isRtl) sliderLeft else sliderRight
    val dotStart = if (isRtl) Offset(size.width, center.y) else Offset(0f, center.y)
    val dotEnd = if (isRtl) Offset(0f, center.y) else Offset(size.width, center.y)
    val tickSize = TickSize.toPx()
    val trackStrokeWidth = TrackHeight.toPx()
    drawLine(
        inactiveTrackColor,
        sliderStart,
        sliderEnd,
        trackStrokeWidth,
        StrokeCap.Round,
    )
    val sliderValueEnd = Offset(
        sliderStart.x +
            (sliderEnd.x - sliderStart.x) * activeRangeEnd,
        center.y,
    )

    val sliderValueStart = Offset(
        sliderStart.x +
            (sliderEnd.x - sliderStart.x) * activeRangeStart,
        center.y,
    )

    drawLine(
        activeTrackColor,
        sliderValueStart,
        sliderValueEnd,
        trackStrokeWidth,
        StrokeCap.Round,
    )
    for (tick in tickFractions) {
        val outsideFraction = tick > activeRangeEnd || tick < activeRangeStart
        drawCircle(
            color = if (outsideFraction) inactiveTickColor else activeTickColor,
            center = Offset(lerp(dotStart, dotEnd, tick).x, center.y),
            radius = tickSize / 2f,
        )
    }
}

private fun Modifier.sliderSemantics(
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
): Modifier {
    val coerced = value.coerceIn(valueRange.start, valueRange.endInclusive)
    return semantics {
        if (!enabled) disabled()
        setProgress(
            action = { targetValue ->
                var newValue = targetValue.coerceIn(valueRange.start, valueRange.endInclusive)
                val originalVal = newValue
                val resolvedValue = if (steps > 0) {
                    var distance: Float = newValue
                    for (i in 0..steps + 1) {
                        val stepValue = lerp(
                            valueRange.start,
                            valueRange.endInclusive,
                            i.toFloat() / (steps + 1),
                        )
                        if (abs(stepValue - originalVal) <= distance) {
                            distance = abs(stepValue - originalVal)
                            newValue = stepValue
                        }
                    }
                    newValue
                } else {
                    newValue
                }

                // This is to keep it consistent with AbsSeekbar.java: return false if no
                // change from current.
                if (resolvedValue == coerced) {
                    false
                } else {
                    onValueChange(resolvedValue)
                    onValueChangeFinished?.invoke()
                    true
                }
            },
        )
    }.progressSemantics(value, valueRange, steps)
}

private fun Modifier.sliderSystemGestureExclusion(enabled: Boolean): Modifier {
    if (!enabled) return this
    return systemGestureExclusionPadded(16.dp)
}

private val TrackHeight = 4.dp
private val TickSize = 2.dp

@OrbitPreviews
@Composable
internal fun SliderPreview() {
    Preview {
        var value by remember { mutableFloatStateOf(0.5f) }
        Slider(
            value = value,
            onValueChange = { value = it },
            valueLabel = { Text(it.toString()) },
            startLabel = { Text("0") },
            endLabel = { Text("1") },
        )
        Separator()
        Slider(
            value = value,
            onValueChange = { value = it },
            valueLabel = { Text(it.toString()) },
            startLabel = { Text("Start") },
            endLabel = { Text("End") },
            steps = 3,
        )
        Separator()
        Slider(
            value = value,
            onValueChange = {},
            valueLabel = { Text(it.toString()) },
            startLabel = { Text("Start") },
            endLabel = { Text("End") },
            enabled = false,
            steps = 3,
        )
        Separator()
        Slider(
            value = value,
            onValueChange = {},
            valueLabel = {},
            startLabel = { Text("0") },
            endLabel = { Text("1") },
        )
    }
}

@OrbitPreviews
@Composable
internal fun RangeSliderPreview() {
    Preview {
        var value by remember { mutableStateOf(0.25f..0.75f) }
        RangeSlider(
            value = value,
            onValueChange = { value = it },
            valueLabel = { Text(it.toString()) },
            startLabel = { Text("0") },
            endLabel = { Text("1") },
        )
        Separator()
        RangeSlider(
            value = value,
            onValueChange = { value = it },
            valueLabel = { Text(it.toString()) },
            startLabel = { Text("Start") },
            endLabel = { Text("End") },
            steps = 3,
        )
    }
}
