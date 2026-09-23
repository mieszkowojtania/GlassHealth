package com.glasshealth.app.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class EcgWaveformView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // CRT Color Palette
    private val colorBg = Color.parseColor("#050B07")
    private val colorGridMajor = Color.parseColor("#1B4A28")
    private val colorGridMinor = Color.parseColor("#0F2D17")
    private val colorScanline = Color.parseColor("#08140B")
    private val colorSweepHead = Color.parseColor("#C2FFDA")
    private val colorBeam = Color.parseColor("#00FF66")

    // Base Wave and Glow Colors
    private val baseWaveColor = Color.parseColor("#45E685")
    private val baseGlowColor = Color.parseColor("#3000FF66")

    private val baseWaveAlpha = Color.alpha(baseWaveColor) // 255
    private val baseGlowAlpha = Color.alpha(baseGlowColor) // 48 (0x30)

    private val baseWaveRed = Color.red(baseWaveColor)
    private val baseWaveGreen = Color.green(baseWaveColor)
    private val baseWaveBlue = Color.blue(baseWaveColor)

    private val baseGlowRed = Color.red(baseGlowColor)
    private val baseGlowGreen = Color.green(baseGlowColor)
    private val baseGlowBlue = Color.blue(baseGlowColor)

    // Preallocated Paints
    private val bgPaint = Paint().apply {
        color = colorBg
        style = Paint.Style.FILL
    }

    private val gridPaintMajor = Paint().apply {
        color = colorGridMajor
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        isAntiAlias = false
    }

    private val gridPaintMinor = Paint().apply {
        color = colorGridMinor
        style = Paint.Style.STROKE
        strokeWidth = 1f
        isAntiAlias = false
    }

    private val scanlinePaint = Paint().apply {
        color = colorScanline
        style = Paint.Style.STROKE
        strokeWidth = 1f
        isAntiAlias = false
    }

    // Main skinny crisp CRT waveform line paint
    private val wavePaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = baseWaveColor
        isAntiAlias = true
    }

    // CRT Phosphor Glow paint behind waveform line
    private val glowPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 5.0f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = baseGlowColor
        isAntiAlias = true
    }

    private val sweepHeadPaint = Paint().apply {
        color = colorSweepHead
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val beamPaint = Paint().apply {
        color = colorBeam
        alpha = 80
        strokeWidth = 1.5f
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        color = Color.parseColor("#00FF66")
        textSize = 22f
        isAntiAlias = false
        typeface = Typeface.MONOSPACE
    }

    // Path buffer for continuous line rendering
    private val wavePath = Path()

    // Waveform State & Sampling
    private var stepX = 2.0f // Continuous 2px horizontal sampling resolution
    private var numPoints = 0
    private var ecgBuffer = FloatArray(0)
    private var sweepIndex = 0
    private var cardiacPhase = 0.0f
    private var heartRateBpm = 70

    // Animation Ticker
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isAnimating = false

    private val animationRunnable = object : Runnable {
        override fun run() {
            if (!isAnimating) return
            advanceWaveform()
            invalidate()
            mainHandler.postDelayed(this, 16) // ~60 FPS
        }
    }

    init {
        setWillNotDraw(false)
    }

    fun setHeartRate(bpm: Int) {
        if (bpm in 30..220) {
            this.heartRateBpm = bpm
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        stepX = 2.0f
        numPoints = (w / stepX).toInt().coerceAtLeast(2)

        ecgBuffer = FloatArray(numPoints)
        sweepIndex = 0
    }

    private fun advanceWaveform() {
        if (numPoints <= 0) return

        // Advance smooth continuous samples per tick
        val samplesPerTick = max(1, numPoints / 160)
        val beatsPerSecond = heartRateBpm / 60.0f
        val phaseStep = beatsPerSecond / (numPoints * 0.35f)

        repeat(samplesPerTick) {
            cardiacPhase = (cardiacPhase + phaseStep) % 1.0f
            ecgBuffer[sweepIndex] = calculatePqrstValue(cardiacPhase)
            sweepIndex = (sweepIndex + 1) % numPoints
        }
    }

    /**
     * Realistic P-Q-R-S-T wave mathematical model computing continuous smooth transition values
     */
    private fun calculatePqrstValue(phase: Float): Float {
        val p = phase % 1.0f
        val noise = (Random.nextFloat() - 0.5f) * 0.015f

        return when {
            // P Wave (0.10 .. 0.22): Smooth rounded bump
            p in 0.10f..0.22f -> {
                val t = (p - 0.10f) / 0.12f
                (0.14f * sin(t * Math.PI).toFloat()) + noise
            }
            // PR Segment (0.22 .. 0.28): Isoelectric baseline
            p in 0.22f..0.28f -> noise

            // Q Wave (0.28 .. 0.31): Narrow downward dip
            p in 0.28f..0.31f -> {
                val t = (p - 0.28f) / 0.03f
                (-0.18f * sin(t * Math.PI).toFloat()) + noise
            }
            // R Wave (0.31 .. 0.37): Sharp tall upward spike
            p in 0.31f..0.37f -> {
                val t = (p - 0.31f) / 0.06f
                (1.00f * sin(t * Math.PI).toFloat()) + noise
            }
            // S Wave (0.37 .. 0.42): Narrow downward dip
            p in 0.37f..0.42f -> {
                val t = (p - 0.37f) / 0.05f
                (-0.32f * sin(t * Math.PI).toFloat()) + noise
            }
            // ST Segment (0.42 .. 0.50): Isoelectric baseline
            p in 0.42f..0.50f -> noise

            // T Wave (0.50 .. 0.70): Smooth rounded bump
            p in 0.50f..0.70f -> {
                val t = (p - 0.50f) / 0.20f
                (0.25f * sin(t * Math.PI).toFloat()) + noise
            }
            // Isoelectric Baseline (0.70 .. 1.00)
            else -> noise
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width
        val h = height
        if (w <= 0 || h <= 0 || numPoints <= 0) return

        // 1. Draw CRT Dark Background
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // 2. Draw CRT Grid Lines scaled dynamically
        val gridStepMajor = max(20f, h / 3f)
        val gridStepMinor = max(10f, h / 6f)

        var x = 0f
        while (x < w) {
            canvas.drawLine(x, 0f, x, h.toFloat(), gridPaintMinor)
            x += gridStepMinor
        }
        var y = 0f
        while (y < h) {
            canvas.drawLine(0f, y, w.toFloat(), y, gridPaintMinor)
            y += gridStepMinor
        }

        x = 0f
        while (x < w) {
            canvas.drawLine(x, 0f, x, h.toFloat(), gridPaintMajor)
            x += gridStepMajor
        }
        y = 0f
        while (y < h) {
            canvas.drawLine(0f, y, w.toFloat(), y, gridPaintMajor)
            y += gridStepMajor
        }

        var sy = 0f
        val scanlineStep = max(3f, h / 18f)
        while (sy < h) {
            canvas.drawLine(0f, sy, w.toFloat(), sy, scanlinePaint)
            sy += scanlineStep
        }

        // 3. Draw Continuous Skinny Phosphor ECG Waveform with CRT Glow
        val centerY = h * 0.54f
        val maxAmplitude = h * 0.28f
        val eraseGap = max(10, numPoints / 25)
        val trailLength = numPoints - eraseGap
        val chunkSize = 16

        var i = 0
        while (i < numPoints) {
            val dist = (sweepIndex - i + numPoints) % numPoints
            if (dist > trailLength) {
                // In erase gap ahead of sweep line
                i++
                continue
            }

            wavePath.reset()
            val startI = i
            val px0 = startI * stepX
            val py0 = (centerY - ecgBuffer[startI] * maxAmplitude).coerceIn(0f, h.toFloat())
            wavePath.moveTo(px0, py0)

            var count = 0
            var endI = startI

            while (count < chunkSize && endI + 1 < numPoints) {
                val nextI = endI + 1
                val nextDist = (sweepIndex - nextI + numPoints) % numPoints
                if (nextDist > trailLength) {
                    break
                }
                endI = nextI
                count++
                val px = endI * stepX
                val py = (centerY - ecgBuffer[endI] * maxAmplitude).coerceIn(0f, h.toFloat())
                wavePath.lineTo(px, py)
            }

            // Calculate decaying alpha for CRT phosphor trailing effect
            val midI = (startI + endI) / 2
            val midDist = (sweepIndex - midI + numPoints) % numPoints
            val decayRatio = 1.0f - (midDist.toFloat() / trailLength.toFloat())
            val alphaFactor = decayRatio.coerceIn(0.0f, 1.0f).toDouble().pow(1.4).toFloat()

            val glowAlpha = (baseGlowAlpha * alphaFactor).toInt().coerceIn(0, 255)
            val waveAlpha = (baseWaveAlpha * alphaFactor).toInt().coerceIn(0, 255)

            if (waveAlpha > 2) {
                glowPaint.color = Color.argb(glowAlpha, baseGlowRed, baseGlowGreen, baseGlowBlue)
                wavePaint.color = Color.argb(waveAlpha, baseWaveRed, baseWaveGreen, baseWaveBlue)

                // Draw outer phosphor glow path first, then skinny crisp main path on top
                canvas.drawPath(wavePath, glowPaint)
                canvas.drawPath(wavePath, wavePaint)
            }

            if (endI > startI) {
                i = endI
            } else {
                i++
            }
        }

        // 4. Draw Bright Sweep Head Cursor
        val headI = (sweepIndex - 1 + numPoints) % numPoints
        val headX = headI * stepX
        val headY = (centerY - ecgBuffer[headI] * maxAmplitude).coerceIn(0f, h.toFloat())

        canvas.drawCircle(headX, headY, 3.5f, sweepHeadPaint)
        canvas.drawLine(headX, 0f, headX, h.toFloat(), beamPaint)

        // 5. Draw CRT Monospace Overlay Header
        textPaint.textSize = (h * 0.16f).coerceIn(10f, 16f)
        val textY = (h * 0.20f).coerceIn(12f, 20f)
        canvas.drawText("ECG LEAD II | $heartRateBpm BPM | 25mm/s 10mm/mV", 8f, textY, textPaint)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isAnimating = true
        mainHandler.post(animationRunnable)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        isAnimating = false
        mainHandler.removeCallbacks(animationRunnable)
    }
}
