package com.thechance.solarsystem

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.scrollableArea
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.annotation.FrequentlyChangingValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastRoundToInt
import com.thechance.solarsystem.ui.theme.LilyScriptFontFamily
import com.thechance.solarsystem.ui.theme.RubikFontFamily
import com.thechance.solarsystem.ui.theme.SolarSystemTheme
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )
        setContent {
            SolarSystemTheme {
                ActivityContent()
            }
        }
    }
}

data class Planet(
    @param:DrawableRes val imageId: Int,
    val name: String,
    val description: String,
    val shadowColor: Color,
    val weight: Weight,
    val dayHours: DayHours,
    val temperature: Temperature,
    val additionalInfo: AdditionalInfo
) {
    data class Weight(
        @param:DrawableRes val imageId: Int,
        @param:StringRes val titleId: Int,
        val minWeight: Byte,
        val maxWeight: Int,
    ) {
        fun displayWeightValue() = "${minWeight}kg → ${maxWeight}kg"
    }

    data class DayHours(
        @param:DrawableRes val imageId: Int,
        @param:StringRes val titleId: Int,
        val dayHours: Float
    )

    data class Temperature(
        @param:DrawableRes val imageId: Int,
        @param:StringRes val titleId: Int,
        val valueInCelsius: Int,
        val note: String? = null
    )

    data class AdditionalInfo(
        @param:DrawableRes val imageId: Int,
        @param:StringRes val titleId: Int,
        val value: String,
    )
}

class ScrollConnection(
    private val earthStartYTranslation: Float,
    val earthMaxScale: Float,
    private val earthEnterMinTextYPosition: Float,
    private val maxExitTextYPosition: Float,
    private val maxEnterTextYPosition: Float,
    private val earthEndYTranslation: Float,
    private val screenHeightInFloat: Float,
    private val maxSwipeToExploreTextTranslation: Float
) {
    var progress by mutableFloatStateOf(0f)
        private set
    var lastDragForward by mutableStateOf(false)
        private set

    @get:FrequentlyChangingValue
    var scrollValue by mutableFloatStateOf(0f)
        private set

    val planetColumnTranslationValue: Int
        get() = (scrollValue + earthYTranslationRange)
            .coerceAtLeast(0f)
            .fastRoundToInt()

    var maxValue: Int
        get() = _maxValueState.intValue
        set(newMax) {
            _maxValueState.intValue = newMax
            Snapshot.withoutReadObservation {
                if (scrollValue > newMax) {
                    scrollValue = newMax.toFloat()
                }
            }
        }
    private var _maxValueState = mutableIntStateOf(Int.MAX_VALUE)

    val earthYTranslationRange = earthEndYTranslation - earthStartYTranslation
    val earthYTranslation: Float
        get() = (earthStartYTranslation - scrollValue).coerceIn(
            earthEndYTranslation,
            earthStartYTranslation
        )

    //        get() = earthStartYTranslation + earthYTranslationRange * progress
    val earthScale: Float
        get() = earthMaxScale - progress * (earthMaxScale - 1)
    val earthExitTextYPosition: Float
        get() = maxExitTextYPosition * progress
    val earthEnterTextYPosition: Float
        get() = earthEnterMinTextYPosition + (maxEnterTextYPosition) * progress
    val starsAlpha: Float
        get() = 0.66f + progress * 0.34f
    val earthAlpha: Float
        get() = 1f - progress * 0.5f
    val backgroundYTranslation: Float
        get() = (-screenHeightInFloat * progress).coerceIn(-screenHeightInFloat, 0f)

    val swipeToExploreTextTranslationY: Float
        get() = maxSwipeToExploreTextTranslation * progress

    fun onDrag(delta: Float) {
        lastDragForward = delta > 0
        scrollValue = (scrollValue - delta).coerceIn(0f, maxValue.toFloat())
        progress = (-scrollValue / earthYTranslationRange).coerceIn(0f, 1f)
    }

    suspend fun onDragStopped(initialVelocity: Float) {
        val animationState =
            AnimationState(
                initialValue = progress,
                initialVelocity = initialVelocity,
                isRunning = true
            )
        if (progress != 0f && progress != 1f) {
            animationState.animateTo(
                targetValue = if (lastDragForward) 0f else 1f,
                animationSpec = spring(
                    stiffness = 16f,
                    dampingRatio = 0.75f
                ),
                sequentialAnimation = true
            ) {
                progress = value
                scrollValue = -earthYTranslationRange * value
            }
        }
    }
}

