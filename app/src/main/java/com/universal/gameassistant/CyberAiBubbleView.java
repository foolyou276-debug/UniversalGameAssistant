package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * 100% Pure-Code Recreation of the Hooded Cyberpunk AI Playmate Floating Bubble (25278.png).
 * Zero PNG bitmaps. 60 FPS animated rotating neon ring, pulsing glowing eyes with flowing energy wisps,
 * crystalline hood, cyber mask, silver hair, and bottom winged Crown emblem.
 */
public class CyberAiBubbleView extends View {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path hoodPath = new Path();
    private final Path hairPath = new Path();
    private final Path maskPath = new Path();
    private final Path eyeL = new Path();
    private final Path eyeR = new Path();
    private final Path crownPath = new Path();
    private final Path wispPath = new Path();
    private final RectF arcRect = new RectF();

    private final long startNs;
    private float lastW = 0, lastH = 0;

    public CyberAiBubbleView(Context context) {
        super(context);
        startNs = System.nanoTime();
        setLayerType(LAYER_TYPE_HARDWARE, null);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
    }

    private void buildGeometry(float w, float h) {
        lastW = w; lastH = h;
        float cx = w * 0.5f, cy = h * 0.5f, r = Math.min(w, h) * 0.44f;

        // Crystalline faceted hood
        hoodPath.reset();
        hoodPath.moveTo(cx, cy - r * 0.92f);
        hoodPath.lineTo(cx + r * 0.62f, cy - r * 0.30f);
        hoodPath.lineTo(cx + r * 0.78f, cy + r * 0.16f);
        hoodPath.lineTo(cx + r * 0.42f, cy + r * 0.54f);
        hoodPath.lineTo(cx - r * 0.42f, cy + r * 0.54f);
        hoodPath.lineTo(cx - r * 0.78f, cy + r * 0.16f);
        hoodPath.lineTo(cx - r * 0.62f, cy - r * 0.30f);
        hoodPath.close();

        // Silver windswept hair spikes under hood
        hairPath.reset();
        hairPath.moveTo(cx - r * 0.36f, cy - r * 0.22f);
        hairPath.lineTo(cx + r * 0.10f, cy - r * 0.54f);
        hairPath.lineTo(cx + r * 0.36f, cy - r * 0.26f);
        hairPath.lineTo(cx + r * 0.12f, cy - r * 0.16f);
        hairPath.lineTo(cx - r * 0.08f, cy - r * 0.02f);
        hairPath.lineTo(cx - r * 0.18f, cy - r * 0.14f);
        hairPath.lineTo(cx - r * 0.46f, cy - r * 0.04f);
        hairPath.close();

        // Angular cyber face mask
        maskPath.reset();
        maskPath.moveTo(cx - r * 0.34f, cy + r * 0.08f);
        maskPath.lineTo(cx, cy + r * 0.18f);
        maskPath.lineTo(cx + r * 0.34f, cy + r * 0.08f);
        maskPath.lineTo(cx + r * 0.26f, cy + r * 0.40f);
        maskPath.lineTo(cx, cy + r * 0.50f);
        maskPath.lineTo(cx - r * 0.26f, cy + r * 0.40f);
        maskPath.close();

        // Fierce glowing eyes
        eyeL.reset();
        eyeL.moveTo(cx - r * 0.36f, cy - r * 0.04f);
        eyeL.lineTo(cx - r * 0.12f, cy + r * 0.04f);
        eyeL.lineTo(cx - r * 0.28f, cy + r * 0.08f);
        eyeL.close();

        eyeR.reset();
        eyeR.moveTo(cx + r * 0.36f, cy - r * 0.04f);
        eyeR.lineTo(cx + r * 0.12f, cy + r * 0.04f);
        eyeR.lineTo(cx + r * 0.28f, cy + r * 0.08f);
        eyeR.close();

        // Bottom winged Crown emblem
        float crY = cy + r * 0.66f, crW = r * 0.38f, crH = r * 0.22f;
        crownPath.reset();
        crownPath.moveTo(cx - crW * 0.46f, crY + crH * 0.4f);
        crownPath.lineTo(cx - crW * 0.60f, crY - crH * 0.3f);
        crownPath.lineTo(cx - crW * 0.22f, crY + crH * 0.05f);
        crownPath.lineTo(cx, crY - crH * 0.65f);
        crownPath.lineTo(cx + crW * 0.22f, crY + crH * 0.05f);
        crownPath.lineTo(cx + crW * 0.60f, crY - crH * 0.3f);
        crownPath.lineTo(cx + crW * 0.46f, crY + crH * 0.4f);
        crownPath.close();

        arcRect.set(cx - r, cy - r, cx + r, cy + r);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (w != lastW || h != lastH) buildGeometry(w, h);

        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float cx = w * 0.5f, cy = h * 0.5f, r = Math.min(w, h) * 0.44f;

        // Outer cosmic purple aura
        float auraP = 0.6f + 0.4f * (float) Math.sin(t * 2.8f);
        drawGlow(canvas, cx, cy, r * 1.14f, Color.argb((int) (135 * auraP), 185, 45, 255));

        // Dark circular core background
        fillPaint.setShader(new RadialGradient(cx, cy, r,
                new int[]{Color.parseColor("#240942"), Color.parseColor("#0B0318")},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, fillPaint);

        // Clip character cleanly inside circular bubble
        int save = canvas.save();
        Path clip = new Path();
        clip.addCircle(cx, cy, r * 0.96f, Path.Direction.CW);
        canvas.clipPath(clip);

        // Faceted crystalline hood
        fillPaint.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                new int[]{Color.parseColor("#5A189A"), Color.parseColor("#18062E"), Color.parseColor("#9D4EDD")},
                null, Shader.TileMode.CLAMP));
        canvas.drawPath(hoodPath, fillPaint);
        strokePaint.setShader(null);
        strokePaint.setColor(Color.parseColor("#E0AAFF"));
        strokePaint.setStrokeWidth(Math.max(1.5f, r * 0.045f));
        canvas.drawPath(hoodPath, strokePaint);

