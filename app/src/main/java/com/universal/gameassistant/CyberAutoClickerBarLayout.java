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
import android.widget.LinearLayout;

/**
 * 100% Pure-Code Recreation of the Wide Crystalline Crowned Auto Clicker Bar (25277.png).
 * Zero PNG bitmaps. Includes sharp pointed crystal end-caps, top-center 3D Crown, bottom vents & spike,
 * smoky dark glass interior, diagonal reflection sweep, and 60 FPS traveling neon border comets.
 */
public class CyberAutoClickerBarLayout extends LinearLayout {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path outerPath = new Path();
    private final Path innerPath = new Path();
    private final Path crownPath = new Path();
    private final Path botSpikePath = new Path();
    private final Path segPath = new Path();
    private final PathMeasure pm = new PathMeasure();

    private final long startNs;
    private float lastW = 0, lastH = 0;

    public CyberAutoClickerBarLayout(Context context) {
        super(context);
        startNs = System.nanoTime();
        init();
    }

    public CyberAutoClickerBarLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        startNs = System.nanoTime();
        init();
    }

    private void init() {
        setWillNotDraw(false);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        strokePaint.setStyle(Paint.Style.STROKE);
        cometGlowPaint.setStyle(Paint.Style.STROKE);
        cometGlowPaint.setStrokeCap(Paint.Cap.ROUND);
        cometGlowPaint.setColor(Color.argb(195, 196, 60, 255));
        cometCorePaint.setStyle(Paint.Style.STROKE);
        cometCorePaint.setStrokeCap(Paint.Cap.ROUND);
        cometCorePaint.setColor(Color.argb(245, 255, 245, 255));
    }

    private void buildGeometry(float w, float h) {
        lastW = w; lastH = h;
        float topY = h * 0.22f, botY = h * 0.80f, midY = (topY + botY) * 0.5f;

        // Wide pointed hexagonal crystalline toolbar matching 25277.png
        outerPath.reset();
        outerPath.moveTo(w * 0.085f, topY);
        outerPath.lineTo(w * 0.915f, topY);
        outerPath.lineTo(w * 0.990f, midY);
        outerPath.lineTo(w * 0.915f, botY);
        outerPath.lineTo(w * 0.085f, botY);
        outerPath.lineTo(w * 0.010f, midY);
        outerPath.close();
        pm.setPath(outerPath, true);

        innerPath.reset();
        innerPath.moveTo(w * 0.102f, topY + h * 0.065f);
        innerPath.lineTo(w * 0.898f, topY + h * 0.065f);
        innerPath.lineTo(w * 0.956f, midY);
        innerPath.lineTo(w * 0.898f, botY - h * 0.065f);
        innerPath.lineTo(w * 0.102f, botY - h * 0.065f);
        innerPath.lineTo(w * 0.044f, midY);
        innerPath.close();

        // Top-Center 3D Crown Emblem
        float cx = w * 0.50f, cy = topY, cw = h * 0.42f, ch = h * 0.24f;
        crownPath.reset();
        crownPath.moveTo(cx - cw * 0.44f, cy + ch * 0.35f);
        crownPath.lineTo(cx - cw * 0.60f, cy - ch * 0.32f);
        crownPath.lineTo(cx - cw * 0.22f, cy + ch * 0.02f);
        crownPath.lineTo(cx, cy - ch * 0.72f);
        crownPath.lineTo(cx + cw * 0.22f, cy + ch * 0.02f);
        crownPath.lineTo(cx + cw * 0.60f, cy - ch * 0.32f);
        crownPath.lineTo(cx + cw * 0.44f, cy + ch * 0.35f);
        crownPath.close();

        // Bottom-center inverted spike
        botSpikePath.reset();
        botSpikePath.moveTo(cx - h * 0.18f, botY - h * 0.02f);
        botSpikePath.lineTo(cx + h * 0.18f, botY - h * 0.02f);
        botSpikePath.lineTo(cx, h * 0.96f);
        botSpikePath.close();

        cometGlowPaint.setStrokeWidth(Math.max(4.5f, h * 0.075f));
        cometCorePaint.setStrokeWidth(Math.max(1.8f, h * 0.028f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) { super.onDraw(canvas); return; }
        if (w != lastW || h != lastH) buildGeometry(w, h);

        float t = (System.nanoTime() - startNs) / 1_000_000_000f;

        // Outer translucent violet crystalline frame
        fillPaint.setShader(new LinearGradient(0, h * 0.2f, w, h * 0.8f,
                new int[]{Color.argb(235, 115, 25, 205), Color.argb(242, 22, 6, 44), Color.argb(235, 130, 30, 220)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(outerPath, fillPaint);

        // Dark glass interior
        fillPaint.setShader(new LinearGradient(0, h * 0.24f, 0, h * 0.78f,
                Color.argb(244, 16, 5, 32), Color.argb(248, 7, 2, 16), Shader.TileMode.CLAMP));
        canvas.drawPath(innerPath, fillPaint);

        // Diagonal glossy glass sweep
        int save = canvas.save();
        canvas.clipPath(innerPath);
        float gx = (((t % 4.0f) / 4.0f) * 1.8f - 0.4f) * w;
        fillPaint.setShader(new LinearGradient(gx - w * 0.12f, 0, gx + w * 0.12f, h,
                new int[]{Color.TRANSPARENT, Color.argb(45, 255, 240, 255), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, fillPaint);
        canvas.restoreToCount(save);

        // Neon purple-white outer rim
        strokePaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.parseColor("#F5E6FF"), Color.parseColor("#B300FF"), Color.parseColor("#6A00FF"), Color.parseColor("#F5E6FF")},
                null, Shader.TileMode.CLAMP));
        strokePaint.setStrokeWidth(Math.max(2.0f, h * 0.032f));
        canvas.drawPath(outerPath, strokePaint);
        strokePaint.setShader(null);

        // Traveling neon border comets
        float len = pm.getLength();
        if (len > 0) {
            float segLen = len * 0.14f;
            float d1 = ((t * 0.30f) % 1.0f) * len;
            drawWrapped(canvas, d1, segLen, len, cometGlowPaint);
            drawWrapped(canvas, d1 + segLen * 0.25f, segLen * 0.45f, len, cometCorePaint);

            float d2 = (d1 + len * 0.5f) % len;
            drawWrapped(canvas, d2, segLen * 0.85f, len, cometGlowPaint);
            drawWrapped(canvas, d2 + segLen * 0.2f, segLen * 0.40f, len, cometCorePaint);
        }

        // Top 3D Crown + Bottom Spike with pulsing aura
        float cp = 0.55f + 0.45f * (float) Math.sin(t * 2.8f);
        glowPaint.setShader(new RadialGradient(w * 0.5f, h * 0.20f, h * 0.30f,
                new int[]{Color.argb((int) (140 * cp), 215, 70, 255), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(w * 0.5f, h * 0.20f, h * 0.30f, glowPaint);

        fillPaint.setShader(new LinearGradient(0, h * 0.04f, 0, h * 0.34f,
                Color.WHITE, Color.parseColor("#B81EFF"), Shader.TileMode.CLAMP));
        canvas.drawPath(crownPath, fillPaint);
        canvas.drawPath(botSpikePath, fillPaint);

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
}
