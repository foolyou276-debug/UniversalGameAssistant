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
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * 5-Second Multi-Stage AAA Esports Boot Intro Backdrop (60 FPS Pure Code):
 * - 0.0-1.2s: Neon Purple-White Horizon Laser Slice + Spark Ignition
 * - 1.2-2.6s: Cyber Radar Hex Rings Slam & Lock + Energy Shockwave
 * - 2.6-4.0s: Electric Lightning Arcs + Sweeping Scan Beam
 * - 4.0-5.0s: Hyper-Warp Overdrive Acceleration + Shockwave Launch Burst
 */
public class CyberIntroView extends View {

    private static class Spark {
        float x, y, vx, vy, r;
        int col;
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path hexPath = new Path();
    private final Path boltPath = new Path();
    private final RectF arcRect = new RectF();
    private final Spark[] sparks = new Spark[42];
    private final Random rng = new Random();
    private final long startNs;
    private boolean inited = false;

    public CyberIntroView(Context context) {
        super(context);
        startNs = System.nanoTime();
        init();
    }

    public CyberIntroView(Context context, AttributeSet attrs) {
        super(context, attrs);
        startNs = System.nanoTime();
        init();
    }

    private void init() {
        setLayerType(LAYER_TYPE_HARDWARE, null);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
    }

