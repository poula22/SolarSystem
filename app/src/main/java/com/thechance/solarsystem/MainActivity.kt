package com.thechance.solarsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.asFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thechance.solarsystem.ui.theme.SolarSystemTheme

data class Planet(
    val name: String,
    val description: String,
    @param:DrawableRes val imageId: Int,
    val additionalInfo: AdditionalInfo,
    val weight: Weight,
    val dayHours: DayHours,
    val temperature: Temperature,
    val shadowColor: Color
) {
    data class Weight(
        @param:DrawableRes val imageId: Int,
        @param:StringRes val titleId: Int,
        val minWeight: Byte,
        val maxWeight: Byte,
    ) {
        fun displayWeightValue() = "$minWeight → $maxWeight"
    }

    data class DayHours(
        @param:DrawableRes val imageId: Int,
        @param:StringRes val titleId: Int,
        val dayHours: Float
    )

    data class Temperature(
        @param:DrawableRes val imageId: Int,
        @param:StringRes val titleId: Int,
        val valueInCelsius: Byte,
        val note: String
    )

    data class AdditionalInfo(
        @param:DrawableRes val imageId: Int,
        @param:StringRes val titleId: Int,
        val value: String,
    )
}

class ActivityNestedScrollConnection(
    private val screenSize: DpSize,
    private val density: Density
) : NestedScrollConnection {
    private val earthMaxScale = (screenSize.height * 0.805f) / 200.dp
    private val _earthYTranslation = mutableFloatStateOf(0f)
    private val _earthScale = mutableFloatStateOf(earthMaxScale)
    private val _earthTextYPosition = mutableFloatStateOf(0f)
    private val _starsAlpha = mutableFloatStateOf(0.66f)
    private val maxTextYPosition = with(density) { 286.dp.toPx() }
    private val earthEndYTranslation = with(density) {
        (-screenSize.height + 276.dp).toPx()
    }
    val earthYTranslation = _earthYTranslation.asFloatState()
    val earthScale = _earthScale.asFloatState()
    val earthTextYPosition = _earthTextYPosition.asFloatState()
    val starsAlpha = _starsAlpha.asFloatState()

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        val delta = available.y
        val progress = delta / earthEndYTranslation
        val newEarthYTranslation = earthYTranslation.floatValue + delta
        val newEarthScale = _earthScale.floatValue - progress * (earthMaxScale - 1)
        val newEarthTextYPosition = _earthTextYPosition.floatValue - delta
        val newStartsAlpha = _starsAlpha.floatValue + (progress * 0.34f)
        _earthYTranslation.floatValue = newEarthYTranslation.coerceIn(
            earthEndYTranslation,
            0f
        )
        _earthScale.floatValue = newEarthScale.coerceIn(1f, earthMaxScale)
        _earthTextYPosition.floatValue = newEarthTextYPosition.coerceIn(
            0f,
            maxTextYPosition
        )
        _starsAlpha.floatValue = newStartsAlpha.coerceIn(0.66f, 1f)
        return Offset.Zero
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SolarSystemTheme {
                ActivityContent()
            }
        }
    }
}


