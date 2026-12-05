package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * 100% Pure-Code Crosshair Studio featuring exact vector recreations of:
 * - Style 0: 25279.png (Neon Purple/Crimson Diamond Spear Sniper Reticle)
 * - Style 1: Precision Micro Dot
 * - Style 2: Tactical Circle + Dot
 * - Style 3: 25280.png (Cyber Mecha Purple/Red/White Armored Scope)
 */
public class CrosshairView extends View {
    public static final int[] COLORS = new int[] {
            Color.parseColor("#B300FF"), // Game Turbo Neon Purple
            Color.parseColor("#FF1744"), // Crimson Red
            Color.parseColor("#00E5FF"), // Cyber Cyan
            Color.parseColor("#00FF88"), // Tactical Green
            Color.WHITE                  // Pure White
    };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();
    private final Path tmpPath = new Path();

    private int style = 0;
    private int colorIndex = 0;
    private float scale = 1.0f;
    private int alpha = 240;

    public CrosshairView(Context context) {
        super(context);
        updatePaints();
    }

    public void configure(int style, int colorIndex, float scale, int alpha) {
        this.style = style % 4;
        this.colorIndex = colorIndex % COLORS.length;
        this.scale = Math.max(0.5f, Math.min(2.0f, scale));
        this.alpha = Math.max(50, Math.min(255, alpha));
        updatePaints();
        invalidate();
    }

