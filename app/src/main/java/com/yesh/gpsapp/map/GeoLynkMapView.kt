package com.yesh.gpsapp.map

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom dark-themed map surface with pulsing GPS marker and optional geofence circle.
 * Supports tap-to-relocate for geofence center selection.
 */
class GeoLynkMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    interface OnMapTapListener {
        fun onMapTapped(latitude: Double, longitude: Double)
    }

    var onMapTapListener: OnMapTapListener? = null

    private var centerLat = 12.9716
    private var centerLng = 77.5946
    private var showGeofence = false
    private var geofenceRadiusMeters = 200f
    private var pulseProgress = 0f

    // ~ meters per screen-pixel at default zoom (tuned for visual radius scaling)
    private var metersPerPixel = 2.2f

    private val landPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#12151F") }
    private val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E2438")
        strokeWidth = 6f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val majorRoadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A3148")
        strokeWidth = 10f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val parkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14201A") }
    private val waterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1A1F2E")
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    private val pulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val markerOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7C3AED")
        style = Paint.Style.FILL
    }
    private val markerInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val geofenceFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#337C3AED")
        style = Paint.Style.FILL
    }
    private val geofenceStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7C3AED")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val radiusLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f
        pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        alpha = 180
    }
    private val radiusLabelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CC0B0E17")
        style = Paint.Style.FILL
    }
    private val radiusLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 28f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val handleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7C3AED")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    private val pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1800L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            pulseProgress = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        setWillNotDraw(false)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!pulseAnimator.isStarted) pulseAnimator.start()
    }

    override fun onDetachedFromWindow() {
        pulseAnimator.cancel()
        super.onDetachedFromWindow()
    }

    fun setLocation(latitude: Double, longitude: Double, animate: Boolean = true) {
        centerLat = latitude
        centerLng = longitude
        invalidate()
    }

    fun setGeofenceVisible(visible: Boolean) {
        showGeofence = visible
        invalidate()
    }

    fun setGeofenceRadiusMeters(radiusMeters: Float) {
        geofenceRadiusMeters = radiusMeters.coerceIn(50f, 1000f)
        invalidate()
    }

    fun getCenterLatitude(): Double = centerLat
    fun getCenterLongitude(): Double = centerLng

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            // Convert tap offset into small lat/lng shift for visual relocate
            val dx = (event.x - width / 2f) * metersPerPixel
            val dy = (height / 2f - event.y) * metersPerPixel
            val dLat = dy / 111_320.0
            val dLng = dx / (111_320.0 * cos(Math.toRadians(centerLat)).coerceAtLeast(0.2))
            centerLat += dLat
            centerLng += dLng
            onMapTapListener?.onMapTapped(centerLat, centerLng)
            invalidate()
            performClick()
            return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        canvas.drawRect(0f, 0f, w, h, landPaint)
        drawCityGrid(canvas, w, h)
        drawParksAndWater(canvas, w, h)
        drawRoads(canvas, w, h)

        val cx = w / 2f
        val cy = h / 2f

        if (showGeofence) {
            val radiusPx = geofenceRadiusMeters / metersPerPixel
            canvas.drawCircle(cx, cy, radiusPx, geofenceFillPaint)
            canvas.drawCircle(cx, cy, radiusPx, geofenceStrokePaint)

            val angle = Math.toRadians(35.0)
            val hx = cx + radiusPx * cos(angle).toFloat()
            val hy = cy - radiusPx * sin(angle).toFloat()
            canvas.drawLine(cx, cy, hx, hy, radiusLinePaint)
            canvas.drawCircle(hx, hy, 12f, handlePaint)
            canvas.drawCircle(hx, hy, 12f, handleStrokePaint)

            val label = "${geofenceRadiusMeters.toInt()} m"
            val midX = (cx + hx) / 2f
            val midY = (cy + hy) / 2f - 18f
            val tw = radiusLabelPaint.measureText(label)
            canvas.drawRoundRect(
                midX - tw / 2f - 16f,
                midY - 28f,
                midX + tw / 2f + 16f,
                midY + 12f,
                20f,
                20f,
                radiusLabelBgPaint
            )
            canvas.drawText(label, midX, midY, radiusLabelPaint)
        }

        drawPulsingMarker(canvas, cx, cy)
    }

    private fun drawCityGrid(canvas: Canvas, w: Float, h: Float) {
        var x = 0f
        while (x < w) {
            canvas.drawLine(x, 0f, x, h, gridPaint)
            x += 48f
        }
        var y = 0f
        while (y < h) {
            canvas.drawLine(0f, y, w, y, gridPaint)
            y += 48f
        }
    }

    private fun drawParksAndWater(canvas: Canvas, w: Float, h: Float) {
        canvas.drawRoundRect(w * 0.08f, h * 0.12f, w * 0.28f, h * 0.32f, 18f, 18f, parkPaint)
        canvas.drawRoundRect(w * 0.62f, h * 0.55f, w * 0.92f, h * 0.78f, 22f, 22f, parkPaint)
        canvas.drawRoundRect(w * 0.72f, h * 0.08f, w * 0.95f, h * 0.22f, 16f, 16f, waterPaint)
    }

    private fun drawRoads(canvas: Canvas, w: Float, h: Float) {
        canvas.drawLine(0f, h * 0.35f, w, h * 0.42f, majorRoadPaint)
        canvas.drawLine(0f, h * 0.68f, w, h * 0.62f, majorRoadPaint)
        canvas.drawLine(w * 0.32f, 0f, w * 0.38f, h, majorRoadPaint)
        canvas.drawLine(w * 0.7f, 0f, w * 0.62f, h, roadPaint)

        val path = Path()
        path.moveTo(w * 0.1f, h * 0.2f)
        path.quadTo(w * 0.45f, h * 0.5f, w * 0.9f, h * 0.25f)
        canvas.drawPath(path, roadPaint)

        canvas.drawLine(w * 0.15f, h * 0.8f, w * 0.55f, h * 0.85f, roadPaint)
        canvas.drawLine(w * 0.5f, h * 0.15f, w * 0.85f, h * 0.5f, roadPaint)
    }

    private fun drawPulsingMarker(canvas: Canvas, cx: Float, cy: Float) {
        val maxRadius = min(width, height) * 0.18f
        val radius = 24f + maxRadius * pulseProgress
        val alpha = ((1f - pulseProgress) * 160).toInt().coerceIn(0, 160)
        pulsePaint.shader = RadialGradient(
            cx, cy, radius.coerceAtLeast(1f),
            Color.argb(alpha, 124, 58, 237),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, pulsePaint)

        canvas.drawCircle(cx, cy, 22f, markerOuterPaint)
        canvas.drawCircle(cx, cy, 10f, markerInnerPaint)
    }
}