@Composable
fun rememberScrollConnection(): ScrollConnection {
    val density = LocalDensity.current
    val screenSize = LocalWindowInfo.current.containerDpSize
    val systemBarsPadding = WindowInsets.systemBars.asPaddingValues(density)
    val earthStartYTranslation = with(density) {
        (124.dp + screenSize.height / 2 + systemBarsPadding.calculateBottomPadding()).toPx()
    }
    val earthMaxScale = screenSize.width * 1.79f / 200.dp
    val earthEnterMinTextYPosition = with(density) { -280.dp.toPx() }
    val maxExitTextYPosition = with(density) { 326.dp.toPx() }
    val maxEnterTextYPosition = with(density) { 286.dp.toPx() }
    val earthEndYTranslation = with(density) { 36.dp.toPx() }
    val screenHeightInFloat = with(density) { screenSize.height.toPx() }
    val maxSwipeToDeleteYTranslation = with(density) {
        176.dp.toPx() + 24.dp.toPx() * 3 + 16.sp.toPx() + systemBarsPadding.calculateBottomPadding()
            .toPx()
    }

    return remember(
        earthStartYTranslation,
        earthMaxScale,
        earthEnterMinTextYPosition,
        maxExitTextYPosition,
        maxEnterTextYPosition,
        earthEndYTranslation,
        screenHeightInFloat,
        maxSwipeToDeleteYTranslation
    ) {
        ScrollConnection(
            earthStartYTranslation = earthStartYTranslation,
            earthMaxScale = earthMaxScale,
            earthEnterMinTextYPosition = earthEnterMinTextYPosition,
            maxExitTextYPosition = maxExitTextYPosition,
            maxEnterTextYPosition = maxEnterTextYPosition,
            earthEndYTranslation = earthEndYTranslation,
            screenHeightInFloat = screenHeightInFloat,
            maxSwipeToExploreTextTranslation = maxSwipeToDeleteYTranslation
        )
    }
}

class FillingBehaviorAdapter(
    private val flingBehavior: FlingBehavior,
    private val scrollConnection: ScrollConnection
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(
        initialVelocity: Float
    ): Float {
        val velocity = flingBehavior.run { performFling(initialVelocity) }
        scrollConnection.onDragStopped(velocity)
        return velocity
    }

}

