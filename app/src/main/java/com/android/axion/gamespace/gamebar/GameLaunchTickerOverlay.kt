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
package com.android.axion.gamespace.gamebar

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import com.android.axion.gamespace.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class GameLaunchTickerOverlay(
    private val context: Context,
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var overlayView: AxionEngineOverlayView? = null
    private var animator: ValueAnimator? = null
    private var sessionToken = 0

    fun show(activeLines: List<String>, activeGamePackage: String? = null) {
        mainHandler.post {
            dismissInternal()
            val token = ++sessionToken
            val title = context.getString(R.string.axion_engine_title)
            val lines = if (activeLines.isNotEmpty()) {
                activeLines
            } else {
                listOf(
                    context.getString(R.string.launch_status_balanced),
                    context.getString(R.string.launch_status_cleaning_apps),
                )
            }

            val view = AxionEngineOverlayView(context, title, lines)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.CENTER
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }

            runCatching {
                wm.addView(view, params)
                overlayView = view
            }.onFailure {
                return@post
            }


            animator = ValueAnimator.ofFloat(0f, TOTAL_DURATION_MS.toFloat()).apply {
                duration = TOTAL_DURATION_MS
                interpolator = LinearInterpolator()
                addUpdateListener { anim ->
                    if (token != sessionToken) return@addUpdateListener
                    view.updateElapsed(anim.animatedValue as Float)
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        if (token == sessionToken) {
                            dismissInternal()
                        }
                    }
                })
                start()
            }
        }
    }

    fun dismiss() {
        mainHandler.post {
            sessionToken++
            dismissInternal()
        }
    }

    private fun dismissInternal() {
        mainHandler.removeCallbacksAndMessages(null)
        animator?.cancel()
        animator = null
        overlayView?.let { view ->
            runCatching { wm.removeViewImmediate(view) }
        }
        overlayView = null
    }

    private class AxionEngineOverlayView(
        context: Context,
        private val titleText: String,
        private val feedLines: List<String>,
    ) : View(context) {

        private val dp = context.resources.displayMetrics.density
        private val sp = context.resources.displayMetrics.scaledDensity

        private var elapsedMs = 0f

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * dp
            pathEffect = DashPathEffect(floatArrayOf(14f * dp, 9f * dp), 0f)
        }
        private val degreePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(118, 190, 204, 228)
            textSize = 7.5f * dp
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        private val glowRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            maskFilter = BlurMaskFilter(12f * dp, BlurMaskFilter.Blur.NORMAL)
        }
        private val coreRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f * dp
        }
        private val titleTypeface: Typeface = runCatching {
            context.resources.getFont(R.font.orbitron_black)
        }.getOrElse {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
        }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = titleTypeface
            textSize = 23f * sp
            textSkewX = -0.22f
            textScaleX = 1.06f
            letterSpacing = 0.08f
        }
        private val feedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = 13.5f * sp
            color = Color.argb(236, 238, 242, 248)
        }
        private val loaderPctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            textSize = 11f * sp
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        private val loaderArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.2f * dp
            strokeCap = Paint.Cap.ROUND
        }
        private val loaderGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.5f * dp
            strokeCap = Paint.Cap.ROUND
            maskFilter = BlurMaskFilter(6f * dp, BlurMaskFilter.Blur.NORMAL)
        }

        private val reusablePath = Path()
        private val loaderRect = RectF()
        private val hexX = FloatArray(6)
        private val hexY = FloatArray(6)

        fun updateElapsed(ms: Float) {
            elapsedMs = ms
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            val masterAlpha = computeMasterAlpha(elapsedMs)
            if (masterAlpha <= 0.004f) return

            val isLandscape = w >= h
            val splitProgress = easeOutCubic(norm(elapsedMs, 1850f, 2500f))
            val plasmaIgnite = easeOutCubic(norm(elapsedMs, 950f, 1650f))
            val shockwave = norm(elapsedMs, 280f, 1050f)
            val loaderAlpha = easeOutCubic(norm(elapsedMs, 950f, 1300f))
            val rightAlpha = easeOutCubic(norm(elapsedMs, 1950f, 2450f))
            val enterScale = 0.86f + 0.14f * easeOutCubic(norm(elapsedMs, 0f, 450f))

            drawBackdrop(canvas, w, h, masterAlpha)

            val centerCubeX = w * 0.5f
            val targetCubeX = if (isLandscape) w * 0.27f else w * 0.5f
            val cubeStageX = lerp(centerCubeX, targetCubeX, splitProgress)

            val centerCubeY = h * 0.5f
            val targetCubeY = if (isLandscape) h * 0.5f else h * 0.36f
            val cubeStageY = lerp(centerCubeY, targetCubeY, splitProgress)

            val baseY = cubeStageY + 26f * dp
            val bob = sin(elapsedMs * 0.0045f) * 2.8f * dp
            val cubeY = cubeStageY - 12f * dp + bob

            canvas.save()
            canvas.scale(enterScale, enterScale, cubeStageX, cubeStageY)
            drawDialBase(canvas, cubeStageX, baseY, shockwave, masterAlpha)
            if (plasmaIgnite > 0.01f) {
                val haloLift = splitProgress * 13f * dp
                drawPlasmaHalo(canvas, cubeStageX, baseY - haloLift, plasmaIgnite * masterAlpha)
            }
            drawEnergyCubeEmblem(canvas, cubeStageX, cubeY, 24f * dp, plasmaIgnite, masterAlpha)
            canvas.restore()

            if (rightAlpha > 0.01f) {
                val panelAlpha = rightAlpha * masterAlpha
                val slideX = (1f - rightAlpha) * 22f * dp
                val textX = if (isLandscape) w * 0.43f + slideX else w * 0.14f + slideX
                val textY = if (isLandscape) h * 0.5f - 28f * dp else h * 0.57f
                drawRightPanel(canvas, textX, textY, panelAlpha)
            }

            if (loaderAlpha > 0.01f) {
                val pct = (norm(elapsedMs, 650f, 4250f) * 100f).toInt().coerceIn(0, 100)
                val cx = w - 42f * dp
                val cy = h - 38f * dp
                drawCornerLoader(canvas, cx, cy, pct, loaderAlpha * masterAlpha)
            }
        }

        private fun drawBackdrop(canvas: Canvas, w: Float, h: Float, alpha: Float) {
            fillPaint.shader = RadialGradient(
                w * 0.5f,
                h * 0.5f,
                max(w, h) * 0.65f,
                Color.argb((230 * alpha).toInt(), 5, 6, 10),
                Color.argb((246 * alpha).toInt(), 2, 2, 5),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = null
        }

        private fun drawDialBase(
            canvas: Canvas,
            cx: Float,
            baseY: Float,
            shockwave: Float,
            alpha: Float,
        ) {
            canvas.save()
            canvas.translate(cx, baseY)
            canvas.scale(1f, 0.44f)

            val rotDeg = -(elapsedMs * 0.012f)
            canvas.save()
            canvas.rotate(rotDeg)
            dashedPaint.color = Color.argb((72 * alpha).toInt(), 185, 198, 224)
            canvas.drawCircle(0f, 0f, 82f * dp, dashedPaint)

            degreePaint.alpha = (115 * alpha).toInt()
            for (i in 0 until 8) {
                val a = (i / 8.0) * PI * 2.0
                val deg = ((i * 15) % 90).toString().padStart(2, '0')
                canvas.drawText(
                    deg,
                    (cos(a) * 92f * dp).toFloat(),
                    (sin(a) * 92f * dp).toFloat() + 2.5f * dp,
                    degreePaint,
                )
            }
            canvas.restore()

            strokePaint.shader = null
            strokePaint.color = Color.argb((88 * alpha).toInt(), 130, 140, 168)
            strokePaint.strokeWidth = 4.5f * dp
            canvas.drawCircle(0f, 0f, 72f * dp, strokePaint)

            fillPaint.shader = RadialGradient(
                0f,
                0f,
                44f * dp,
                intArrayOf(
                    Color.argb((165 * alpha).toInt(), 72, 62, 98),
                    Color.argb((218 * alpha).toInt(), 28, 26, 40),
                    Color.argb((242 * alpha).toInt(), 14, 14, 22),
                ),
                floatArrayOf(0f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(0f, 0f, 44f * dp, fillPaint)
            fillPaint.shader = null

            if (shockwave in 0.01f..0.99f) {
                val sr = (20f + shockwave * 66f) * dp
                val sa = (1f - shockwave) * 0.65f * alpha
                fillPaint.color = Color.argb((sa * 108f).toInt(), 186, 152, 245)
                canvas.drawCircle(0f, 0f, sr, fillPaint)
                strokePaint.color = Color.argb((sa * 255f).toInt(), 226, 208, 255)
                strokePaint.strokeWidth = 2.6f * dp
                canvas.drawCircle(0f, 0f, sr, strokePaint)
            }

            canvas.restore()
        }

        private fun drawPlasmaHalo(canvas: Canvas, cx: Float, haloY: Float, alpha: Float) {
            canvas.save()
            canvas.translate(cx, haloY)
            canvas.scale(1f, 0.44f)

            val rHalo = 62f * dp

            fillPaint.shader = RadialGradient(
                -rHalo * 0.55f,
                0f,
                54f * dp,
                Color.argb((140 * alpha).toInt(), 255, 28, 72),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(-rHalo * 0.55f, 0f, 54f * dp, fillPaint)

            fillPaint.shader = RadialGradient(
                rHalo * 0.55f,
                0f,
                54f * dp,
                Color.argb((140 * alpha).toInt(), 34, 108, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(rHalo * 0.55f, 0f, 54f * dp, fillPaint)
            fillPaint.shader = null

            val ringGradient = LinearGradient(
                -rHalo,
                0f,
                rHalo,
                0f,
                intArrayOf(
                    Color.argb((255 * alpha).toInt(), 255, 26, 70),
                    Color.argb((255 * alpha).toInt(), 255, 56, 128),
                    Color.argb((215 * alpha).toInt(), 176, 92, 255),
                    Color.argb((255 * alpha).toInt(), 48, 122, 255),
                    Color.argb((255 * alpha).toInt(), 28, 92, 255),
                ),
                floatArrayOf(0f, 0.32f, 0.5f, 0.68f, 1f),
                Shader.TileMode.CLAMP,
            )

            glowRingPaint.shader = ringGradient
            glowRingPaint.strokeWidth = 10f * dp
            canvas.drawCircle(0f, 0f, rHalo, glowRingPaint)

            coreRingPaint.shader = LinearGradient(
                -rHalo,
                0f,
                rHalo,
                0f,
                intArrayOf(
                    Color.argb((242 * alpha).toInt(), 255, 196, 210),
                    Color.argb((168 * alpha).toInt(), 235, 210, 255),
                    Color.argb((242 * alpha).toInt(), 180, 220, 255),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(0f, 0f, rHalo, coreRingPaint)

            strokePaint.shader = ringGradient
            strokePaint.strokeWidth = 1.8f * dp
            strokePaint.alpha = (90 * alpha).toInt()
            canvas.drawCircle(0f, 7f * dp, rHalo * 0.92f, strokePaint)
            strokePaint.shader = null
            strokePaint.alpha = 255

            canvas.restore()
        }

        private fun drawEnergyCubeEmblem(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            ignite: Float,
            alpha: Float,
        ) {
            fillPaint.shader = RadialGradient(
                cx,
                cy,
                radius * 1.45f,
                intArrayOf(
                    Color.argb(((56 + 64 * ignite) * alpha).toInt(), 216, 180, 254),
                    Color.argb(((22 + 34 * ignite) * alpha).toInt(), 168, 85, 247),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, radius * 1.45f, fillPaint)
            fillPaint.shader = null

            computeHex(cx, cy, radius * 0.96f)
            reusablePath.reset()
            reusablePath.fillType = Path.FillType.WINDING
            reusablePath.moveTo(hexX[0], hexY[0])
            for (i in 1 until 6) reusablePath.lineTo(hexX[i], hexY[i])
            reusablePath.close()
            fillPaint.color = Color.argb((255 * alpha).toInt(), 22, 18, 36)
            canvas.drawPath(reusablePath, fillPaint)

            val rOut = radius
            val rIn = radius * 0.72f
            reusablePath.reset()
            reusablePath.fillType = Path.FillType.EVEN_ODD
            computeHex(cx, cy, rOut)
            reusablePath.moveTo(hexX[0], hexY[0])
            for (i in 1 until 6) reusablePath.lineTo(hexX[i], hexY[i])
            reusablePath.close()
            computeHex(cx, cy, rIn)
            reusablePath.moveTo(hexX[5], hexY[5])
            for (i in 4 downTo 0) reusablePath.lineTo(hexX[i], hexY[i])
            reusablePath.close()

            fillPaint.shader = LinearGradient(
                cx,
                cy - rOut,
                cx,
                cy + rOut,
                intArrayOf(
                    Color.argb((255 * alpha).toInt(), 255, 255, 255),
                    Color.argb((255 * alpha).toInt(), 223, 209, 247),
                    Color.argb((255 * alpha).toInt(), 167, 143, 216),
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(reusablePath, fillPaint)
            fillPaint.shader = null

            strokePaint.color = Color.argb((255 * alpha).toInt(), 14, 11, 24)
            strokePaint.strokeWidth = radius * 0.14f
            for (vi in intArrayOf(1, 3, 5)) {
                val a = -PI / 2.0 + (vi * PI) / 3.0
                val ox = cx + (cos(a) * rOut * 1.04f).toFloat()
                val oy = cy + (sin(a) * rOut * 1.04f).toFloat()
                val ix = cx + (cos(a) * rIn * 0.88f).toFloat()
                val iy = cy + (sin(a) * rIn * 0.88f).toFloat()
                canvas.drawLine(ox, oy, ix, iy, strokePaint)
            }

            val rc = radius * 0.50f
            computeHex(cx, cy, rc)

            reusablePath.reset()
            reusablePath.fillType = Path.FillType.WINDING
            reusablePath.moveTo(hexX[0], hexY[0])
            reusablePath.lineTo(hexX[1], hexY[1])
            reusablePath.lineTo(cx, cy)
            reusablePath.lineTo(hexX[5], hexY[5])
            reusablePath.close()
            fillPaint.shader = LinearGradient(
                cx,
                cy - rc,
                cx,
                cy,
                Color.argb((255 * alpha).toInt(), 255, 255, 255),
                Color.argb((255 * alpha).toInt(), 229, 215, 250),
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(reusablePath, fillPaint)

            reusablePath.reset()
            reusablePath.moveTo(hexX[5], hexY[5])
            reusablePath.lineTo(cx, cy)
            reusablePath.lineTo(hexX[3], hexY[3])
            reusablePath.lineTo(hexX[4], hexY[4])
            reusablePath.close()
            fillPaint.shader = LinearGradient(
                hexX[4],
                hexY[4],
                cx,
                cy,
                Color.argb((255 * alpha).toInt(), 185, 157, 232),
                Color.argb((255 * alpha).toInt(), 222, 208, 248),
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(reusablePath, fillPaint)

            reusablePath.reset()
            reusablePath.moveTo(hexX[1], hexY[1])
            reusablePath.lineTo(hexX[2], hexY[2])
            reusablePath.lineTo(hexX[3], hexY[3])
            reusablePath.lineTo(cx, cy)
            reusablePath.close()
            val rightTop = if (ignite > 0.3f) {
                Color.argb((255 * alpha).toInt(), 244, 114, 182)
            } else {
                Color.argb((255 * alpha).toInt(), 167, 139, 250)
            }
            val rightBot = if (ignite > 0.3f) {
                Color.argb((255 * alpha).toInt(), 192, 38, 211)
            } else {
                Color.argb((255 * alpha).toInt(), 124, 92, 191)
            }
            fillPaint.shader = LinearGradient(
                cx,
                cy,
                hexX[2],
                hexY[2],
                rightTop,
                rightBot,
                Shader.TileMode.CLAMP,
            )
            canvas.drawPath(reusablePath, fillPaint)
            fillPaint.shader = null

            strokePaint.color = Color.argb((140 * alpha).toInt(), 22, 16, 36)
            strokePaint.strokeWidth = 1.1f * dp
            for (vi in intArrayOf(1, 3, 5)) {
                canvas.drawLine(cx, cy, hexX[vi], hexY[vi], strokePaint)
            }
        }

        private fun drawRightPanel(canvas: Canvas, x: Float, titleBaselineY: Float, alpha: Float) {
            val titleWidth = titlePaint.measureText(titleText).coerceAtLeast(180f * dp)
            titlePaint.shader = LinearGradient(
                x,
                titleBaselineY,
                x + titleWidth,
                titleBaselineY,
                intArrayOf(
                    Color.argb((255 * alpha).toInt(), 255, 51, 51),
                    Color.argb((255 * alpha).toInt(), 255, 94, 120),
                    Color.argb((255 * alpha).toInt(), 244, 246, 255),
                    Color.argb((255 * alpha).toInt(), 126, 166, 255),
                    Color.argb((255 * alpha).toInt(), 37, 99, 255),
                ),
                floatArrayOf(0f, 0.24f, 0.52f, 0.76f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawText(titleText, x, titleBaselineY, titlePaint)
            titlePaint.shader = null

            val rowHeight = 27f * dp
            val feedTop = titleBaselineY + 14f * dp
            val viewportHeight = rowHeight * 3f
            val maxScrollRows = max(0, feedLines.size - 3)

            var scrollRows = 0f
            if (maxScrollRows > 0) {
                val scrollStart = 2600f
                val stepMs = 760f
                for (step in 0 until maxScrollRows) {
                    val t = norm(elapsedMs, scrollStart + step * stepMs, scrollStart + step * stepMs + 480f)
                    scrollRows += easeOutCubic(t)
                }
            }

            canvas.save()
            canvas.clipRect(x - 4f * dp, feedTop, width.toFloat(), feedTop + viewportHeight)
            val scrollOffset = scrollRows * rowHeight
            feedLines.forEachIndexed { idx, line ->
                val itemTop = feedTop + idx * rowHeight - scrollOffset
                val itemCenterY = itemTop + rowHeight * 0.5f
                if (itemTop + rowHeight < feedTop || itemTop > feedTop + viewportHeight) return@forEachIndexed

                val rel = (itemCenterY - feedTop) / viewportHeight
                val edgeFade = when {
                    rel < 0.24f -> (rel / 0.24f).coerceIn(0.22f, 1f)
                    rel > 0.80f -> ((1f - rel) / 0.20f).coerceIn(0f, 1f)
                    else -> 1f
                }
                feedPaint.alpha = (238f * alpha * edgeFade).toInt().coerceIn(0, 255)
                canvas.drawText(line, x, itemTop + rowHeight * 0.72f, feedPaint)
            }
            canvas.restore()
        }

        private fun drawCornerLoader(canvas: Canvas, cx: Float, cy: Float, pct: Int, alpha: Float) {
            val r = 19f * dp

            fillPaint.shader = null
            fillPaint.color = Color.argb((255 * alpha).toInt(), 255, 46, 76)
            canvas.drawRect(
                cx - r - 8.5f * dp,
                cy - 4.5f * dp,
                cx - r - 6f * dp,
                cy + 4.5f * dp,
                fillPaint,
            )

            fillPaint.color = Color.argb((220 * alpha).toInt(), 6, 8, 14)
            canvas.drawCircle(cx, cy, r, fillPaint)

            strokePaint.shader = null
            strokePaint.color = Color.argb((38 * alpha).toInt(), 255, 255, 255)
            strokePaint.strokeWidth = 3f * dp
            canvas.drawCircle(cx, cy, r, strokePaint)

            val sweep = 360f * (pct / 100f)
            if (sweep > 0.5f) {
                val grad = LinearGradient(
                    cx - r,
                    cy,
                    cx + r,
                    cy,
                    intArrayOf(
                        Color.argb((255 * alpha).toInt(), 255, 42, 85),
                        Color.argb((255 * alpha).toInt(), 217, 70, 239),
                        Color.argb((255 * alpha).toInt(), 37, 99, 255),
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
                loaderRect.set(cx - r, cy - r, cx + r, cy + r)
                loaderGlowPaint.shader = grad
                canvas.drawArc(loaderRect, -90f, sweep, false, loaderGlowPaint)
                loaderArcPaint.shader = grad
                canvas.drawArc(loaderRect, -90f, sweep, false, loaderArcPaint)
            }

            loaderPctPaint.alpha = (255 * alpha).toInt()
            val textY = cy - (loaderPctPaint.descent() + loaderPctPaint.ascent()) * 0.5f
            canvas.drawText("$pct%", cx, textY, loaderPctPaint)
        }

        private fun computeHex(cx: Float, cy: Float, r: Float) {
            for (i in 0 until 6) {
                val a = -PI / 2.0 + (i * PI) / 3.0
                hexX[i] = cx + (cos(a) * r).toFloat()
                hexY[i] = cy + (sin(a) * r).toFloat()
            }
        }

        private fun computeMasterAlpha(ms: Float): Float {
            return when {
                ms < 360f -> easeOutCubic(ms / 360f)
                ms > TOTAL_DURATION_MS - 450f -> {
                    1f - easeOutCubic((ms - (TOTAL_DURATION_MS - 450f)) / 450f)
                }
                else -> 1f
            }.coerceIn(0f, 1f)
        }

        private fun norm(v: Float, start: Float, end: Float): Float {
            return ((v - start) / (end - start)).coerceIn(0f, 1f)
        }

        private fun easeOutCubic(t: Float): Float {
            val inv = 1f - t.coerceIn(0f, 1f)
            return 1f - inv * inv * inv
        }

        private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    }

    companion object {
        private const val TOTAL_DURATION_MS = 4700L
    }
}
