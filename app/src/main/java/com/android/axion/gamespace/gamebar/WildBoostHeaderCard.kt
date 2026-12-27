/*
 * Copyright (C) 2025-2026 AxionOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.android.axion.gamespace.gamebar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Shader
import android.media.AudioManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.animateDpAsState
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.android.axion.gamespace.R
import com.android.axion.gamespace.gamebar.fps.FpsInteractor
import com.android.axion.gamespace.gamebar.tiles.TileRepository
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BalancedGlow = Color(0xFF38BDF8)
private val BalancedCore = Color(0xFF93E5FF)
private val BalancedDeep = Color(0xFF2563EB)
private val BalancedPill = Color(0xFF3D7EFF)

private val WildGlow = Color(0xFFFF4D00)
private val WildCore = Color(0xFFFF9E5E)
private val WildDeep = Color(0xFFB71C1C)
private val WildPill = Color(0xFFB7261C)

private val CardSurfaceDark = Color(0xFF1D1F23)
private val GaugeInnerDark = Color(0xFF17191D)
private val SwitcherTrackDark = Color(0xFF2E3136)
private val UnfilledTickDark = Color(0xFF3B3F46)

@Composable
fun WildBoostHeaderCard(
    modifier: Modifier = Modifier,
    headerExpanded: Boolean = false,
    time: String,
    currentMode: GameMode,
    onModeChange: (GameMode) -> Unit,
    fpsInteractor: FpsInteractor,
    onToggleExpand: () -> Unit,
    onEditClick: () -> Unit,
    tileRepository: TileRepository,
) {
    val batteryInfo = rememberBatteryInfo()
    val systemStats = rememberSystemUsageStats()
    LaunchedEffect(Unit) {
        fpsInteractor.start()
    }
    val fpsText by fpsInteractor.fpsText.collectAsState(initial = "--")
    val currentFps by fpsInteractor.currentFps.collectAsState(initial = 0f)
    val maxFps by fpsInteractor.dynamicMaxFps.collectAsState(initial = 60f)

    val isWildBoost = currentMode == GameMode.Performance

    val colorSpec = tween<Color>(durationMillis = 480, easing = FastOutSlowInEasing)
    val glowColor by animateColorAsState(
        targetValue = if (isWildBoost) WildGlow else BalancedGlow,
        animationSpec = colorSpec,
        label = "wb_glow_color",
    )
    val coreColor by animateColorAsState(
        targetValue = if (isWildBoost) WildCore else BalancedCore,
        animationSpec = colorSpec,
        label = "wb_core_color",
    )
    val deepColor by animateColorAsState(
        targetValue = if (isWildBoost) WildDeep else BalancedDeep,
        animationSpec = colorSpec,
        label = "wb_deep_color",
    )

    val surgeAnim = remember { Animatable(0f) }
    val sweepAnim = remember { Animatable(0f) }
    var previousMode by remember { mutableStateOf(isWildBoost) }

    var previousRippleMode by remember { mutableStateOf(isWildBoost) }

    LaunchedEffect(isWildBoost) {
        if (previousMode != isWildBoost) {
            previousMode = isWildBoost
            surgeAnim.snapTo(0f)
            surgeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            )
            surgeAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
        }
    }

    LaunchedEffect(isWildBoost) {
        if (previousRippleMode != isWildBoost) {
            previousRippleMode = isWildBoost
            sweepAnim.snapTo(0f)
            sweepAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "wb_pulse")
    val ambientPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isWildBoost) 1300 else 2200,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "wb_ambient_pulse",
    )

    val cpuFraction by animateFloatAsState(
        targetValue = (systemStats.cpuPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "cpu_fraction",
    )
    val gpuFraction by animateFloatAsState(
        targetValue = (systemStats.gpuPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "gpu_fraction",
    )
    val fpsFraction by animateFloatAsState(
        targetValue = if (maxFps > 0f) (currentFps / maxFps).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "fps_fraction",
    )

    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec())
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CardSurfaceDark,
                        Color(0xFF181A1E),
                    )
                )
            )

            .padding(horizontal = 9.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
        ) {
            val gaugeCenterYFraction = 0.50f
            val surge = surgeAnim.value

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * gaugeCenterYFraction
                val ringRadius = (size.height * 0.33f).coerceIn(36.dp.toPx(), 40.dp.toPx())
                val animP = sweepAnim.value
                val hasAnim = animP > 0.001f && animP < 0.999f
                val beamWave = if (hasAnim) sin(animP * PI).toFloat() else 0f
                val beamBoost = 0.55f * beamWave
                val intensity = ambientPulse + surge * 0.78f

                val auraRadius = (ringRadius * (1.36f + surge * 0.18f)).coerceAtMost(cy - 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = ((0.44f + surge * 0.35f) * intensity).coerceAtMost(0.92f)),
                            deepColor.copy(alpha = (0.16f * intensity).coerceAtMost(0.45f)),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = auraRadius,
                    ),
                    radius = auraRadius,
                    center = Offset(cx, cy),
                )

                val wingSpread = size.width * (0.42f + 0.14f * beamWave + surge * 0.02f).coerceAtMost(0.50f)
                drawIntoCanvas { canvas ->
                    val nativeCanvas = canvas.nativeCanvas
                    fun drawOpticalFlare(halfH: Float, blurDp: Float, startCol: Color, midCol: Color) {
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            style = android.graphics.Paint.Style.FILL
                            if (blurDp > 0f) {
                                maskFilter = BlurMaskFilter(blurDp.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                            }
                        }
                        for (sign in intArrayOf(-1, 1)) {
                            val sx = cx + sign * ringRadius * 0.86f
                            val ex = cx + sign * wingSpread
                            val ctrlX = cx + sign * ringRadius * 1.15f
                            val p = android.graphics.Path().apply {
                                moveTo(sx, cy - halfH)
                                quadTo(ctrlX, cy - halfH * 0.14f, ex, cy)
                                quadTo(ctrlX, cy + halfH * 0.14f, sx, cy + halfH)
                                close()
                            }
                            paint.shader = LinearGradient(
                                sx, cy, ex, cy,
                                intArrayOf(startCol.toArgb(), midCol.toArgb(), android.graphics.Color.TRANSPARENT),
                                floatArrayOf(0f, 0.45f, 1f),
                                Shader.TileMode.CLAMP,
                            )
                            nativeCanvas.drawPath(p, paint)
                        }
                    }

                    drawOpticalFlare(
                        halfH = ringRadius * (0.44f + surge * 0.10f),
                        blurDp = 5.5f,
                        startCol = glowColor.copy(alpha = ((0.78f + beamBoost) * intensity).coerceAtMost(1f)),
                        midCol = glowColor.copy(alpha = ((0.34f + beamBoost * 0.7f) * intensity).coerceAtMost(0.95f)),
                    )
                    drawOpticalFlare(
                        halfH = ringRadius * (0.18f + surge * 0.06f),
                        blurDp = 2.0f,
                        startCol = coreColor.copy(alpha = ((0.92f + beamBoost) * intensity).coerceAtMost(1f)),
                        midCol = coreColor.copy(alpha = ((0.48f + beamBoost * 0.65f) * intensity).coerceAtMost(0.95f)),
                    )
                    drawOpticalFlare(
                        halfH = ringRadius * (0.055f + beamBoost * 0.045f),
                        blurDp = 0.6f,
                        startCol = Color.White.copy(alpha = ((0.92f + beamBoost) * intensity).coerceAtMost(1f)),
                        midCol = coreColor.copy(alpha = ((0.35f + beamBoost * 0.6f) * intensity).coerceAtMost(0.85f)),
                    )
                }

                drawCircle(
                    color = GaugeInnerDark,
                    radius = ringRadius,
                    center = Offset(cx, cy),
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.07f),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx()),
                )

                val tickOuterR = ringRadius - 3.8.dp.toPx()
                val tickInnerR = ringRadius - 6.6.dp.toPx()
                val totalTicks = 60
                val baseLitTicks = if (currentFps > 0f) (fpsFraction * totalTicks).toInt() else 0
                val litTicks: Int
                val tickAlpha: Float
                if (hasAnim) {
                    if (animP < 0.45f) {
                        litTicks = ((animP / 0.45f) * totalTicks).toInt()
                        tickAlpha = 0.92f
                    } else {
                        val backT = (animP - 0.45f) / 0.55f
                        litTicks = (totalTicks + (baseLitTicks - totalTicks) * backT).toInt()
                        tickAlpha = 0.92f + (0.42f - 0.92f) * backT
                    }
                } else {
                    litTicks = baseLitTicks
                    tickAlpha = 0.42f
                }
                for (i in 0 until totalTicks) {
                    val deg = (i * (360f / totalTicks)) - 90f
                    val normalizedDeg = ((deg + 90f) % 360f + 360f) % 360f
                    if (normalizedDeg < 8f || normalizedDeg > 352f || normalizedDeg in 172f..188f) continue
                    val rad = deg * (PI / 180.0)
                    val start = Offset(
                        x = cx + (tickInnerR * cos(rad)).toFloat(),
                        y = cy + (tickInnerR * sin(rad)).toFloat(),
                    )
                    val end = Offset(
                        x = cx + (tickOuterR * cos(rad)).toFloat(),
                        y = cy + (tickOuterR * sin(rad)).toFloat(),
                    )
                    val isLit = i <= litTicks && (currentFps > 0f || hasAnim)
                    drawLine(
                        color = if (isLit) {
                            glowColor.copy(alpha = tickAlpha)
                        } else {
                            Color.White.copy(alpha = 0.16f)
                        },
                        start = start,
                        end = end,
                        strokeWidth = 1.0.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = time,
                    color = Color(0xFFD5D9E2),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                )

                Spacer(modifier = Modifier.weight(1f))

                CompactBatteryBadge(level = batteryInfo.level, isCharging = batteryInfo.isCharging)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = fpsText,
                    modifier = Modifier.graphicsLayer {
                        val popScale = 1f + 0.18f * surgeAnim.value
                        scaleX = popScale
                        scaleY = popScale
                    },
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 25.sp,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                )
                Text(
                    text = stringResource(R.string.fps_unit_label),
                    color = Color(0xFFB4B9C4),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.4.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                UsageMetricBlock(
                    label = stringResource(R.string.cpu_label),
                    percent = systemStats.cpuPercent,
                    fraction = cpuFraction,
                    barStartColor = deepColor,
                    barEndColor = glowColor,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.width(82.dp))

                UsageMetricBlock(
                    label = if (systemStats.gpuAvailable) {
                        stringResource(R.string.gpu_label)
                    } else {
                        stringResource(R.string.ram_label)
                    },
                    percent = systemStats.gpuPercent,
                    fraction = gpuFraction,
                    barStartColor = deepColor,
                    barEndColor = glowColor,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        WildBoostModeSwitcher(
            isWildBoost = isWildBoost,
            onSelectMode = onModeChange,
        )
    }
}

@Composable
private fun CompactBatteryBadge(
    level: Int,
    isCharging: Boolean,
) {
    val displayLevel = level.coerceIn(0, 100)
    val chargingGreen = Color(0xFF4ADE80)
    val outlineColor = if (isCharging) chargingGreen else Color(0xFFD5D9E2)
    val fillColor = when {
        isCharging -> chargingGreen
        displayLevel <= 15 -> Color(0xFFFF5252)
        else -> Color.White
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Canvas(modifier = Modifier.size(width = 22.dp, height = 11.dp)) {
            val strokePx = 1.dp.toPx()
            val nubW = 2.dp.toPx()
            val bodyW = size.width - nubW - 1.dp.toPx()
            val bodyH = size.height

            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(0f, 0f),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                style = Stroke(width = strokePx),
            )
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(bodyW + 1.dp.toPx(), bodyH * 0.28f),
                size = Size(nubW, bodyH * 0.44f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
            val pad = 2.dp.toPx()
            val innerW = (bodyW - pad * 2f) * (displayLevel / 100f)
            if (innerW > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(pad, pad),
                    size = Size(innerW, bodyH - pad * 2f),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                )
            }
            if (isCharging) {
                val cx = bodyW * 0.5f
                val cy = bodyH * 0.5f
                val boltH = bodyH * 0.82f
                val boltW = bodyH * 0.52f
                val boltPath = Path().apply {
                    moveTo(cx + boltW * 0.14f, cy - boltH * 0.5f)
                    lineTo(cx - boltW * 0.52f, cy + boltH * 0.06f)
                    lineTo(cx - boltW * 0.02f, cy + boltH * 0.06f)
                    lineTo(cx - boltW * 0.14f, cy + boltH * 0.5f)
                    lineTo(cx + boltW * 0.52f, cy - boltH * 0.06f)
                    lineTo(cx + boltW * 0.02f, cy - boltH * 0.06f)
                    close()
                }
                drawPath(
                    path = boltPath,
                    color = CardSurfaceDark,
                    style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round),
                )
                drawPath(
                    path = boltPath,
                    color = Color.White,
                )
            }
        }
        Text(
            text = if (level >= 0) "$displayLevel%" else "--%",
            color = if (isCharging) chargingGreen else Color(0xFFD5D9E2),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun UsageMetricBlock(
    label: String,
    percent: Int,
    fraction: Float,
    barStartColor: Color,
    barEndColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = label,
                color = Color(0xFFB4B9C4),
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$percent",
                color = Color.White,
                fontSize = 14.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                modifier = Modifier.alignByBaseline(),
            )
            Spacer(modifier = Modifier.width(1.dp))
            Text(
                text = "%",
                color = Color(0xFFB4B9C4),
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp),
        ) {
            val totalTicks = 22
            val tickGap = 1.6.dp.toPx()
            val tickW = ((size.width - tickGap * (totalTicks - 1)) / totalTicks).coerceAtLeast(1.dp.toPx())
            val fillWidth = size.width * fraction.coerceIn(0f, 1f)

            for (i in 0 until totalTicks) {
                val x = i * (tickW + tickGap)
                if (x + tickW <= fillWidth) continue
                drawRoundRect(
                    color = UnfilledTickDark,
                    topLeft = Offset(x, 0f),
                    size = Size(tickW, size.height),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                )
            }

            if (fillWidth > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(barStartColor, barEndColor),
                        startX = 0f,
                        endX = fillWidth.coerceAtLeast(1f),
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(fillWidth, size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun WildBoostModeSwitcher(
    isWildBoost: Boolean,
    onSelectMode: (GameMode) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val pillColor by animateColorAsState(
        targetValue = if (isWildBoost) WildPill else BalancedPill,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "switcher_pill_color",
    )
    val slideBias by animateFloatAsState(
        targetValue = if (isWildBoost) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "switcher_slide",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(29.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SwitcherTrackDark),
    ) {
        val halfWidth = maxWidth / 2f

        Box(
            modifier = Modifier
                .offset(x = halfWidth * slideBias)
                .width(halfWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(pillColor),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (isWildBoost) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMode(GameMode.Balanced)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.game_mode_balanced),
                    color = if (!isWildBoost) Color.White else Color(0xFFB0B5BF),
                    fontSize = 13.5.sp,
                    fontWeight = if (!isWildBoost) FontWeight.SemiBold else FontWeight.Medium,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (!isWildBoost) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectMode(GameMode.Performance)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.wild_boost),
                    color = if (isWildBoost) Color.White else Color(0xFFB0B5BF),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.6.sp,
                )
            }
        }
    }
}

@Composable
fun BoostFeatureCardsRow(
    isWildBoost: Boolean,
    tileRepository: TileRepository,
    onOpenNetworkPage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val wifiActive = tileRepository.isWifiBoostEnabled.value
    val syncActive = tileRepository.isSyncBoostEnabled.value
    val networkBoostActive = wifiActive || syncActive
    var lastFreedMb by remember { mutableStateOf<Long?>(null) }

    val activeAccent by animateColorAsState(
        targetValue = if (isWildBoost) WildPill else BalancedPill,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "feature_card_accent",
    )

    val networkSubtitle = when {
        wifiActive && syncActive -> stringResource(R.string.network_status_both)
        wifiActive -> stringResource(R.string.network_status_wifi)
        syncActive -> stringResource(R.string.network_status_sync)
        else -> stringResource(R.string.network_boost_opt_summary)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FeatureActionCard(
            title = stringResource(R.string.tile_network_boost),
            subtitle = networkSubtitle,
            iconRes = R.drawable.ic_network_boost,
            isActive = networkBoostActive,
            activeAccent = activeAccent,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenNetworkPage()
            },
            modifier = Modifier.weight(1f),
        )

        FeatureActionCard(
            title = stringResource(R.string.memory_clean_title),
            subtitle = lastFreedMb?.let { mb ->
                if (mb > 0) "${mb}MB freed" else stringResource(R.string.boost_memory)
            } ?: stringResource(R.string.memory_clean_summary),
            iconRes = R.drawable.ic_memory_clean,
            isActive = false,
            activeAccent = activeAccent,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                lastFreedMb = tileRepository.triggerMemoryBoost()
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FeatureActionCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    isActive: Boolean,
    activeAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (isActive) activeAccent else Color(0xFF282B30),
        animationSpec = tween(durationMillis = 260),
        label = "feat_bg",
    )
    val shape = RoundedCornerShape(15.dp)

    Row(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                lineHeight = 14.sp,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = if (isActive) Color.White.copy(alpha = 0.85f) else Color(0xFF9EA4B0),
                fontSize = 9.5.sp,
                maxLines = 1,
                lineHeight = 11.sp,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
            )
        }

        Icon(
            painter = painterResource(iconRes),
            contentDescription = title,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

private val TabMutedBlue = Color(0xFF4B82D6)
private val TabMutedRed = Color(0xFFC83A22)

@Composable
fun HyperOsTabTorchBackdrop(
    selectedTab: Int,
    isWildBoost: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent by animateColorAsState(
        targetValue = if (isWildBoost) TabMutedRed else TabMutedBlue,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "tab_torch_accent",
    )
    val anchorFrac by animateFloatAsState(
        targetValue = if (selectedTab == 0) 0.44f else 0.56f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "tab_torch_anchor",
    )
    val peakAlpha = if (isWildBoost) 0.11f else 0.13f
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp),
    ) {
        val w = size.width
        val h = size.height
        val cx = w * anchorFrac
        val cy = h * 0.24f
        scale(scaleX = 1.65f, scaleY = 1.0f, pivot = Offset(cx, cy)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to accent.copy(alpha = peakAlpha),
                        0.42f to accent.copy(alpha = peakAlpha * 0.48f),
                        0.76f to accent.copy(alpha = peakAlpha * 0.12f),
                        1.00f to Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = h * 0.86f,
                ),
                radius = h * 0.86f,
                center = Offset(cx, cy),
            )
        }
    }
}

@Composable
fun HyperOsSlantedTabBar(
    selectedTab: Int,
    isWildBoost: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val edgeAccent by animateColorAsState(
        targetValue = if (isWildBoost) TabMutedRed else TabMutedBlue,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "tab_edge_accent",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val inactiveRecess = Color(0xEB0A0C10)
            val edgeBrush = if (selectedTab == 0) {
                Brush.horizontalGradient(
                    colors = listOf(
                        edgeAccent.copy(alpha = 0.56f),
                        edgeAccent.copy(alpha = 0.26f),
                        Color.White.copy(alpha = 0.05f),
                    ),
                    startX = w * 0.45f,
                    endX = w,
                )
            } else {
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.05f),
                        edgeAccent.copy(alpha = 0.26f),
                        edgeAccent.copy(alpha = 0.56f),
                    ),
                    startX = 0f,
                    endX = w * 0.55f,
                )
            }

            val inactiveCutout = Path()
            val edgePath = Path()
            if (selectedTab == 0) {
                inactiveCutout.apply {
                    moveTo(w * 0.452f, 0f)
                    cubicTo(w * 0.473f, 0f, w * 0.486f, h * 0.09f, w * 0.497f, h * 0.24f)
                    lineTo(w * 0.531f, h * 0.74f)
                    cubicTo(w * 0.541f, h * 0.88f, w * 0.558f, h * 0.94f, w * 0.582f, h * 0.94f)
                    lineTo(w, h * 0.94f)
                    lineTo(w, 0f)
                    close()
                }
                edgePath.apply {
                    moveTo(w * 0.459f, 0.5f)
                    cubicTo(w * 0.476f, 0.5f, w * 0.486f, h * 0.10f, w * 0.497f, h * 0.24f)
                    lineTo(w * 0.531f, h * 0.74f)
                    cubicTo(w * 0.541f, h * 0.88f, w * 0.558f, h * 0.94f, w * 0.582f, h * 0.94f)
                    lineTo(w, h * 0.94f)
                }
            } else {
                inactiveCutout.apply {
                    moveTo(w * 0.548f, 0f)
                    cubicTo(w * 0.527f, 0f, w * 0.514f, h * 0.09f, w * 0.503f, h * 0.24f)
                    lineTo(w * 0.469f, h * 0.74f)
                    cubicTo(w * 0.459f, h * 0.88f, w * 0.442f, h * 0.94f, w * 0.418f, h * 0.94f)
                    lineTo(0f, h * 0.94f)
                    lineTo(0f, 0f)
                    close()
                }
                edgePath.apply {
                    moveTo(w * 0.541f, 0.5f)
                    cubicTo(w * 0.524f, 0.5f, w * 0.514f, h * 0.10f, w * 0.503f, h * 0.24f)
                    lineTo(w * 0.469f, h * 0.74f)
                    cubicTo(w * 0.459f, h * 0.88f, w * 0.442f, h * 0.94f, w * 0.418f, h * 0.94f)
                    lineTo(0f, h * 0.94f)
                }
            }

            drawPath(path = inactiveCutout, color = inactiveRecess)
            drawIntoCanvas { canvas ->
                val nativePath = android.graphics.Path().apply {
                    if (selectedTab == 0) {
                        moveTo(w * 0.459f, 0.5f)
                        cubicTo(w * 0.476f, 0.5f, w * 0.486f, h * 0.10f, w * 0.497f, h * 0.24f)
                        lineTo(w * 0.531f, h * 0.74f)
                        cubicTo(w * 0.541f, h * 0.88f, w * 0.558f, h * 0.94f, w * 0.582f, h * 0.94f)
                        lineTo(w, h * 0.94f)
                    } else {
                        moveTo(w * 0.541f, 0.5f)
                        cubicTo(w * 0.524f, 0.5f, w * 0.514f, h * 0.10f, w * 0.503f, h * 0.24f)
                        lineTo(w * 0.469f, h * 0.74f)
                        cubicTo(w * 0.459f, h * 0.88f, w * 0.442f, h * 0.94f, w * 0.418f, h * 0.94f)
                        lineTo(0f, h * 0.94f)
                    }
                }
                val glowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 2.4.dp.toPx()
                    color = edgeAccent.copy(alpha = 0.22f).toArgb()
                    maskFilter = BlurMaskFilter(2.2.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.nativeCanvas.drawPath(nativePath, glowPaint)
            }
            drawPath(path = edgePath, brush = edgeBrush, style = Stroke(width = 1.0.dp.toPx()))
        }

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (selectedTab != 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(0)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.tab_gaming_tools),
                    color = if (selectedTab == 0) Color.White else Color(0xFF8C93A1),
                    fontSize = 12.sp,
                    fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Medium,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (selectedTab != 1) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(1)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.tab_music),
                    color = if (selectedTab == 1) Color.White else Color(0xFF8C93A1),
                    fontSize = 12.sp,
                    fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun MusicStudioTabContent(
    musicController: MusicController,
    isWildBoost: Boolean,
    onDismissPanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    val trackTitle by remember { musicController.trackTitle }
    val artistName by remember { musicController.artistName }
    val isPlaying by remember { musicController.isPlaying }
    val hasActiveMedia by remember { musicController.hasActiveMedia }
    val albumArt by remember { musicController.albumArt }
    val activeApp by remember { musicController.activeApp }
    val activePackage by remember { musicController.activePackage }
    val activeAppIcon by remember { musicController.activeAppIcon }
    val durationMs by remember { musicController.durationMs }
    val basePositionMs by remember { musicController.positionMs }
    val canSeek by remember { musicController.canSeek }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var livePositionMs by remember { mutableLongStateOf(0L) }

    val maxVol = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var currentVol by remember {
        mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }
    var prevNonZeroVol by remember {
        mutableIntStateOf(currentVol.coerceAtLeast((maxVol * 0.6f).toInt().coerceAtLeast(1)))
    }

    LaunchedEffect(hasActiveMedia, isPlaying, durationMs, basePositionMs) {
        livePositionMs = musicController.currentPositionMs()
        if (hasActiveMedia && isPlaying && durationMs > 0L) {
            while (isActive) {
                delay(500L)
                if (!isScrubbing) {
                    livePositionMs = musicController.currentPositionMs()
                }
            }
        }
    }

    val accentColor by animateColorAsState(
        targetValue = if (isWildBoost) WildPill else BalancedPill,
        animationSpec = tween(durationMillis = 320),
        label = "music_accent",
    )
    val playCorner by animateDpAsState(
        targetValue = if (isPlaying) 15.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "music_play_corner",
    )

    val progressFraction = if (durationMs <= 0L) 0f
    else if (isScrubbing) scrubFraction.coerceIn(0f, 1f)
    else (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val displayedPosMs = if (isScrubbing && durationMs > 0L) {
        (scrubFraction * durationMs).toLong().coerceIn(0L, durationMs)
    } else {
        livePositionMs
    }

    val volPercent = ((currentVol.toFloat() / maxVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val isMuted = currentVol == 0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF22252B), Color(0xFF191B20))
                    )
                )
                .padding(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                val pkg = activePackage
                                if (!pkg.isNullOrBlank()) {
                                    launchAppInFreeformMode(pkg)
                                    onDismissPanel()
                                } else {
                                    musicController.togglePlayPause()
                                }
                            },
                    ) {
                        if (albumArt != null) {
                            val bmp = remember(albumArt) { albumArt!!.asImageBitmap() }
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accentColor.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_music_note),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        if (activeAppIcon != null) {
                            val appBmp = remember(activeAppIcon) {
                                activeAppIcon!!.toBitmap(28, 28).asImageBitmap()
                            }
                            Box(
                                modifier = Modifier
                                    .size(19.dp)
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 3.dp, y = 3.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1D1F24))
                                    .padding(2.dp),
                            ) {
                                Image(
                                    bitmap = appBmp,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = if (hasActiveMedia) trackTitle else stringResource(R.string.no_music_playing),
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                        )
                        Text(
                            text = if (hasActiveMedia) artistName else stringResource(R.string.tap_to_play),
                            color = Color(0xFFA4ABB8),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!activeApp.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = activeApp!!,
                                    color = Color(0xFFD5D9E2),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Slider(
                        value = progressFraction,
                        onValueChange = { frac ->
                            if (canSeek && durationMs > 0L) {
                                isScrubbing = true
                                scrubFraction = frac
                            }
                        },
                        onValueChangeFinished = {
                            if (canSeek && durationMs > 0L) {
                                musicController.seekTo((scrubFraction * durationMs).toLong())
                            }
                            isScrubbing = false
                        },
                        enabled = hasActiveMedia && canSeek && durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                            disabledThumbColor = Color.White.copy(alpha = 0.35f),
                            disabledActiveTrackColor = Color.White.copy(alpha = 0.25f),
                            disabledInactiveTrackColor = Color.White.copy(alpha = 0.10f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatMusicTime(displayedPosMs),
                            color = Color(0xFF8F96A4),
                            fontSize = 10.sp,
                        )
                        Text(
                            text = formatMusicTime(durationMs),
                            color = Color(0xFF8F96A4),
                            fontSize = 10.sp,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.07f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                musicController.skipToPrevious()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = null,
                            tint = Color(0xFFE2E6EF),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(playCorner))
                            .background(accentColor)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                musicController.togglePlayPause()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.07f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                musicController.skipToNext()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = Color(0xFFE2E6EF),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(Color(0xFF24272D))
                .padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = Color(0xFFB4B9C4),
                modifier = Modifier.size(18.dp),
            )
            Slider(
                value = currentVol.toFloat(),
                onValueChange = { v ->
                    val target = v.toInt().coerceIn(0, maxVol)
                    currentVol = target
                    if (target > 0) prevNonZeroVol = target
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                },
                valueRange = 0f..maxVol.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp),
            )
            Text(
                text = "$volPercent%",
                color = Color(0xFFD5D9E2),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(32.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color(0xFF24272D))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val pkg = activePackage
                        if (!pkg.isNullOrBlank()) {
                            launchAppInFreeformMode(pkg)
                            onDismissPanel()
                        } else {
                            musicController.togglePlayPause()
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = Color(0xFFE2E6EF),
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.music_open_app),
                    color = Color(0xFFE2E6EF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (isMuted) accentColor else Color(0xFF24272D))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val target = if (currentVol > 0) {
                            prevNonZeroVol = currentVol
                            0
                        } else {
                            prevNonZeroVol.coerceAtLeast(1)
                        }
                        currentVol = target
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(if (isMuted) R.string.music_unmute else R.string.music_mute),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

private fun formatMusicTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}

@Composable
fun NetworkBoostSubPage(
    isWildBoost: Boolean,
    tileRepository: TileRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val wifiActive = tileRepository.isWifiBoostEnabled.value
    val syncActive = tileRepository.isSyncBoostEnabled.value
    val accent by animateColorAsState(
        targetValue = if (isWildBoost) WildPill else BalancedPill,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "net_sub_accent",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = stringResource(R.string.tile_network_boost),
                color = Color(0xFFF8FAFC),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        NetworkBoostToggleRow(
            title = stringResource(R.string.wifi_boost_title),
            subtitle = stringResource(R.string.wifi_boost_summary),
            checked = wifiActive,
            accent = accent,
            icon = { tint ->
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            },
            onToggle = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                tileRepository.toggleWifiBoost()
            },
        )

        NetworkBoostToggleRow(
            title = stringResource(R.string.tile_network_boost),
            subtitle = stringResource(R.string.network_boost_opt_summary),
            checked = syncActive,
            accent = accent,
            icon = { tint ->
                Icon(
                    painter = painterResource(R.drawable.ic_network_boost),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            },
            onToggle = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                tileRepository.toggleSyncBoost()
            },
        )
    }
}

@Composable
private fun NetworkBoostToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    icon: @Composable (Color) -> Unit,
    onToggle: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (checked) accent.copy(alpha = 0.17f) else Color.White.copy(alpha = 0.06f),
        animationSpec = tween(durationMillis = 220),
        label = "net_row_bg",
    )
    val iconBg by animateColorAsState(
        targetValue = if (checked) accent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f),
        animationSpec = tween(durationMillis = 220),
        label = "net_icon_bg",
    )
    val iconTint = if (checked) Color.White else Color(0xFFCBD5E1)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .clickable(onClick = onToggle)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            icon(iconTint)
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                color = Color(0xFFF8FAFC),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = if (checked) Color.White.copy(alpha = 0.80f) else Color(0xFF9AA3B2),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            thumbContent = {
                Icon(
                    imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                checkedIconColor = accent,
                uncheckedThumbColor = Color(0xFF9AA2B1),
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                uncheckedBorderColor = Color(0xFF8A92A2),
                uncheckedIconColor = Color(0xFF1C1F25),
            ),
        )
    }
}