        // Dark face void under hood
        fillPaint.setShader(null);
        fillPaint.setColor(Color.parseColor("#090212"));
        canvas.drawCircle(cx, cy + r * 0.04f, r * 0.42f, fillPaint);

        // Silver-white windswept hair
        fillPaint.setShader(new LinearGradient(cx, cy - r * 0.55f, cx, cy,
                Color.WHITE, Color.parseColor("#C8B6FF"), Shader.TileMode.CLAMP));
        canvas.drawPath(hairPath, fillPaint);

        // Cyber mask + neon purple slit highlights
        fillPaint.setShader(new LinearGradient(cx, cy, cx, cy + r * 0.5f,
                Color.parseColor("#2B114D"), Color.parseColor("#0E041C"), Shader.TileMode.CLAMP));
        canvas.drawPath(maskPath, fillPaint);
        strokePaint.setColor(Color.parseColor("#C77DFF"));
        strokePaint.setStrokeWidth(Math.max(1.2f, r * 0.032f));
        canvas.drawPath(maskPath, strokePaint);

        // Glowing eyes + flowing animated magenta energy wisps!
        float eyeP = 0.6f + 0.4f * (float) Math.sin(t * 4.0f);
        drawGlow(canvas, cx - r * 0.24f, cy + r * 0.02f, r * (0.28f + 0.05f * eyeP), Color.argb((int) (200 * eyeP), 235, 65, 255));
        drawGlow(canvas, cx + r * 0.24f, cy + r * 0.02f, r * (0.28f + 0.05f * eyeP), Color.argb((int) (200 * eyeP), 235, 65, 255));

        // Animated flowing energy wisps streaming from eyes
        strokePaint.setColor(Color.argb((int) (185 * eyeP), 240, 100, 255));
        strokePaint.setStrokeWidth(Math.max(1.8f, r * 0.05f));
        float waveY = (float) Math.sin(t * 5.0f) * r * 0.08f;
        wispPath.reset();
        wispPath.moveTo(cx + r * 0.26f, cy + r * 0.02f);
        wispPath.quadTo(cx + r * 0.58f, cy - r * 0.10f + waveY, cx + r * 0.90f, cy - r * 0.22f - waveY);
        canvas.drawPath(wispPath, strokePaint);

        wispPath.reset();
        wispPath.moveTo(cx - r * 0.26f, cy + r * 0.02f);
        wispPath.quadTo(cx - r * 0.58f, cy - r * 0.08f - waveY, cx - r * 0.88f, cy - r * 0.18f + waveY);
        canvas.drawPath(wispPath, strokePaint);

        // Pure white eye cores
        fillPaint.setShader(null);
        fillPaint.setColor(Color.WHITE);
        canvas.drawPath(eyeL, fillPaint);
        canvas.drawPath(eyeR, fillPaint);

        // Bottom 3D Crown emblem
        fillPaint.setShader(new LinearGradient(cx, cy + r * 0.45f, cx, cy + r * 0.82f,
                Color.WHITE, Color.parseColor("#C724FF"), Shader.TileMode.CLAMP));
        canvas.drawPath(crownPath, fillPaint);

        canvas.restoreToCount(save);

        // Static crystalline neon violet/cyan ring
        strokePaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.parseColor("#F5E6FF"), Color.parseColor("#B300FF"), Color.parseColor("#38B6FF"), Color.parseColor("#F5E6FF")},
                null, Shader.TileMode.CLAMP));
        strokePaint.setStrokeWidth(Math.max(2.4f, r * 0.075f));
        canvas.drawCircle(cx, cy, r, strokePaint);
        strokePaint.setShader(null);

        // Rotating bright neon comet arcs on the circular rim
        float rotDeg = (t * 95f) % 360f;
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(Math.max(2.0f, r * 0.06f));
        canvas.drawArc(arcRect, rotDeg, 45f, false, strokePaint);
        canvas.drawArc(arcRect, (rotDeg + 180f) % 360f, 38f, false, strokePaint);

        postInvalidateOnAnimation();
    }

    private void drawGlow(Canvas c, float cx, float cy, float r, int color) {
        glowPaint.setShader(new RadialGradient(cx, cy, Math.max(4f, r),
                new int[]{color, Color.TRANSPARENT}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, glowPaint);
    }
}