    private void initSparks(float w, float h) {
        int[] cols = {Color.parseColor("#B300FF"), Color.parseColor("#FF1744"), Color.WHITE, Color.parseColor("#38B6FF")};
        for (int i = 0; i < sparks.length; i++) {
            sparks[i] = new Spark();
            sparks[i].x = w * 0.5f;
            sparks[i].y = h * 0.44f;
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float spd = 1.5f + rng.nextFloat() * 5.5f;
            sparks[i].vx = (float) Math.cos(ang) * spd;
            sparks[i].vy = (float) Math.sin(ang) * spd;
            sparks[i].r = 2f + rng.nextFloat() * 3.5f;
            sparks[i].col = cols[rng.nextInt(cols.length)];
        }
        inited = true;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (!inited) initSparks(w, h);

        float t = (System.nanoTime() - startNs) / 1_000_000_000f;
        float cx = w * 0.5f, cy = h * 0.42f;
        float minD = Math.min(w, h);

        // Deep cosmic void backdrop
        paint.setShader(new RadialGradient(cx, cy, Math.max(w, h) * 0.75f,
                new int[]{Color.parseColor("#1D0733"), Color.parseColor("#0A0314"), Color.parseColor("#040108")},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        // Subtle cyberpunk perspective grid floor
        stroke.setColor(Color.argb(32, 180, 70, 255));
        stroke.setStrokeWidth(1.5f);
        for (int i = -6; i <= 6; i++) {
            c.drawLine(cx + i * w * 0.04f, h * 0.58f, cx + i * w * 0.16f, h, stroke);
        }
        for (int j = 0; j < 5; j++) {
            float gy = h * (0.62f + j * 0.09f);
            c.drawLine(0, gy, w, gy, stroke);
        }

        // STAGE 1 (0.0 - 1.2s): Horizon Neon Laser Slice!
        float laserFrac = Math.min(1f, t / 0.95f);
        float laserAlpha = t < 1.3f ? 1f : Math.max(0f, 1f - (t - 1.3f) * 1.4f);
        if (laserAlpha > 0.01f) {
            float halfW = w * 0.5f * laserFrac;
            stroke.setColor(Color.argb((int) (180 * laserAlpha), 195, 50, 255));
            stroke.setStrokeWidth(14f);
            c.drawLine(cx - halfW, cy, cx + halfW, cy, stroke);
            stroke.setColor(Color.argb((int) (255 * laserAlpha), 255, 255, 255));
            stroke.setStrokeWidth(3.5f);
            c.drawLine(cx - halfW, cy, cx + halfW, cy, stroke);
        }

        // STAGE 2, 3, 4 (1.0s - 5.0s): Reactor Rings + Hex Armor + Lightning Arcs!
        if (t >= 0.85f) {
            float p2 = Math.min(1f, (t - 0.85f) / 0.75f);
            float ease = 1f - (float) Math.pow(1f - p2, 3);
            float warpBoost = t > 3.9f ? (1f + (t - 3.9f) * 2.2f) : 1f;
            float baseR = minD * (0.28f + 0.18f * (1f - ease)) * warpBoost;

            // Central reactor aura
            glow.setShader(new RadialGradient(cx, cy, baseR * 1.8f,
                    new int[]{Color.argb((int) (130 * ease), 190, 40, 255), Color.argb((int) (60 * ease), 255, 23, 68), Color.TRANSPARENT},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, baseR * 1.8f, glow);

            // Rotating outer cyber arcs
            float speedMul = t > 3.8f ? 260f : 95f;
            float rot = (t * speedMul) % 360f;
            arcRect.set(cx - baseR, cy - baseR, cx + baseR, cy + baseR);
            stroke.setColor(Color.argb((int) (220 * ease), 185, 45, 255));
            stroke.setStrokeWidth(6f);
            c.drawArc(arcRect, rot, 68f, false, stroke);
            c.drawArc(arcRect, (rot + 120f) % 360f, 68f, false, stroke);
            c.drawArc(arcRect, (rot + 240f) % 360f, 68f, false, stroke);

            // Counter-rotating crimson-white inner arcs
            float r2 = baseR * 0.78f;
            arcRect.set(cx - r2, cy - r2, cx + r2, cy + r2);
            stroke.setColor(Color.argb((int) (235 * ease), 255, 23, 68));
            stroke.setStrokeWidth(3.5f);
            c.drawArc(arcRect, -rot * 1.5f, 80f, false, stroke);
            c.drawArc(arcRect, (-rot * 1.5f + 180f) % 360f, 80f, false, stroke);

            // Rotating neon hexagon frame
            c.save();
            c.rotate(rot * 0.4f, cx, cy);
            hexPath.reset();
            for (int k = 0; k < 6; k++) {
                double a = Math.toRadians(k * 60);
                float hx = cx + (float) Math.cos(a) * baseR * 1.18f;
                float hy = cy + (float) Math.sin(a) * baseR * 1.18f;
                if (k == 0) hexPath.moveTo(hx, hy); else hexPath.lineTo(hx, hy);
            }
            hexPath.close();
            stroke.setColor(Color.argb((int) (105 * ease), 255, 255, 255));
            stroke.setStrokeWidth(2f);
            c.drawPath(hexPath, stroke);
            c.restore();

            // STAGE 3 (2.2s - 4.5s): Crackling electric neon arcs!
            if (t > 2.0f && t < 4.6f && rng.nextInt(3) == 0) {
                boltPath.reset();
                double a1 = rng.nextDouble() * Math.PI * 2.0;
                float bx = cx + (float) Math.cos(a1) * baseR * 0.7f;
                float by = cy + (float) Math.sin(a1) * baseR * 0.7f;
                boltPath.moveTo(bx, by);
                for (int s = 1; s <= 4; s++) {
                    bx += (rng.nextFloat() - 0.5f) * 65f;
                    by += (rng.nextFloat() - 0.5f) * 65f;
                    boltPath.lineTo(bx, by);
                }
                stroke.setColor(Color.argb(200, 235, 175, 255));
                stroke.setStrokeWidth(2.6f);
                c.drawPath(boltPath, stroke);
            }

            // Explosive radial energy sparks
            for (Spark s : sparks) {
                s.x += s.vx * (t > 3.9f ? 3.0f : 1.0f);
                s.y += s.vy * (t > 3.9f ? 3.0f : 1.0f);
                if (s.x < 0 || s.x > w || s.y < 0 || s.y > h) {
                    s.x = cx; s.y = cy;
                }
                paint.setColor(s.col);
                paint.setAlpha(185);
                c.drawCircle(s.x, s.y, s.r, paint);
            }
        }

        // STAGE 4 (4.2s - 5.0s): Final White-Violet Hyper-Warp Flash!
        if (t > 4.25f) {
            float flashFrac = Math.min(1f, (t - 4.25f) / 0.65f);
            c.drawColor(Color.argb((int) (flashFrac * 225), 240, 210, 255));
        }

        postInvalidateOnAnimation();
    }
}