@Composable
private fun ActivityContent() {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current
    val scrollConnection = rememberScrollConnection()
    val scrollState = rememberScrollableState { delta ->
        scrollConnection.onDrag(delta)
        delta
    }
    val scrollableDefaultFillingBehavior = ScrollableDefaults.flingBehavior()
    val flingBehaviorAdapter = remember(
        scrollableDefaultFillingBehavior,
        scrollConnection
    ) {
        FillingBehaviorAdapter(
            scrollableDefaultFillingBehavior,
            scrollConnection
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(color = Color(0xFF0D0608))
            .scrollableArea(
                orientation = Orientation.Vertical,
                state = scrollState,
                reverseScrolling = true,
                flingBehavior = flingBehaviorAdapter
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = -scrollConnection.backgroundYTranslation
                }
                .background(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color(0xFF020D3C),
                            0.57f to Color(0xFF0F172A),
                            0.75f to Color(0xFF060816),
                            1f to Color(0x00000000)
                        ),
                        startY = with(density) { window.containerDpSize.height.toPx() },
                        endY = 0f
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY =
                        -window.containerDpSize.height.toPx() - scrollConnection.backgroundYTranslation
                }
                .background(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color(0xFF030712),
                            0.5f to Color(0xFF0F172A),
                            1f to Color(0xFF1E1B4B)
                        ),
                        startY = with(density) { window.containerDpSize.height.toPx() },
                        endY = 0f
                    )
                )
        )
        Box(
            Modifier
                .systemBarsPadding()
                .fillMaxSize()
        ) {
            Image(
                painter = painterResource(R.drawable.background_starts),
                contentDescription = stringResource(R.string.starts_in_background),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = scrollConnection.starsAlpha
                    }
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = scrollConnection.earthYTranslation
                    }
            ) {
                key(R.drawable.earth) {
                    PlanetImage(
                        painter = painterResource(R.drawable.earth),
                        contentDescription = stringResource(R.string.earth),
                        shadowColor = Color(0x404197E7),
                        shadowYOffset = (12).dp,
                        blurRadius = 25.dp,
                        shadowShape = CircleShape,
                        shadowAlpha = 0.1f,
                        modifier = Modifier
                            .size(200.dp)
                            .graphicsLayer {
                                scaleX = scrollConnection.earthScale
                                scaleY = scrollConnection.earthScale
                                shape = CircleShape
                                clip = true
                                alpha = scrollConnection.earthAlpha
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                    )
                }

                Layout(
                    content = {
                        planets.forEach { planet ->
                            PlanetCard(planet = planet)
                        }
                    },
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = lerp(
                                start = 124.dp + 100.dp * (scrollConnection.earthMaxScale - 1),
                                stop = 6.dp,
                                fraction = scrollConnection.progress
                            ).toPx()
                        }
                ) { measurables, constraints ->
                    var totalHeight = 0
                    val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
                    val placeables = measurables.map { measurable ->
                        val placeable = measurable.measure(childConstraints)
                        totalHeight += placeable.height + 18.dp.roundToPx()
                        placeable
                    }
                    val lastPlaceableHeight = placeables.last().height
                    val viewportHeight = constraints.maxHeight
                    scrollConnection.maxValue =
                        (totalHeight
                                - viewportHeight
                                + lastPlaceableHeight
                                - scrollConnection.earthYTranslationRange.roundToInt()
                                + 12.dp.roundToPx()
                                ).coerceAtLeast(0)
                    layout(constraints.maxWidth, viewportHeight) {
                        val scrollY = scrollConnection.planetColumnTranslationValue
                        Log.i("scrollState", scrollY.toString())
                        var placeableLayoutPositionY = 0
                        var maxScrollForItem = 0
                        placeables.forEachIndexed { index, placeable ->
                            val newTranslationY = -(scrollY
                                .coerceAtMost(maxScrollForItem)
                                .toFloat()
                                    )
                            maxScrollForItem += placeable.height + 2.dp.roundToPx()
                            val newAlpha = (index + 1f) - ((index + 0.66f) * scrollY / maxScrollForItem.toFloat()).coerceIn(
                                0f,
                                index + 0.66f
                            )
                            Log.i("newAlpha", "scroll $scrollY")
                            Log.i("newAlpha", "${placeable.hashCode()} $newAlpha")
                            placeable.placeRelativeWithLayer(
                                x = 0,
                                y = placeableLayoutPositionY,
                            ) {
                                translationY = newTranslationY
                                alpha = newAlpha
                            }
                            placeableLayoutPositionY += placeable.height + 16.dp.roundToPx()
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 98.dp)
                    .graphicsLayer {
                        translationY = scrollConnection.earthEnterTextYPosition
                    }
            ) {
                SingleLineText(
                    text = stringResource(R.string.our_solar_system),
                    color = Color.White.copy(0.88f),
                    style = TextStyle(
                        fontFamily = RubikFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 24.sp,
                        letterSpacing = (0.25).sp
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 4.dp)
                )
                Text(
                    text = stringResource(R.string.earth_is_only_one_small_part_of_a_much_larger_story),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    color = Color.White.copy(0.8f),
                    style = TextStyle(
                        fontFamily = LilyScriptFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        lineHeight = 16.sp,
                        letterSpacing = (0.25).sp
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(start = 20.dp, end = 12.dp)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 56.dp)
                    .graphicsLayer {
                        translationY = -scrollConnection.earthExitTextYPosition
                    }
            ) {
                SingleLineText(
                    text = stringResource(R.string.earth),
                    color = Color.White.copy(0.88f),
                    style = TextStyle(
                        fontFamily = RubikFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 64.sp,
                        lineHeight = 64.sp,
                        letterSpacing = (0.25).sp
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 4.dp)
                )
                Text(
                    text = stringResource(R.string.a_tiny_blue_world),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    color = Color.White.copy(0.8f),
                    style = TextStyle(
                        fontFamily = LilyScriptFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        letterSpacing = (0.25).sp
                    ),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        translationY = scrollConnection.swipeToExploreTextTranslationY
                    }
            ) {
                Arrows()
            }
        }
    }
}