@Composable
private fun ActivityContent() {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current
    val nestedScrollConnection = remember {
        ActivityNestedScrollConnection(
            screenSize = window.containerDpSize,
            density = density
        )
    }

    Box(
        modifier = Modifier
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to Color(0xFF020D3C),
                        0.57f to Color(0xFF0F172A),
                        0.75f to Color(0xFF060816),
                        1f to Color(0x00000000)
                    ),
                    startY = window.containerDpSize.height.value,
                    endY = 0f
                )
            )
            .background(color = Color(0xFF0D0608))
            .systemBarsPadding()
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {
        Image(
            painter = painterResource(R.drawable.background_starts),
            contentDescription = stringResource(R.string.starts_in_background),
            modifier = Modifier
                .fillMaxSize()
                .alpha(nestedScrollConnection.starsAlpha.floatValue)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Box(Modifier.size(window.containerDpSize)) {
                PlanetImage(
                    painter = painterResource(R.drawable.earth),
                    contentDescription = stringResource(R.string.earth),
                    shadowColor = Color(0X404197E7),
                    shadowYOffset = (-12).dp,
                    blurRadius = 50.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(200.dp)
                        .padding(top = 36.dp)
                        .graphicsLayer {
                            translationY = nestedScrollConnection.earthYTranslation.floatValue
                            scaleX = nestedScrollConnection.earthScale.floatValue
                            scaleY = nestedScrollConnection.earthScale.floatValue
                            shape = CircleShape
                        }
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 98.dp)
                        .graphicsLayer {
                            translationY =
                                (-286).dp.toPx() + nestedScrollConnection.earthTextYPosition.floatValue
                        }
                ) {
                    SingleLineText(
                        text = stringResource(R.string.earth),
                        style = TextStyle(
                            //todo font family Rubik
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
                        text = stringResource(R.string.a_tiny_blue_world),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        style = TextStyle(
                            //todo font family Lily Script One
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.sp,
                            lineHeight = 16.sp,
                            letterSpacing = (0.25).sp
                        ),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 56.dp)
                        .graphicsLayer {
                            translationY = -nestedScrollConnection.earthTextYPosition.floatValue
                        }
                ) {
                    SingleLineText(
                        text = stringResource(R.string.earth),
                        style = TextStyle(
                            //todo font family Rubik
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
                        color = Color.White,
                        style = TextStyle(
                            //todo font family Lily Script One
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.sp,
                            lineHeight = 16.sp,
                            letterSpacing = (0.25).sp
                        ),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }

}

@Composable
private fun PlanetCard(
    planet: Planet,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = Color(0XFF2F2E2E),
    backgroundColor: Color = Color(0XCC0B1223)
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .clip(shape)
            .border(width = (0.5).dp, color = borderColor)
            .background(color = backgroundColor)
            .fillMaxWidth()
            .height(242.dp)
            .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
    ) {
        PlanetCardHeader(
            name = planet.name,
            description = planet.description,
            shadowColor = planet.shadowColor,
            painter = painterResource(planet.imageId),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        PlanetInfoRow(
            firstVariantImage = ImageVector.vectorResource(planet.weight.imageId),
            firstVariantTitle = stringResource(planet.weight.titleId),
            firstVariantValue = planet.weight.displayWeightValue(),
            secondVariantImage = ImageVector.vectorResource(planet.dayHours.imageId),
            secondVariantTitle = stringResource(planet.dayHours.titleId),
            secondVariantValue = "${planet.dayHours.dayHours} ${stringResource(R.string.hours)}",
        )
        Box(
            Modifier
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
}

@Composable
private fun PlanetCardHeader(
    name: String,
    description: String,
    shadowColor: Color,
    painter: Painter,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
    ) {
        PlanetImage(
            contentDescription = name,
            painter = painter,
            shadowColor = shadowColor,
            modifier = Modifier
                .offset(y = (-16).dp)
                .size(112.dp, 104.dp)
        )
        PlanetNameAndDescriptionColumn(
            name = name,
            description = description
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
    blurRadius: Dp = 100.dp,
    shadowYOffset: Dp = 0.dp,
    shadowXOffset: Dp = 0.dp
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier
            .dropShadow(shape = RectangleShape) {
                color = shadowColor
                offset = Offset(shadowXOffset.toPx(), shadowYOffset.toPx())
                radius = blurRadius.toPx()
            }
    )
}

@Composable
private fun SingleLineText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    Text(
        text = text,
        color = Color.White,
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
            modifier = Modifier
                .padding(vertical = 6.dp)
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
private fun RowScope.PlanetNameAndDescriptionColumn(
    name: String,
    description: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.weight(1f)
    ) {
        SingleLineText(
            text = name,
            style = TextStyle(
                //todo fontFamily Rubik
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = (0.25).sp
            ),
            modifier = Modifier.weight(1f)
        )
        SingleLineText(
            text = description,
            style = TextStyle(
                //todo fontFamily Rubik
                color = Color.White,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                letterSpacing = (0.25).sp
            ),
            modifier = Modifier.weight(1f)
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
            style = TextStyle(
                //todo fontFamily Rubik
                color = Color.White,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                letterSpacing = (0.25).sp
            ),
            modifier = Modifier.weight(1f)
        )
        SingleLineText(
            text = value,
            style = TextStyle(
                //todo fontFamily Rubik
                color = Color.White,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                letterSpacing = (0.25).sp
            ),
            modifier = Modifier.weight(1f)
        )
    }
}