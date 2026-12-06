package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AtmosphereMood
import com.example.ui.theme.ClearDayBottom
import com.example.ui.theme.ClearDayMid
import com.example.ui.theme.ClearDayTop
import com.example.ui.theme.ClearNightBottom
import com.example.ui.theme.ClearNightMid
import com.example.ui.theme.ClearNightTop
import com.example.ui.theme.FogBottom
import com.example.ui.theme.FogMid
import com.example.ui.theme.FogTop
import com.example.ui.theme.HumidityCyan
import com.example.ui.theme.OvercastBottom
import com.example.ui.theme.OvercastMid
import com.example.ui.theme.OvercastTop
import com.example.ui.theme.PartlyCloudyDayBottom
import com.example.ui.theme.PartlyCloudyDayMid
import com.example.ui.theme.PartlyCloudyDayTop
import com.example.ui.theme.PressureViolet
import com.example.ui.theme.RainBottom
import com.example.ui.theme.RainMid
import com.example.ui.theme.RainTop
import com.example.ui.theme.SnowBottom
import com.example.ui.theme.SnowMid
import com.example.ui.theme.SnowTop
import com.example.ui.theme.ThunderBottom
import com.example.ui.theme.ThunderMid
import com.example.ui.theme.ThunderTop
import com.example.ui.theme.UvAmber
import com.example.ui.theme.UvOrange
import com.example.ui.theme.UvRed
import com.example.ui.theme.WindMint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AtmosphericBackdrop(
  mood: AtmosphereMood,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val (targetTop, targetMid, targetBottom, targetGlow) =
    when (mood) {
      AtmosphereMood.CLEAR_DAY ->
        listOf(ClearDayTop, ClearDayMid, ClearDayBottom, Color(0x55FDE68A))
      AtmosphereMood.CLEAR_NIGHT ->
        listOf(ClearNightTop, ClearNightMid, ClearNightBottom, Color(0x3360A5FA))
      AtmosphereMood.PARTLY_CLOUDY_DAY ->
        listOf(PartlyCloudyDayTop, PartlyCloudyDayMid, PartlyCloudyDayBottom, Color(0x44BAE6FD))
      AtmosphereMood.PARTLY_CLOUDY_NIGHT ->
        listOf(ClearNightTop, Color(0xFF1A2947), Color(0xFF263B63), Color(0x3393C5FD))
      AtmosphereMood.OVERCAST ->
        listOf(OvercastTop, OvercastMid, OvercastBottom, Color(0x28CBD5E1))
      AtmosphereMood.FOG -> listOf(FogTop, FogMid, FogBottom, Color(0x33E2E8F0))
      AtmosphereMood.RAIN -> listOf(RainTop, RainMid, RainBottom, Color(0x3338BDF8))
      AtmosphereMood.SNOW -> listOf(SnowTop, SnowMid, SnowBottom, Color(0x44E0F2FE))
      AtmosphereMood.THUNDER ->
        listOf(ThunderTop, ThunderMid, ThunderBottom, Color(0x33A78BFA))
    }

  val topColor by animateColorAsState(targetTop, tween(600), label = "skyTop")
  val midColor by animateColorAsState(targetMid, tween(600), label = "skyMid")
  val bottomColor by animateColorAsState(targetBottom, tween(600), label = "skyBottom")
  val glowColor by animateColorAsState(targetGlow, tween(600), label = "skyGlow")

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(topColor, midColor, bottomColor)))
        .drawBehind {
          val glowRadius = size.width * 0.72f
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(glowColor, Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.14f),
                radius = glowRadius,
              ),
            radius = glowRadius,
            center = Offset(size.width * 0.82f, size.height * 0.14f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.45f),
                radius = size.width * 0.6f,
              ),
            radius = size.width * 0.6f,
            center = Offset(size.width * 0.15f, size.height * 0.45f),
          )
        },
    content = content,
  )
}

@Composable
fun WeatherGlyph(
  code: Int,
  isDay: Boolean,
  size: Dp = 28.dp,
  contentDescription: String? = null,
) {
  val (icon, tint) =
    when (code) {
      0, 1 ->
        if (isDay) Icons.Rounded.WbSunny to Color(0xFFFCD34D)
        else Icons.Rounded.NightsStay to Color(0xFFBFDBFE)
      2 ->
        if (isDay) Icons.Rounded.WbCloudy to Color(0xFFE0F2FE)
        else Icons.Rounded.FilterDrama to Color(0xFFCBD5E1)
      3 -> Icons.Rounded.Cloud to Color(0xFFCBD5E1)
      45, 48 -> Icons.Rounded.Grain to Color(0xFFCBD5E1)
      51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 ->
        Icons.Rounded.WaterDrop to HumidityCyan
      71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit to Color(0xFFE0F2FE)
      95, 96, 99 -> Icons.Rounded.Thunderstorm to Color(0xFFFBBF24)
      else -> Icons.Rounded.Cloud to Color(0xFFE2E8F0)
    }

  Icon(
    imageVector = icon,
    contentDescription = contentDescription,
    tint = tint,
    modifier = Modifier.size(size),
  )
}

@Composable
fun HumidityProgressBar(humidityPercent: Int, modifier: Modifier = Modifier) {
  val fraction = (humidityPercent.coerceIn(0, 100)) / 100f
  Canvas(modifier = modifier.fillMaxWidth().height(8.dp)) {
    val corner = CornerRadius(size.height / 2f, size.height / 2f)
    drawRoundRect(
      color = Color.White.copy(alpha = 0.14f),
      cornerRadius = corner,
      size = size,
    )
    if (fraction > 0f) {
      drawRoundRect(
        brush =
          Brush.horizontalGradient(
            listOf(HumidityCyan.copy(alpha = 0.7f), HumidityCyan, Color(0xFF7DD3FC))
          ),
        cornerRadius = corner,
        size = Size(width = (size.width * fraction).coerceAtLeast(size.height), height = size.height),
      )
    }
  }
}