@Composable
private fun PlanetCard(
    planet: Planet,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = Color(0XFF2F2E2E),
    backgroundColor: Color = Color(0XCC0B1223)
) {
    Box(modifier.padding(start = 20.dp, end = 12.dp)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .offset(y = 16.dp)
                .border(width = (0.5).dp, color = borderColor, shape = shape)
                .background(color = backgroundColor, shape = shape)
                .fillMaxWidth()
                .height(242.dp)
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
        ) {
            PlanetNameAndDescriptionColumn(
                name = planet.name,
                description = planet.description,
                modifier = Modifier.padding(start = 137.dp, top = 14.dp)
            )
            PlanetInfoRow(
                firstVariantImage = ImageVector.vectorResource(planet.weight.imageId),
                firstVariantTitle = stringResource(planet.weight.titleId),
                firstVariantValue = planet.weight.displayWeightValue(),
                secondVariantImage = ImageVector.vectorResource(planet.dayHours.imageId),
                secondVariantTitle = stringResource(planet.dayHours.titleId),
                secondVariantValue = "${planet.dayHours.dayHours} ${stringResource(R.string.hours)}",
                modifier = Modifier.padding(top = 38.dp)
            )
            Box(
                Modifier
                    .padding(horizontal = 16.dp)
                    .background(color = Color.White.copy(0.16f))
                    .height((0.5).dp)
                    .fillMaxWidth()
            )
            PlanetInfoRow(
                firstVariantImage = ImageVector.vectorResource(planet.temperature.imageId),
                firstVariantTitle = stringResource(planet.temperature.titleId),
                firstVariantValue = planet.weight.displayWeightValue(),
                secondVariantImage = ImageVector.vectorResource(planet.additionalInfo.imageId),
                secondVariantTitle = stringResource(planet.additionalInfo.titleId),
                secondVariantValue = planet.additionalInfo.value,
            )
        }
        PlanetImage(
            contentDescription = planet.name,
            painter = painterResource(planet.imageId),
            shadowColor = planet.shadowColor,
            shadowAlpha = 0.5f,
            modifier = Modifier
                .padding(start = 16.dp)
                .size(112.dp, 104.dp)
        )
    }
}

@Composable
private fun PlanetInfoRow(
    firstVariantImage: ImageVector,
    firstVariantTitle: String,
    firstVariantValue: String,
    secondVariantImage: ImageVector,
    secondVariantTitle: String,
    secondVariantValue: String,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
    ) {
        PlanetInfo(
            image = firstVariantImage,
            title = firstVariantTitle,
            value = firstVariantValue,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier
                .padding(horizontal = 16.dp)
                .background(color = Color.White.copy(0.16f))
                .size((0.5).dp, 30.dp)
        )
        PlanetInfo(
            image = secondVariantImage,
            title = secondVariantTitle,
            value = secondVariantValue,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlanetImage(
    painter: Painter,
    contentDescription: String,
    shadowColor: Color,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 50.dp,
    shadowYOffset: Dp = 0.dp,
    shadowXOffset: Dp = 0.dp,
    shadowAlpha: Float = 1f,
    shadowShape: Shape = CircleShape
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier
            .dropShadow(shape = shadowShape) {
                color = shadowColor
                offset = Offset(shadowXOffset.toPx(), shadowYOffset.toPx())
                radius = blurRadius.toPx()
                alpha = shadowAlpha
            }
    )
}

@Composable
private fun SingleLineText(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    Text(
        text = text,
        color = color,
        overflow = overflow,
        maxLines = 1,
        style = style,
        modifier = modifier
    )
}

@Composable
private fun PlanetInfo(
    image: ImageVector,
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = image,
            contentDescription = value,
            tint = Color.White.copy(0.66f),
            modifier = Modifier
                .size(20.dp)
                .align(Alignment.CenterVertically)
        )
        PlanetInfoTitleAndValueColumn(
            title = title,
            value = value
        )
    }
}

