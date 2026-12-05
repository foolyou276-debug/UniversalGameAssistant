package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.appcompat.widget.AppCompatTextView;

/**
 * 100% Pure-Code Recreation of the Crystalline Winged Boost Button (25276.png).
 * Extends AppCompatTextView so it seamlessly works as btnOneClickBoost with zero PNG bitmaps
 * and 60 FPS neon border comets, pulsing top/bottom 3D crystal gems, chevron glow, glass sweep & tap flash.
 */
public class CyberBoostButtonView extends AppCompatTextView {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path outerPath = new Path();
    private final Path innerPath = new Path();
    private final Path topGemPath = new Path();
    private final Path topWingLeft = new Path();
    private final Path topWingRight = new Path();
    private final Path botGemPath = new Path();
    private final Path segPath = new Path();
    private final PathMeasure pm = new PathMeasure();

    private final long startNs;
    private float pressFlash = 0f;
    private float lastW = 0, lastH = 0;

    public CyberBoostButtonView(Context context) {
        super(context);
        startNs = System.nanoTime();
        init();
    }

    public CyberBoostButtonView(Context context, AttributeSet attrs) {
        super(context, attrs);
        startNs = System.nanoTime();
        init();
    }

    private void init() {
        setLayerType(LAYER_TYPE_HARDWARE, null);
        strokePaint.setStyle(Paint.Style.STROKE);
        cometGlowPaint.setStyle(Paint.Style.STROKE);
        cometGlowPaint.setStrokeCap(Paint.Cap.ROUND);
        cometGlowPaint.setColor(Color.argb(195, 200, 60, 255));
        cometCorePaint.setStyle(Paint.Style.STROKE);
        cometCorePaint.setStrokeCap(Paint.Cap.ROUND);
        cometCorePaint.setColor(Color.argb(248, 255, 245, 255));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            pressFlash = 1.0f;
            postInvalidateOnAnimation();
        }
        return super.onTouchEvent(event);
    }

    private void buildGeometry(float w, float h) {
        lastW = w;
        lastH = h;

        float topY = h * 0.22f;
        float botY = h * 0.80f;
        float midY = (topY + botY) * 0.5f;

        // Symmetrical pointed hexagonal crystalline outer shell matching 25276.png
        outerPath.reset();
        outerPath.moveTo(w * 0.12f, topY);
        outerPath.lineTo(w * 0.88f, topY);
        outerPath.lineTo(w * 0.985f, midY);
        outerPath.lineTo(w * 0.88f, botY);
        outerPath.lineTo(w * 0.12f, botY);
        outerPath.lineTo(w * 0.015f, midY);
        outerPath.close();
        pm.setPath(outerPath, true);

        // Inner dark obsidian-violet glass chamber
        innerPath.reset();
        innerPath.moveTo(w * 0.145f, topY + h * 0.075f);
        innerPath.lineTo(w * 0.855f, topY + h * 0.075f);
        innerPath.lineTo(w * 0.935f, midY);
        innerPath.lineTo(w * 0.855f, botY - h * 0.075f);
        innerPath.lineTo(w * 0.145f, botY - h * 0.075f);
        innerPath.lineTo(w * 0.065f, midY);
        innerPath.close();

        // Top-Center 3D Faceted Crystal Gem
        float cx = w * 0.50f;
        topGemPath.reset();
        topGemPath.moveTo(cx, h * 0.03f);
        topGemPath.lineTo(cx + h * 0.15f, topY + h * 0.02f);
        topGemPath.lineTo(cx, topY + h * 0.17f);
        topGemPath.lineTo(cx - h * 0.15f, topY + h * 0.02f);
        topGemPath.close();

        // Symmetrical Swept Wings flanking Top Gem
        topWingLeft.reset();
        topWingLeft.moveTo(cx - h * 0.16f, topY + h * 0.01f);
        topWingLeft.lineTo(cx - h * 0.48f, h * 0.13f);
        topWingLeft.lineTo(cx - h * 0.36f, topY + h * 0.06f);
        topWingLeft.lineTo(cx - h * 0.14f, topY + h * 0.06f);
        topWingLeft.close();

        topWingRight.reset();
        topWingRight.moveTo(cx + h * 0.16f, topY + h * 0.01f);
        topWingRight.lineTo(cx + h * 0.48f, h * 0.13f);
        topWingRight.lineTo(cx + h * 0.36f, topY + h * 0.06f);
        topWingRight.lineTo(cx + h * 0.14f, topY + h * 0.06f);
        topWingRight.close();

        // Bottom-Center Inverted Crystal Spike
        botGemPath.reset();
        botGemPath.moveTo(cx - h * 0.18f, botY - h * 0.03f);
        botGemPath.lineTo(cx + h * 0.18f, botY - h * 0.03f);
        botGemPath.lineTo(cx, h * 0.96f);
        botGemPath.close();

        cometGlowPaint.setStrokeWidth(Math.max(4.5f, h * 0.085f));
        cometCorePaint.setStrokeWidth(Math.max(1.8f, h * 0.032f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) { super.onDraw(canvas); return; }
        if (w != lastW || h != lastH) buildGeometry(w, h);

        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float midY = h * 0.51f;

        // Outer crystalline purple-violet shell
        fillPaint.setShader(new LinearGradient(0, h * 0.2f, w, h * 0.8f,
                new int[]{Color.argb(235, 118, 28, 210), Color.argb(240, 26, 8, 52), Color.argb(235, 138, 32, 225)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(outerPath, fillPaint);

        // Dark liquid glass inner core
        fillPaint.setShader(new LinearGradient(0, h * 0.25f, 0, h * 0.78f,
                Color.argb(244, 18, 6, 38), Color.argb(248, 8, 3, 18), Shader.TileMode.CLAMP));
        canvas.drawPath(innerPath, fillPaint);

        // Clipped diagonal liquid-glass light pass + press energy flash
        int save = canvas.save();
        canvas.clipPath(innerPath);
        float sweepPos = ((t % 3.4f) / 3.4f) * 1.8f - 0.4f;
        float sx = sweepPos * w;
        fillPaint.setShader(new LinearGradient(sx - w * 0.14f, 0, sx + w * 0.14f, h,
                new int[]{Color.TRANSPARENT, Color.argb(55, 255, 240, 255), Color.argb(28, 200, 80, 255), Color.TRANSPARENT},
                new float[]{0f, 0.46f, 0.58f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, fillPaint);

        if (pressFlash > 0.02f) {
            fillPaint.setShader(null);
            fillPaint.setColor(Color.argb((int) (135 * pressFlash), 235, 150, 255));
            canvas.drawRect(0, 0, w, h, fillPaint);
            pressFlash *= 0.86f;
        }
        canvas.restoreToCount(save);

        // Nested left & right glowing chevrons (< >)
        float chevPulse = 0.55f + 0.45f * (float) Math.sin(t * 3.4f);
        strokePaint.setShader(null);
        strokePaint.setColor(Color.argb((int) (150 + 100 * chevPulse), 230, 145, 255));
        strokePaint.setStrokeWidth(Math.max(1.5f, h * 0.028f));
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        // Left inner chevron
        canvas.drawLine(w * 0.125f, h * 0.34f, w * 0.088f, midY, strokePaint);
        canvas.drawLine(w * 0.088f, midY, w * 0.125f, h * 0.68f, strokePaint);
        // Right inner chevron
        canvas.drawLine(w * 0.875f, h * 0.34f, w * 0.912f, midY, strokePaint);
        canvas.drawLine(w * 0.912f, midY, w * 0.875f, h * 0.68f, strokePaint);

        // Outer neon purple-white gradient rim
        strokePaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.parseColor("#F5E4FF"), Color.parseColor("#B829FF"), Color.parseColor("#FF2A85"), Color.parseColor("#F5E4FF")},
                null, Shader.TileMode.CLAMP));
        strokePaint.setStrokeWidth(Math.max(2.0f, h * 0.036f));
        canvas.drawPath(outerPath, strokePaint);
        strokePaint.setShader(null);

        // Traveling neon border comets
        float len = pm.getLength();
        if (len > 0) {
            float segLen = len * 0.16f;
            float d1 = ((t * 0.34f) % 1.0f) * len;
            drawWrapped(canvas, d1, segLen, len, cometGlowPaint);
            drawWrapped(canvas, d1 + segLen * 0.25f, segLen * 0.46f, len, cometCorePaint);

            float d2 = (d1 + len * 0.5f) % len;
            drawWrapped(canvas, d2, segLen * 0.85f, len, cometGlowPaint);
            drawWrapped(canvas, d2 + segLen * 0.2f, segLen * 0.40f, len, cometCorePaint);
        }

        // Top Swept Wings + Top & Bottom 3D Crystal Gems with pulsing aura
        float gemPulse = 0.55f + 0.45f * (float) Math.sin(t * 2.8f);
        drawGlow(canvas, w * 0.50f, h * 0.20f, h * 0.32f, Color.argb((int) (145 * gemPulse), 215, 70, 255));
        drawGlow(canvas, w * 0.50f, h * 0.84f, h * 0.24f, Color.argb((int) (125 * gemPulse), 215, 70, 255));

        fillPaint.setShader(new LinearGradient(0, h * 0.04f, 0, h * 0.38f,
                Color.WHITE, Color.parseColor("#B81EFF"), Shader.TileMode.CLAMP));
        canvas.drawPath(topWingLeft, fillPaint);
        canvas.drawPath(topWingRight, fillPaint);
        canvas.drawPath(topGemPath, fillPaint);
        canvas.drawPath(botGemPath, fillPaint);

        // Draw crisp button text on top
        super.onDraw(canvas);
        postInvalidateOnAnimation();
    }

    private void drawWrapped(Canvas c, float start, float segLen, float total, Paint p) {
        segPath.reset();
        float s = start % total;
        float e = s + segLen;
        if (e <= total) pm.getSegment(s, e, segPath, true);
        else {
            pm.getSegment(s, total, segPath, true);
            pm.getSegment(0, e - total, segPath, true);
        }
        c.drawPath(segPath, p);
    }

    private void drawGlow(Canvas c, float cx, float cy, float r, int color) {
        glowPaint.setShader(new RadialGradient(cx, cy, Math.max(4f, r),
                new int[]{color, Color.TRANSPARENT}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, glowPaint);
    }
}