@Composable
fun WindCompassGauge(degrees: Int, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(54.dp)) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = (size.minDimension / 2f) - 4.dp.toPx()

    drawCircle(
      color = Color.White.copy(alpha = 0.16f),
      radius = radius,
      center = center,
      style = Stroke(width = 2.dp.toPx()),
    )

    for (i in 0 until 8) {
      val angleRad = (i * 45.0 - 90.0) * PI / 180.0
      val inner = radius - if (i % 2 == 0) 5.dp.toPx() else 3.dp.toPx()
      drawLine(
        color = Color.White.copy(alpha = if (i == 0) 0.85f else 0.3f),
        start =
          Offset(
            center.x + (inner * cos(angleRad)).toFloat(),
            center.y + (inner * sin(angleRad)).toFloat(),
          ),
        end =
          Offset(
            center.x + (radius * cos(angleRad)).toFloat(),
            center.y + (radius * sin(angleRad)).toFloat(),
          ),
        strokeWidth = if (i == 0) 2.dp.toPx() else 1.2.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }

    val pointerAngle = (degrees - 90.0) * PI / 180.0
    val tip =
      Offset(
        center.x + ((radius - 6.dp.toPx()) * cos(pointerAngle)).toFloat(),
        center.y + ((radius - 6.dp.toPx()) * sin(pointerAngle)).toFloat(),
      )
    val tail =
      Offset(
        center.x - ((radius * 0.42f) * cos(pointerAngle)).toFloat(),
        center.y - ((radius * 0.42f) * sin(pointerAngle)).toFloat(),
      )
    drawLine(
      color = WindMint,
      start = tail,
      end = tip,
      strokeWidth = 3.dp.toPx(),
      cap = StrokeCap.Round,
    )
    drawCircle(color = WindMint, radius = 4.dp.toPx(), center = tip)
    drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = center)
  }
}

@Composable
fun UvSpectrumBar(uvIndex: Double, modifier: Modifier = Modifier) {
  val fraction = (uvIndex / 12.0).toFloat().coerceIn(0f, 1f)
  Canvas(modifier = modifier.fillMaxWidth().height(12.dp)) {
    val barHeight = 6.dp.toPx()
    val topOffset = (size.height - barHeight) / 2f
    val corner = CornerRadius(barHeight / 2f, barHeight / 2f)

    drawRoundRect(
      brush =
        Brush.horizontalGradient(
          listOf(Color(0xFF34D399), UvAmber, UvOrange, UvRed, Color(0xFFC084FC))
        ),
      topLeft = Offset(0f, topOffset),
      size = Size(size.width, barHeight),
      cornerRadius = corner,
    )

    val dotX = (size.width * fraction).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
    val dotCenter = Offset(dotX, size.height / 2f)
    drawCircle(color = Color(0xFF0F172A), radius = 6.dp.toPx(), center = dotCenter)
    drawCircle(color = Color.White, radius = 4.2.dp.toPx(), center = dotCenter)
  }
}

@Composable
fun BarometerArcGauge(pressureHpa: Double, modifier: Modifier = Modifier) {
  val normalized = ((pressureHpa - 970.0) / 80.0).toFloat().coerceIn(0f, 1f)
  Canvas(modifier = modifier.size(64.dp, 42.dp)) {
    val strokeWidth = 4.5.dp.toPx()
    val arcSize = Size(size.width - strokeWidth, (size.width - strokeWidth))
    val topLeft = Offset(strokeWidth / 2f, 4.dp.toPx())

    drawArc(
      color = Color.White.copy(alpha = 0.16f),
      startAngle = 180f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )

    drawArc(
      brush = Brush.horizontalGradient(listOf(HumidityCyan, PressureViolet, UvAmber)),
      startAngle = 180f,
      sweepAngle = 180f * normalized,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )

    val angleRad = (180.0 + (180.0 * normalized)) * PI / 180.0
    val center = Offset(size.width / 2f, topLeft.y + arcSize.height / 2f)
    val radius = arcSize.width / 2f
    val dot =
      Offset(
        center.x + (radius * cos(angleRad)).toFloat(),
        center.y + (radius * sin(angleRad)).toFloat(),
      )
    drawCircle(color = Color.White, radius = 4.dp.toPx(), center = dot)
  }
}

@Composable
fun TemperatureRangeBar(
  dayMinC: Double,
  dayMaxC: Double,
  globalMinC: Double,
  globalMaxC: Double,
  modifier: Modifier = Modifier,
) {
  val span = (globalMaxC - globalMinC).coerceAtLeast(1.0)
  val startFraction = ((dayMinC - globalMinC) / span).toFloat().coerceIn(0f, 0.92f)
  val endFraction = ((dayMaxC - globalMinC) / span).toFloat().coerceIn(startFraction + 0.08f, 1f)

  Canvas(modifier = modifier.height(6.dp)) {
    val corner = CornerRadius(size.height / 2f, size.height / 2f)
    drawRoundRect(
      color = Color.White.copy(alpha = 0.14f),
      cornerRadius = corner,
      size = size,
    )
    val startX = size.width * startFraction
    val barWidth = (size.width * (endFraction - startFraction)).coerceAtLeast(size.height)
    drawRoundRect(
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color(0xFF38BDF8), Color(0xFFFBBF24), Color(0xFFF97316)),
          startX = 0f,
          endX = size.width,
        ),
      topLeft = Offset(startX, 0f),
      size = Size(barWidth, size.height),
      cornerRadius = corner,
    )
  }
}