    private void updatePaints() {
        int col = COLORS[colorIndex];
        paint.setColor(col);
        paint.setAlpha(alpha);
        paint.setStrokeCap(Paint.Cap.ROUND);

        accentPaint.setColor(Color.parseColor("#FF1744"));
        accentPaint.setAlpha(alpha);
        accentPaint.setStrokeCap(Paint.Cap.ROUND);

        whitePaint.setColor(Color.WHITE);
        whitePaint.setAlpha(alpha);
        whitePaint.setStrokeCap(Paint.Cap.ROUND);

        dashPaint.setColor(col);
        dashPaint.setAlpha((int) (alpha * 0.7f));
        dashPaint.setStyle(Paint.Style.STROKE);
        dashPaint.setPathEffect(new DashPathEffect(new float[]{6f * scale, 5f * scale}, 0));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float maxR = Math.min(cx, cy) * 0.88f * Math.min(1.1f, scale);

        if (style == 0) {
            drawReticle25279(canvas, cx, cy, maxR);
        } else if (style == 1) {
            drawPrecisionDot(canvas, cx, cy, 5.5f * scale);
        } else if (style == 2) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.8f * scale);
            canvas.drawCircle(cx, cy, maxR * 0.45f, paint);
            drawPrecisionDot(canvas, cx, cy, 3.8f * scale);
        } else {
            drawMechaScope25280(canvas, cx, cy, maxR);
        }
    }

    // Exact pure-code recreation of 25279.png
    private void drawReticle25279(Canvas c, float cx, float cy, float R) {
        // Subtle red-white center glow
        glowPaint.setShader(new RadialGradient(cx, cy, R * 0.25f,
                new int[]{Color.argb(135, 255, 23, 68), Color.TRANSPARENT}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, R * 0.25f, glowPaint);

        // 4 Outer purple quadrant arcs
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2.2f, R * 0.065f));
        arcRect.set(cx - R * 0.72f, cy - R * 0.72f, cx + R * 0.72f, cy + R * 0.72f);
        for (int a = 14; a < 360; a += 90) c.drawArc(arcRect, a, 62f, false, paint);

        // Dashed mid calibration ring
        dashPaint.setStrokeWidth(Math.max(1.2f, R * 0.025f));
        arcRect.set(cx - R * 0.60f, cy - R * 0.60f, cx + R * 0.60f, cy + R * 0.60f);
        for (int a = 18; a < 360; a += 90) c.drawArc(arcRect, a, 54f, false, dashPaint);

        // Inner purple ring
        paint.setStrokeWidth(Math.max(2.0f, R * 0.055f));
        arcRect.set(cx - R * 0.42f, cy - R * 0.42f, cx + R * 0.42f, cy + R * 0.42f);
        for (int a = 10; a < 360; a += 90) c.drawArc(arcRect, a, 70f, false, paint);

        // 4 Diagonal needles (45, 135, 225, 315 deg)
        whitePaint.setStyle(Paint.Style.STROKE);
        whitePaint.setStrokeWidth(Math.max(1.2f, R * 0.028f));
        for (int deg = 45; deg < 360; deg += 90) {
            double rad = Math.toRadians(deg);
            float cos = (float) Math.cos(rad), sin = (float) Math.sin(rad);
            c.drawLine(cx + cos * R * 0.34f, cy + sin * R * 0.34f, cx + cos * R * 0.62f, cy + sin * R * 0.62f, paint);
            c.drawLine(cx + cos * R * 0.36f, cy + sin * R * 0.36f, cx + cos * R * 0.60f, cy + sin * R * 0.60f, whitePaint);
        }

        // Crosshair axis hairlines + double tick marks ||
        accentPaint.setStyle(Paint.Style.STROKE);
        accentPaint.setStrokeWidth(Math.max(1.5f, R * 0.032f));
        c.drawLine(cx - R * 0.52f, cy, cx + R * 0.52f, cy, accentPaint);
        c.drawLine(cx, cy - R * 0.52f, cx, cy + R * 0.52f, accentPaint);

        whitePaint.setStrokeWidth(Math.max(1.4f, R * 0.030f));
        float[] tickD = {R * 0.22f, R * 0.28f};
        float tLen = R * 0.065f;
        for (float d : tickD) {
            c.drawLine(cx - d, cy - tLen, cx - d, cy + tLen, whitePaint);
            c.drawLine(cx + d, cy - tLen, cx + d, cy + tLen, whitePaint);
            c.drawLine(cx - tLen, cy - d, cx + tLen, cy - d, whitePaint);
            c.drawLine(cx - tLen, cy + d, cx + tLen, cy + d, whitePaint);
        }

        // 4 Cardinal white-purple spears with crimson diamond gems inside!
        for (int i = 0; i < 4; i++) {
            c.save();
            c.rotate(i * 90f, cx, cy);
            tmpPath.reset();
            tmpPath.moveTo(cx, cy - R);
            tmpPath.lineTo(cx + R * 0.075f, cy - R * 0.68f);
            tmpPath.lineTo(cx, cy - R * 0.55f);
            tmpPath.lineTo(cx - R * 0.075f, cy - R * 0.68f);
            tmpPath.close();
            whitePaint.setStyle(Paint.Style.FILL);
            c.drawPath(tmpPath, whitePaint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.4f, R * 0.03f));
            c.drawPath(tmpPath, paint);

            // Inner crimson diamond gem
            tmpPath.reset();
            tmpPath.moveTo(cx, cy - R * 0.82f);
            tmpPath.lineTo(cx + R * 0.036f, cy - R * 0.69f);
            tmpPath.lineTo(cx, cy - R * 0.62f);
            tmpPath.lineTo(cx - R * 0.036f, cy - R * 0.69f);
            tmpPath.close();
            accentPaint.setStyle(Paint.Style.FILL);
            c.drawPath(tmpPath, accentPaint);
            c.restore();
        }

        // Crisp white center dot
        whitePaint.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, Math.max(2.6f, R * 0.065f), whitePaint);
    }

    // Exact pure-code recreation of 25280.png (Cyber Mecha Scope)
    private void drawMechaScope25280(Canvas c, float cx, float cy, float R) {
        // Outer purple ring arcs
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2.6f, R * 0.075f));
        arcRect.set(cx - R * 0.78f, cy - R * 0.78f, cx + R * 0.78f, cy + R * 0.78f);
        for (int a = 14; a < 360; a += 90) c.drawArc(arcRect, a, 62f, false, paint);

        // Mid white tactical arcs
        whitePaint.setStyle(Paint.Style.STROKE);
        whitePaint.setStrokeWidth(Math.max(1.8f, R * 0.045f));
        arcRect.set(cx - R * 0.65f, cy - R * 0.65f, cx + R * 0.65f, cy + R * 0.65f);
        for (int a = 18; a < 360; a += 90) c.drawArc(arcRect, a, 54f, false, whitePaint);

        // Inner crimson red tactical arcs
        accentPaint.setStyle(Paint.Style.STROKE);
        accentPaint.setStrokeWidth(Math.max(1.8f, R * 0.042f));
        arcRect.set(cx - R * 0.56f, cy - R * 0.56f, cx + R * 0.56f, cy + R * 0.56f);
        for (int a = 22; a < 360; a += 90) c.drawArc(arcRect, a, 46f, false, accentPaint);

        // Inner center red & purple segmented ring
        arcRect.set(cx - R * 0.24f, cy - R * 0.24f, cx + R * 0.24f, cy + R * 0.24f);
        for (int a = 15; a < 360; a += 90) c.drawArc(arcRect, a, 60f, false, accentPaint);

        // 4 Armored Obsidian/Purple/Red Spear Blades
        for (int i = 0; i < 4; i++) {
            c.save();
            c.rotate(i * 90f, cx, cy);
            tmpPath.reset();
            tmpPath.moveTo(cx, cy - R);
            tmpPath.lineTo(cx + R * 0.095f, cy - R * 0.70f);
            tmpPath.lineTo(cx + R * 0.055f, cy - R * 0.30f);
            tmpPath.lineTo(cx, cy - R * 0.22f);
            tmpPath.lineTo(cx - R * 0.055f, cy - R * 0.30f);
            tmpPath.lineTo(cx - R * 0.095f, cy - R * 0.70f);
            tmpPath.close();

            Paint dark = new Paint(Paint.ANTI_ALIAS_FLAG);
            dark.setColor(Color.argb(alpha, 20, 8, 34));
            c.drawPath(tmpPath, dark);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.6f, R * 0.036f));
            c.drawPath(tmpPath, paint);

            // Glowing crimson energy bar inside spear
            accentPaint.setStyle(Paint.Style.STROKE);
            accentPaint.setStrokeWidth(Math.max(2.2f, R * 0.05f));
            c.drawLine(cx, cy - R * 0.84f, cx, cy - R * 0.42f, accentPaint);
            c.restore();
        }

        // Center 4-point glowing violet-white star diamond
        tmpPath.reset();
        tmpPath.moveTo(cx, cy - R * 0.16f);
        tmpPath.lineTo(cx + R * 0.05f, cy - R * 0.05f);
        tmpPath.lineTo(cx + R * 0.16f, cy);
        tmpPath.lineTo(cx + R * 0.05f, cy + R * 0.05f);
        tmpPath.lineTo(cx, cy + R * 0.16f);
        tmpPath.lineTo(cx - R * 0.05f, cy + R * 0.05f);
        tmpPath.lineTo(cx - R * 0.16f, cy);
        tmpPath.lineTo(cx - R * 0.05f, cy - R * 0.05f);
        tmpPath.close();
        whitePaint.setStyle(Paint.Style.FILL);
        c.drawPath(tmpPath, whitePaint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.5f, R * 0.03f));
        c.drawPath(tmpPath, paint);
    }

    private void drawPrecisionDot(Canvas c, float cx, float cy, float r) {
        glowPaint.setShader(new RadialGradient(cx, cy, r * 3.5f,
                new int[]{COLORS[colorIndex], Color.TRANSPARENT}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r * 3.5f, glowPaint);
        whitePaint.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, r, whitePaint);
    }
}
