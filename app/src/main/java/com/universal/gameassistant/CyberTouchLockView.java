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
import android.graphics.Typeface;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 100% Pure-Code Recreation of 25281.png (Crowned Hooded Ninja + Diagonal Neon Chains + Circuit Rails + Glowing Padlock).
 * Zero PNG bitmaps, 60 FPS AMOLED battery-saving Touch Lock Screen.
 */
public class CyberTouchLockView extends View {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path hoodPath = new Path();
    private final Path crownPath = new Path();
    private final Path eyeL = new Path();
    private final Path eyeR = new Path();
    private final Path railTopL = new Path();
    private final Path railTopR = new Path();
    private final Path railBot = new Path();
    private final RectF lockBody = new RectF();
    private final RectF lockShackle = new RectF();
    private final RectF chainLink = new RectF();

    private final SystemStatsHelper stats = new SystemStatsHelper();
    private final SimpleDateFormat clockFmt = new SimpleDateFormat("HH:mm", Locale.US);
    private final long startNs;
    private float lastW = 0, lastH = 0;

    public CyberTouchLockView(Context context) {
        super(context);
        startNs = System.nanoTime();
        setLayerType(LAYER_TYPE_HARDWARE, null);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    private void buildGeometry(float w, float h) {
        lastW = w; lastH = h;
        float cx = w * 0.5f, cy = h * 0.44f, r = Math.min(w, h) * 0.28f;

        // Hooded Ninja Silhouette
        hoodPath.reset();
        hoodPath.moveTo(cx, cy - r * 0.88f);
        hoodPath.lineTo(cx + r * 0.62f, cy - r * 0.22f);
        hoodPath.lineTo(cx + r * 0.88f, cy + r * 0.45f);
        hoodPath.lineTo(cx + r * 0.50f, cy + r * 0.92f);
        hoodPath.lineTo(cx - r * 0.50f, cy + r * 0.92f);
        hoodPath.lineTo(cx - r * 0.88f, cy + r * 0.45f);
        hoodPath.lineTo(cx - r * 0.62f, cy - r * 0.22f);
        hoodPath.close();

        // Regal 3D Purple Crown atop the Hood
        float crY = cy - r * 1.05f, crW = r * 0.88f, crH = r * 0.42f;
        crownPath.reset();
        crownPath.moveTo(cx - crW * 0.44f, crY + crH * 0.45f);
        crownPath.lineTo(cx - crW * 0.62f, crY - crH * 0.35f);
        crownPath.lineTo(cx - crW * 0.26f, crY + crH * 0.04f);
        crownPath.lineTo(cx, crY - crH * 0.78f);
        crownPath.lineTo(cx + crW * 0.26f, crY + crH * 0.04f);
        crownPath.lineTo(cx + crW * 0.62f, crY - crH * 0.35f);
        crownPath.lineTo(cx + crW * 0.44f, crY + crH * 0.45f);
        crownPath.close();

        // Fierce glowing neon eyes
        eyeL.reset();
        eyeL.moveTo(cx - r * 0.38f, cy - r * 0.04f);
        eyeL.lineTo(cx - r * 0.10f, cy + r * 0.05f);
        eyeL.lineTo(cx - r * 0.28f, cy + r * 0.11f);
        eyeL.close();

        eyeR.reset();
        eyeR.moveTo(cx + r * 0.38f, cy - r * 0.04f);
        eyeR.lineTo(cx + r * 0.10f, cy + r * 0.05f);
        eyeR.lineTo(cx + r * 0.28f, cy + r * 0.11f);
        eyeR.close();

        // Symmetrical Cyberpunk Circuit Wings (Top-Left & Top-Right)
        railTopL.reset();
        railTopL.moveTo(0, h * 0.08f);
        railTopL.lineTo(w * 0.12f, h * 0.20f);
        railTopL.lineTo(w * 0.20f, h * 0.20f);
        railTopL.lineTo(w * 0.26f, h * 0.30f);
        railTopL.lineTo(w * 0.33f, h * 0.30f);

        railTopR.reset();
        railTopR.moveTo(w, h * 0.08f);
        railTopR.lineTo(w * 0.88f, h * 0.20f);
        railTopR.lineTo(w * 0.80f, h * 0.20f);
        railTopR.lineTo(w * 0.74f, h * 0.30f);
        railTopR.lineTo(w * 0.67f, h * 0.30f);

        // Bottom Neon Cyberpunk Rail framing Padlock
        railBot.reset();
        railBot.moveTo(0, h * 0.86f);
        railBot.lineTo(w * 0.22f, h * 0.86f);
        railBot.lineTo(w * 0.26f, h * 0.82f);
        railBot.lineTo(w * 0.42f, h * 0.82f);
        railBot.lineTo(w * 0.50f, h * 0.94f);
        railBot.lineTo(w * 0.58f, h * 0.82f);
        railBot.lineTo(w * 0.74f, h * 0.82f);
        railBot.lineTo(w * 0.78f, h * 0.86f);
        railBot.lineTo(w, h * 0.86f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (w != lastW || h != lastH) buildGeometry(w, h);

        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float cx = w * 0.5f, cy = h * 0.44f, r = Math.min(w, h) * 0.28f;
        float pulse = 0.55f + 0.45f * (float) Math.sin(t * 2.6f);

        // Deep AMOLED black void
        canvas.drawColor(Color.argb(242, 5, 1, 10));

        // Central cosmic purple halo ring behind hooded ninja
        drawGlow(canvas, cx, cy, r * 1.45f, Color.argb((int) (125 * pulse), 185, 35, 255));
        strokePaint.setColor(Color.argb((int) (145 + 90 * pulse), 205, 85, 255));
        strokePaint.setStrokeWidth(Math.max(4f, r * 0.045f));
        canvas.drawCircle(cx, cy, r * 1.05f, strokePaint);

        // Cyberpunk Circuit Wings & Bottom Rail
        strokePaint.setColor(Color.parseColor("#B300FF"));
        strokePaint.setStrokeWidth(Math.max(3.5f, h * 0.008f));
        canvas.drawPath(railTopL, strokePaint);
        canvas.drawPath(railTopR, strokePaint);
        canvas.drawPath(railBot, strokePaint);

        strokePaint.setColor(Color.argb(190, 255, 230, 255));
        strokePaint.setStrokeWidth(Math.max(1.5f, h * 0.003f));
        canvas.drawPath(railTopL, strokePaint);
        canvas.drawPath(railTopR, strokePaint);
        canvas.drawPath(railBot, strokePaint);

        // Diagonal Glowing Neon Chains on Left & Right leading to Padlock!
        drawNeonChain(canvas, 0, h * 0.28f, cx - r * 0.55f, h * 0.78f, t);
        drawNeonChain(canvas, w, h * 0.28f, cx + r * 0.55f, h * 0.78f, t);

        // Hooded Ninja Silhouette
        fillPaint.setShader(new LinearGradient(cx, cy - r, cx, cy + r,
                Color.parseColor("#1D0834"), Color.parseColor("#080210"), Shader.TileMode.CLAMP));
        canvas.drawPath(hoodPath, fillPaint);
        strokePaint.setColor(Color.parseColor("#D580FF"));
        strokePaint.setStrokeWidth(Math.max(2.6f, r * 0.032f));
        canvas.drawPath(hoodPath, strokePaint);

        // Regal Glowing Purple Crown
        drawGlow(canvas, cx, cy - r * 1.05f, r * 0.55f, Color.argb((int) (140 * pulse), 215, 70, 255));
        fillPaint.setShader(new LinearGradient(cx, cy - r * 1.35f, cx, cy - r * 0.85f,
                Color.WHITE, Color.parseColor("#A600FF"), Shader.TileMode.CLAMP));
        canvas.drawPath(crownPath, fillPaint);

        // Fierce Pulsing Neon Eyes
        float eyeP = 0.65f + 0.35f * (float) Math.sin(t * 4.2f);
        drawGlow(canvas, cx - r * 0.24f, cy + r * 0.02f, r * 0.28f, Color.argb((int) (210 * eyeP), 235, 65, 255));
        drawGlow(canvas, cx + r * 0.24f, cy + r * 0.02f, r * 0.28f, Color.argb((int) (210 * eyeP), 235, 65, 255));
        fillPaint.setShader(null);
        fillPaint.setColor(Color.WHITE);
        canvas.drawPath(eyeL, fillPaint);
        canvas.drawPath(eyeR, fillPaint);

        // Bottom Center Glowing Neon Padlock with Keyhole!
        float lockY = h * 0.81f, lw = Math.min(w, h) * 0.12f, lh = lw * 0.88f;
        drawGlow(canvas, cx, lockY, lw * 1.2f, Color.argb((int) (165 * pulse), 210, 60, 255));

        lockShackle.set(cx - lw * 0.32f, lockY - lh * 1.02f, cx + lw * 0.32f, lockY - lh * 0.15f);
        strokePaint.setColor(Color.parseColor("#F5D6FF"));
        strokePaint.setStrokeWidth(Math.max(4f, lw * 0.11f));
        canvas.drawArc(lockShackle, 180f, 180f, false, strokePaint);

        lockBody.set(cx - lw * 0.5f, lockY - lh * 0.42f, cx + lw * 0.5f, lockY + lh * 0.58f);
        fillPaint.setShader(new LinearGradient(cx, lockBody.top, cx, lockBody.bottom,
                Color.parseColor("#E066FF"), Color.parseColor("#8A00E6"), Shader.TileMode.CLAMP));
        canvas.drawRoundRect(lockBody, 10f, 10f, fillPaint);
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(2.2f);
        canvas.drawRoundRect(lockBody, 10f, 10f, strokePaint);

        // Dark keyhole inside padlock
        fillPaint.setShader(null);
        fillPaint.setColor(Color.parseColor("#120422"));
        canvas.drawCircle(cx, lockY + lh * 0.02f, lw * 0.11f, fillPaint);
        canvas.drawRect(cx - lw * 0.055f, lockY + lh * 0.04f, cx + lw * 0.055f, lockY + lh * 0.34f, fillPaint);

        // Live Clock, Battery, Temp & Unlock Hint
        int bat = stats.getBatteryLevel(getContext());
        float temp = stats.getBatteryTempC(getContext());
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setColor(Color.parseColor("#F0DCFF"));
        textPaint.setTextSize(Math.max(18f, h * 0.032f));
        canvas.drawText(String.format(Locale.US, "%s   |   BAT %d%%   |   %.1f°C",
                clockFmt.format(new Date()), bat, temp), cx, h * 0.07f, textPaint);

        textPaint.setColor(Color.argb((int) (135 + 120 * pulse), 255, 255, 255));
        textPaint.setTextSize(Math.max(15f, h * 0.026f));
        canvas.drawText("DOUBLE-TAP ANYWHERE TO UNLOCK", cx, h * 0.965f, textPaint);

        postInvalidateOnAnimation();
    }

    private void drawNeonChain(Canvas c, float x1, float y1, float x2, float y2, float t) {
        int links = 11;
        float angle = (float) Math.toDegrees(Math.atan2(y2 - y1, x2 - x1));
        for (int i = 0; i < links; i++) {
            float frac = i / (float) (links - 1);
            float lx = x1 + (x2 - x1) * frac;
            float ly = y1 + (y2 - y1) * frac;
            float wave = 0.5f + 0.5f * (float) Math.sin(t * 4.5f - i * 0.65f);
            c.save();
            c.translate(lx, ly);
            c.rotate(angle);
            chainLink.set(-16f, -7f, 16f, 7f);
            strokePaint.setColor(Color.argb((int) (145 + 110 * wave), 210, 80, 255));
            strokePaint.setStrokeWidth(3.2f);
            c.drawRoundRect(chainLink, 7f, 7f, strokePaint);
            c.restore();
        }
    }

    private void drawGlow(Canvas c, float cx, float cy, float r, int color) {
        glowPaint.setShader(new RadialGradient(cx, cy, Math.max(4f, r),
                new int[]{color, Color.TRANSPARENT}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, glowPaint);
    }
}