@Composable
private fun Arrows() {
    val infiniteTransition = rememberInfiniteTransition(label = "arrows alpha")
    val bottomArrowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = InfiniteRepeatableSpec(
            animation = tween(delayMillis = 1, easing = LinearEasing),
        )
    )
    val centerArrowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = InfiniteRepeatableSpec(
            animation = tween(delayMillis = 1, easing = LinearEasing)
        )
    )
    val topArrowAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = InfiniteRepeatableSpec(
            animation = tween(delayMillis = 1, easing = LinearEasing)
        )
    )

    Icon(
        imageVector = ImageVector.vectorResource(R.drawable.ic_arrow_up_bold),
        contentDescription = "arrow up",
        tint = Color.White,
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer {
                alpha = topArrowAlpha
            }
    )
    Icon(
        imageVector = ImageVector.vectorResource(R.drawable.ic_arrow_up_bold),
        contentDescription = "arrow up",
        tint = Color.White,
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer {
                translationY = -4.dp.toPx()
                alpha = centerArrowAlpha
            }
    )
    Icon(
        imageVector = ImageVector.vectorResource(R.drawable.ic_arrow_up_bold),
        contentDescription = "arrow up",
        tint = Color.White,
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer {
                translationY = -4.dp.toPx()
                alpha = bottomArrowAlpha
            }
    )
    SingleLineText(
        text = "Swipe up to explore",
        color = Color.White,
        style = TextStyle(
            fontFamily = RubikFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            letterSpacing = (0.25).sp
        )
    )
}

@Composable
private fun PlanetNameAndDescriptionColumn(
    name: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        SingleLineText(
            text = name,
            color = Color.White.copy(0.88f),
            style = TextStyle(
                fontFamily = RubikFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = (0.25).sp
            )
        )
        SingleLineText(
            text = description,
            color = Color.White.copy(0.66f),
            style = TextStyle(
                fontFamily = RubikFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                letterSpacing = (0.25).sp
            )
        )
    }
}

@Composable
private fun PlanetInfoTitleAndValueColumn(
    title: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SingleLineText(
            text = title,
            color = Color.White.copy(0.66f),
            style = TextStyle(
                fontFamily = RubikFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                letterSpacing = (0.25).sp
            )
        )
        SingleLineText(
            text = value,
            color = Color.White.copy(0.88f),
            style = TextStyle(
                fontFamily = RubikFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                letterSpacing = (0.25).sp
            )
        )
    }
}


private val planets = listOf(
    Planet(
        imageId = R.drawable.saturn,
        name = "Saturn",
        description = "The Ring Master",
        shadowColor = Color(0x80AB4F20),
        weight = Planet.Weight(
            imageId = R.drawable.ic_weight,
            titleId = R.string.you_would_weigh,
            minWeight = 70,
            maxWeight = 74
        ),
        dayHours = Planet.DayHours(
            imageId = R.drawable.ic_day_hours,
            titleId = R.string.one_day,
            dayHours = 10.7f
        ),
        temperature = Planet.Temperature(
            imageId = R.drawable.ic_temperature,
            titleId = R.string.temperature,
            valueInCelsius = -178,
            note = "Bring a jacket"
        ),
        additionalInfo = Planet.AdditionalInfo(
            imageId = R.drawable.ic_aditional_info,
            titleId = R.string.additional_info,
            value = "Lighter than water"
        )
    ),
    Planet(
        imageId = R.drawable.mars,
        name = "Mars",
        description = "The next colony",
        shadowColor = Color(0x80FF844E),
        weight = Planet.Weight(
            imageId = R.drawable.ic_weight,
            titleId = R.string.you_would_weigh,
            minWeight = 70,
            maxWeight = 27
        ),
        dayHours = Planet.DayHours(
            imageId = R.drawable.ic_day_hours,
            titleId = R.string.one_day,
            dayHours = 24.6f
        ),
        temperature = Planet.Temperature(
            imageId = R.drawable.ic_temperature,
            titleId = R.string.temperature,
            valueInCelsius = -65,
            note = "Bring a jacket"
        ),
        additionalInfo = Planet.AdditionalInfo(
            imageId = R.drawable.ic_aditional_info,
            titleId = R.string.additional_info,
            value = "Red Dust Storms"
        )
    ),
    Planet(
        imageId = R.drawable.mercury,
        name = "Mercury",
        description = "The Fastest Planet",
        shadowColor = Color(0x80095B91),
        weight = Planet.Weight(
            imageId = R.drawable.ic_weight,
            titleId = R.string.you_would_weigh,
            minWeight = 70,
            maxWeight = 26
        ),
        dayHours = Planet.DayHours(
            imageId = R.drawable.ic_day_hours,
            titleId = R.string.one_day,
            dayHours = 1408f
        ),
        temperature = Planet.Temperature(
            imageId = R.drawable.ic_temperature,
            titleId = R.string.temperature,
            valueInCelsius = 167
        ),
        additionalInfo = Planet.AdditionalInfo(
            imageId = R.drawable.ic_aditional_info,
            titleId = R.string.additional_info,
            value = "Birthday every 88 days"
        )
    ),
    Planet(
        imageId = R.drawable.venus,
        name = "Venus",
        description = "The Toxic Beauty",
        shadowColor = Color(0x80C69E4A),
        weight = Planet.Weight(
            imageId = R.drawable.ic_weight,
            titleId = R.string.you_would_weigh,
            minWeight = 70,
            maxWeight = 63
        ),
        dayHours = Planet.DayHours(
            imageId = R.drawable.ic_day_hours,
            titleId = R.string.one_day,
            dayHours = 243f
        ),
        temperature = Planet.Temperature(
            imageId = R.drawable.ic_temperature,
            titleId = R.string.temperature,
            valueInCelsius = 465
        ),
        additionalInfo = Planet.AdditionalInfo(
            imageId = R.drawable.ic_aditional_info,
            titleId = R.string.additional_info,
            value = "Sun rises from West"
        )
    ),
    Planet(
        imageId = R.drawable.jupiter,
        name = "Jupiter",
        description = "The Heavy Giant",
        shadowColor = Color(0x80FF8332),
        weight = Planet.Weight(
            imageId = R.drawable.ic_weight,
            titleId = R.string.you_would_weigh,
            minWeight = 70,
            maxWeight = 177
        ),
        dayHours = Planet.DayHours(
            imageId = R.drawable.ic_day_hours,
            titleId = R.string.one_day,
            dayHours = 9.9f
        ),
        temperature = Planet.Temperature(
            imageId = R.drawable.ic_temperature,
            titleId = R.string.temperature,
            valueInCelsius = -110,
            note = "Bring a jacket"
        ),
        additionalInfo = Planet.AdditionalInfo(
            imageId = R.drawable.ic_aditional_info,
            titleId = R.string.additional_info,
            value = "Has 95 Moons"
        )
    ),
    Planet(
        imageId = R.drawable.uranus,
        name = "Uranus",
        description = "The Lazy Iceberg",
        shadowColor = Color(0x8031CFDB),
        weight = Planet.Weight(
            imageId = R.drawable.ic_weight,
            titleId = R.string.you_would_weigh,
            minWeight = 70,
            maxWeight = 62
        ),
        dayHours = Planet.DayHours(
            imageId = R.drawable.ic_day_hours,
            titleId = R.string.one_day,
            dayHours = 17f
        ),
        temperature = Planet.Temperature(
            imageId = R.drawable.ic_temperature,
            titleId = R.string.temperature,
            valueInCelsius = -224,
            note = " Bring 3 jacket"
        ),
        additionalInfo = Planet.AdditionalInfo(
            imageId = R.drawable.ic_aditional_info,
            titleId = R.string.additional_info,
            value = "diamond Shower"
        )
    ),
    Planet(
        imageId = R.drawable.neptune,
        name = "Neptune",
        description = "The Windy World",
        shadowColor = Color(0x802CA6DB),
        weight = Planet.Weight(
            imageId = R.drawable.ic_weight,
            titleId = R.string.you_would_weigh,
            minWeight = 70,
            maxWeight = 79
        ),
        dayHours = Planet.DayHours(
            imageId = R.drawable.ic_day_hours,
            titleId = R.string.one_day,
            dayHours = 16f
        ),
        temperature = Planet.Temperature(
            imageId = R.drawable.ic_temperature,
            titleId = R.string.temperature,
            valueInCelsius = -214,
            note = "Bring 3 jacket"
        ),
        additionalInfo = Planet.AdditionalInfo(
            imageId = R.drawable.ic_aditional_info,
            titleId = R.string.additional_info,
            value = "Wind faster than Sound"
        )
    )
)