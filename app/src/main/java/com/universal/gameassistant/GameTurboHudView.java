package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import java.util.Random;

/**
 * 100% Pure-Code Pixel-Faithful Recreation of the Crystalline Purple Neon GAME TURBO HUD.
 * Includes faceted crystalline wings, 3D multi-tone Crown with center diamond cutout,
 * chamfered X & Signal chambers, glossy pill capsules, 4-point star lens flares, and all 8 60 FPS animations.
 */
public class GameTurboHudView extends View {

    private static class Particle {
        float x, y, vx, vy, r, alpha, phase;
    }

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path outerPath = new Path();
    private final Path innerPath = new Path();
    private final Path topChamberPath = new Path();
    private final Path closeChamberPath = new Path();
    private final Path signalChamberPath = new Path();
    private final Path crownBackPath = new Path();
    private final Path crownFrontPath = new Path();
    private final Path crownBasePath = new Path();
    private final Path crownDiamondPath = new Path();
    private final Path segPath = new Path();
    private final PathMeasure pathMeasure = new PathMeasure();
    private final float[] posArr = new float[2];
    private final RectF rectF = new RectF();
    private final Particle[] particles = new Particle[18];
    private final Random rng = new Random();

    private final long startTimeNs;
    private boolean isCloseTouched = false;
    private float lastW = 0, lastH = 0;

    public GameTurboHudView(Context context) {
        super(context);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        startTimeNs = System.nanoTime();

        strokePaint.setStyle(Paint.Style.STROKE);
        cometGlowPaint.setStyle(Paint.Style.STROKE);
        cometGlowPaint.setStrokeCap(Paint.Cap.ROUND);
        cometGlowPaint.setColor(Color.argb(200, 195, 55, 255));

        cometCorePaint.setStyle(Paint.Style.STROKE);
        cometCorePaint.setStrokeCap(Paint.Cap.ROUND);
        cometCorePaint.setColor(Color.argb(250, 255, 248, 255));

        for (int i = 0; i < particles.length; i++) {
            particles[i] = new Particle();
            resetParticle(particles[i], true);
        }
    }

    public boolean isPointOnCloseButton(float x, float y) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return false;
        float cx = w * 0.905f;
        float cy = h * 0.305f;
        float r = Math.max(w * 0.055f, h * 0.16f);
        float dx = x - cx, dy = y - cy;
        return (dx * dx + dy * dy) <= (r * r);
    }

    public void setCloseHighlighted(boolean highlighted) {
        if (this.isCloseTouched != highlighted) {
            this.isCloseTouched = highlighted;
            postInvalidateOnAnimation();
        }
    }

    private void resetParticle(Particle p, boolean randomY) {
        p.x = 0.03f + rng.nextFloat() * 0.94f;
        p.y = randomY ? (0.04f + rng.nextFloat() * 0.92f) : (0.90f + rng.nextFloat() * 0.08f);
        p.vx = (rng.nextFloat() - 0.5f) * 0.0007f;
        p.vy = -(0.0014f + rng.nextFloat() * 0.0022f);
        p.r = 1.5f + rng.nextFloat() * 2.4f;
        p.alpha = 0.28f + rng.nextFloat() * 0.55f;
        p.phase = rng.nextFloat() * 6.28f;
    }

    private void buildGeometry(float w, float h) {
        lastW = w;
        lastH = h;

        // Exact faceted outer crystalline HUD frame matching 25273.png
        outerPath.reset();
        outerPath.moveTo(w * 0.095f, h * 0.095f);
        outerPath.lineTo(w * 0.905f, h * 0.095f);
        outerPath.lineTo(w * 0.980f, h * 0.385f);
        outerPath.lineTo(w * 0.955f, h * 0.560f);
        outerPath.lineTo(w * 0.900f, h * 0.895f);
        outerPath.lineTo(w * 0.100f, h * 0.895f);
        outerPath.lineTo(w * 0.045f, h * 0.560f);
        outerPath.lineTo(w * 0.020f, h * 0.385f);
        outerPath.close();
        pathMeasure.setPath(outerPath, true);

        // Inner crystalline glass bezel
        innerPath.reset();
        innerPath.moveTo(w * 0.103f, h * 0.130f);
        innerPath.lineTo(w * 0.897f, h * 0.130f);
        innerPath.lineTo(w * 0.962f, h * 0.385f);
        innerPath.lineTo(w * 0.892f, h * 0.858f);
        innerPath.lineTo(w * 0.108f, h * 0.858f);
        innerPath.lineTo(w * 0.038f, h * 0.385f);
        innerPath.close();

        // Top dark-glass header chamber (left & center)
        topChamberPath.reset();
        topChamberPath.moveTo(w * 0.110f, h * 0.148f);
        topChamberPath.lineTo(w * 0.835f, h * 0.148f);
        topChamberPath.lineTo(w * 0.865f, h * 0.305f);
        topChamberPath.lineTo(w * 0.835f, h * 0.468f);
        topChamberPath.lineTo(w * 0.088f, h * 0.468f);
        topChamberPath.lineTo(w * 0.058f, h * 0.365f);
        topChamberPath.close();

        // Separate chamfered Close (X) chamber on top-right
        closeChamberPath.reset();
        closeChamberPath.moveTo(w * 0.852f, h * 0.155f);
        closeChamberPath.lineTo(w * 0.905f, h * 0.155f);
        closeChamberPath.lineTo(w * 0.950f, h * 0.365f);
        closeChamberPath.lineTo(w * 0.930f, h * 0.465f);
        closeChamberPath.lineTo(w * 0.852f, h * 0.465f);
        closeChamberPath.lineTo(w * 0.876f, h * 0.305f);
        closeChamberPath.close();

        // Separate angled Signal Bars chamber on bottom-right
        signalChamberPath.reset();
        signalChamberPath.moveTo(w * 0.822f, h * 0.515f);
        signalChamberPath.lineTo(w * 0.922f, h * 0.515f);
        signalChamberPath.lineTo(w * 0.935f, h * 0.625f);
        signalChamberPath.lineTo(w * 0.888f, h * 0.825f);
        signalChamberPath.lineTo(w * 0.808f, h * 0.825f);
        signalChamberPath.lineTo(w * 0.808f, h * 0.575f);
        signalChamberPath.close();

        // 3D Multi-Faceted Crown (exact match to 25273.png!)
        float cx = w * 0.260f, cy = h * 0.312f, cw = h * 0.32f, ch = h * 0.25f;
        crownBackPath.reset();
        crownBackPath.moveTo(cx - cw * 0.38f, cy + ch * 0.12f);
        crownBackPath.lineTo(cx - cw * 0.26f, cy - ch * 0.42f);
        crownBackPath.lineTo(cx, cy - ch * 0.10f);
        crownBackPath.lineTo(cx + cw * 0.26f, cy - ch * 0.42f);
        crownBackPath.lineTo(cx + cw * 0.38f, cy + ch * 0.12f);
        crownBackPath.close();

        crownFrontPath.reset();
        crownFrontPath.moveTo(cx - cw * 0.44f, cy + ch * 0.36f);
        crownFrontPath.lineTo(cx - cw * 0.58f, cy - ch * 0.30f);
        crownFrontPath.lineTo(cx - cw * 0.22f, cy + ch * 0.02f);
        crownFrontPath.lineTo(cx, cy - ch * 0.64f);
        crownFrontPath.lineTo(cx + cw * 0.22f, cy + ch * 0.02f);
        crownFrontPath.lineTo(cx + cw * 0.58f, cy - ch * 0.30f);
        crownFrontPath.lineTo(cx + cw * 0.44f, cy + ch * 0.36f);
        crownFrontPath.close();

        crownBasePath.reset();
        crownBasePath.moveTo(cx - cw * 0.42f, cy + ch * 0.42f);
        crownBasePath.lineTo(cx + cw * 0.42f, cy + ch * 0.42f);
        crownBasePath.lineTo(cx, cy + ch * 0.60f);
        crownBasePath.close();

        crownDiamondPath.reset();
        crownDiamondPath.moveTo(cx, cy - ch * 0.04f);
        crownDiamondPath.lineTo(cx + cw * 0.11f, cy + ch * 0.12f);
        crownDiamondPath.lineTo(cx, cy + ch * 0.26f);
        crownDiamondPath.lineTo(cx - cw * 0.11f, cy + ch * 0.12f);
        crownDiamondPath.close();

        cometGlowPaint.setStrokeWidth(Math.max(5.5f, h * 0.044f));
        cometCorePaint.setStrokeWidth(Math.max(2.2f, h * 0.017f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (w != lastW || h != lastH) buildGeometry(w, h);

        float t = (System.nanoTime() - startTimeNs) / 1_000_000_000f;

        // 7. Ambient floating purple energy particles
        for (Particle p : particles) {
            p.x += p.vx; p.y += p.vy;
            if (p.y < 0.02f || p.x < 0.01f || p.x > 0.99f) resetParticle(p, false);
            float tw = 0.55f + 0.45f * (float) Math.sin(t * 3.8f + p.phase);
            particlePaint.setColor(Color.argb((int) (p.alpha * tw * 225), 212, 115, 255));
            canvas.drawCircle(p.x * w, p.y * h, p.r, particlePaint);
        }

        // Outer crystalline translucent violet bezel
        fillPaint.setShader(new LinearGradient(0, h * 0.08f, w, h * 0.90f,
                new int[]{Color.argb(225, 92, 20, 175), Color.argb(235, 18, 6, 40), Color.argb(225, 112, 24, 195)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(outerPath, fillPaint);

        // Deep liquid-glass inner core
        fillPaint.setShader(new LinearGradient(0, h * 0.12f, 0, h * 0.86f,
                Color.argb(242, 16, 5, 34), Color.argb(246, 7, 2, 16), Shader.TileMode.CLAMP));
        canvas.drawPath(innerPath, fillPaint);

        int save = canvas.save();
        canvas.clipPath(innerPath);

        // Top chamber + subtle crystalline diagonal facet inside header
        fillPaint.setShader(new LinearGradient(0, h * 0.14f, 0, h * 0.47f,
                Color.argb(190, 26, 8, 54), Color.argb(220, 9, 3, 20), Shader.TileMode.CLAMP));
        canvas.drawPath(topChamberPath, fillPaint);
        strokePaint.setColor(Color.argb(130, 185, 90, 255));
        strokePaint.setStrokeWidth(Math.max(1.1f, h * 0.010f));
        canvas.drawPath(topChamberPath, strokePaint);

        // Close (X) chamber
        fillPaint.setShader(new LinearGradient(w * 0.85f, h * 0.15f, w * 0.95f, h * 0.46f,
                Color.argb(185, 45, 12, 85), Color.argb(215, 14, 4, 28), Shader.TileMode.CLAMP));
        canvas.drawPath(closeChamberPath, fillPaint);
        canvas.drawPath(closeChamberPath, strokePaint);

        // Signal chamber
        canvas.drawPath(signalChamberPath, fillPaint);
        canvas.drawPath(signalChamberPath, strokePaint);

        // 2. 3D Faceted Crown + Subtle Purple Energy Glow & Pulse
        float crownPulse = 0.55f + 0.45f * (float) Math.sin(t * 2.5f);
        drawRadialGlow(canvas, w * 0.260f, h * 0.312f, h * (0.25f + 0.04f * crownPulse),
                Color.argb((int) (145 * crownPulse), 210, 60, 255));
        fillPaint.setShader(null);
        fillPaint.setColor(Color.parseColor("#4D1288"));
        canvas.drawPath(crownBackPath, fillPaint);
        fillPaint.setShader(new LinearGradient(0, h * 0.16f, 0, h * 0.42f,
                new int[]{Color.WHITE, Color.parseColor("#FF72FF"), Color.parseColor("#B51CFF")},
                new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(crownFrontPath, fillPaint);
        fillPaint.setShader(null);
        fillPaint.setColor(Color.parseColor("#E055FF"));
        canvas.drawPath(crownBasePath, fillPaint);
        fillPaint.setColor(Color.parseColor("#18062E"));
        canvas.drawPath(crownDiamondPath, fillPaint);

        // Thin vertical silver divider next to Crown
        strokePaint.setColor(Color.argb(145, 225, 200, 255));
        strokePaint.setStrokeWidth(Math.max(1.2f, h * 0.009f));
        canvas.drawLine(w * 0.328f, h * 0.21f, w * 0.328f, h * 0.42f, strokePaint);

        // 3. 'GAME TURBO ///' Typography + Elegant Light Sweep
        textPaint.setTextSize(h * 0.215f);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC));
        float textY = h * 0.388f;

        textPaint.setShader(new LinearGradient(0, h * 0.19f, 0, h * 0.40f,
                Color.WHITE, Color.parseColor("#D8C8FF"), Shader.TileMode.CLAMP));
        canvas.drawText("GAME", w * 0.348f, textY, textPaint);

        textPaint.setShader(new LinearGradient(0, h * 0.19f, 0, h * 0.40f,
                Color.parseColor("#FF9EFF"), Color.parseColor("#C828FF"), Shader.TileMode.CLAMP));
        canvas.drawText("TURBO", w * 0.502f, textY, textPaint);

        // 3 slanted neon slashes ///
        fillPaint.setShader(new LinearGradient(0, h * 0.20f, 0, h * 0.41f,
                Color.parseColor("#E66BFF"), Color.parseColor("#9900FF"), Shader.TileMode.CLAMP));
        for (int s = 0; s < 3; s++) {
            float sx = w * (0.680f + s * 0.025f);
            Path sl = new Path();
            sl.moveTo(sx + w * 0.011f, h * 0.215f);
            sl.lineTo(sx + w * 0.023f, h * 0.215f);
            sl.lineTo(sx + w * 0.012f, h * 0.400f);
            sl.lineTo(sx, h * 0.400f);
            sl.close();
            canvas.drawPath(sl, fillPaint);
        }

        // Logo Light Sweep
        float logoCycle = (t % 3.2f) / 3.2f;
        if (logoCycle < 0.62f) {
            float lx = w * (0.33f + (logoCycle / 0.62f) * 0.45f);
            fillPaint.setShader(new LinearGradient(lx - w * 0.055f, h * 0.18f, lx + w * 0.055f, h * 0.42f,
                    new int[]{Color.TRANSPARENT, Color.argb(135, 255, 255, 255), Color.TRANSPARENT},
                    null, Shader.TileMode.CLAMP));
            canvas.drawRect(w * 0.34f, h * 0.19f, w * 0.77f, h * 0.43f, fillPaint);
        }

        // 8. Close Button (X) with Interactive Touch Glow
        float closeX = w * 0.905f, closeY = h * 0.305f, xr = h * 0.088f;
        if (isCloseTouched) {
            drawRadialGlow(canvas, closeX, closeY, h * 0.24f, Color.argb(215, 240, 155, 255));
        }
        strokePaint.setColor(isCloseTouched ? Color.WHITE : Color.parseColor("#F5E6FF"));
        strokePaint.setStrokeWidth(Math.max(2.4f, h * 0.024f));
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(closeX - xr, closeY - xr, closeX + xr, closeY + xr, strokePaint);
        canvas.drawLine(closeX + xr, closeY - xr, closeX - xr, closeY + xr, strokePaint);

        // 4. FPS / CPU / GPU Glass Capsules with Soft Staggered Glowing Pulses (NO numbers!)
        String[] labels = {"FPS", "CPU", "GPU"};
        float[] capLeft = {w * 0.110f, w * 0.334f, w * 0.558f};
        float capW = w * 0.214f;
        float capTop = h * 0.518f, capBot = h * 0.822f;
        float capRad = (capBot - capTop) * 0.5f;

        textPaint.setShader(null);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(h * 0.155f);
        textPaint.setColor(Color.parseColor("#F7F0FF"));

        for (int i = 0; i < 3; i++) {
            rectF.set(capLeft[i], capTop, capLeft[i] + capW, capBot);
            fillPaint.setShader(new LinearGradient(capLeft[i], capTop, capLeft[i] + capW, capBot,
                    Color.argb(165, 36, 10, 68), Color.argb(195, 11, 3, 24), Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rectF, capRad, capRad, fillPaint);

            strokePaint.setColor(Color.argb(165, 196, 105, 255));
            strokePaint.setStrokeWidth(Math.max(1.2f, h * 0.011f));
            canvas.drawRoundRect(rectF, capRad, capRad, strokePaint);

            // Soft glowing magenta dot
            float pulse = 0.42f + 0.58f * (float) Math.sin(t * 3.0f - i * 1.1f);
            float dotX = capLeft[i] + capW * 0.17f;
            float dotY = (capTop + capBot) * 0.5f;
            drawRadialGlow(canvas, dotX, dotY, h * (0.095f + 0.025f * pulse),
                    Color.argb((int) (175 * pulse), 225, 50, 255));
            dotPaint.setColor(Color.argb((int) (185 + 70 * pulse), 218, 25, 255));
            canvas.drawCircle(dotX, dotY, h * 0.048f, dotPaint);

            canvas.drawText(labels[i], capLeft[i] + capW * 0.30f, dotY + h * 0.056f, textPaint);
        }

        // Thin vertical divider before Signal Chamber
        strokePaint.setColor(Color.argb(140, 215, 175, 255));
        strokePaint.setStrokeWidth(Math.max(1.1f, h * 0.009f));
        canvas.drawLine(w * 0.790f, h * 0.54f, w * 0.790f, h * 0.80f, strokePaint);

        // 5. Signal Bars Sequential Equalizer Animation
        float eqPhase = (t * 2.5f) % 3.0f;
        float baseBarX = w * 0.838f;
        float barW = w * 0.014f;
        float barGap = w * 0.021f;
        float barBot = h * 0.775f;
        float[] baseHeights = {h * 0.095f, h * 0.155f, h * 0.220f};
        for (int i = 0; i < 3; i++) {
            float dist = Math.abs(eqPhase - i);
            float boost = Math.max(0f, 1f - dist);
            float bh = baseHeights[i] * (0.86f + 0.24f * boost);
            float bx = baseBarX + i * barGap;
            if (boost > 0.1f) {
                drawRadialGlow(canvas, bx + barW * 0.5f, barBot - bh * 0.5f, h * 0.11f,
                        Color.argb((int) (155 * boost), 235, 100, 255));
            }
            fillPaint.setShader(new LinearGradient(0, barBot - bh, 0, barBot,
                    Color.parseColor("#FF80FF"), Color.parseColor("#A61CFF"), Shader.TileMode.CLAMP));
            rectF.set(bx, barBot - bh, bx + barW, barBot);
            canvas.drawRoundRect(rectF, barW * 0.5f, barW * 0.5f, fillPaint);
        }

        // 6. Subtle Liquid Glass Reflective Light Pass
        float gPos = ((t % 4.6f) / 4.6f) * 1.8f - 0.4f;
        float gx = gPos * w;
        fillPaint.setShader(new LinearGradient(gx - w * 0.16f, 0, gx + w * 0.16f, h,
                new int[]{Color.TRANSPARENT, Color.argb(46, 255, 242, 255), Color.argb(22, 195, 80, 255), Color.TRANSPARENT},
                new float[]{0f, 0.46f, 0.58f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, fillPaint);

        canvas.restoreToCount(save);

        // Crisp crystalline purple-white outer neon rim
        strokePaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.parseColor("#F5E4FF"), Color.parseColor("#B829FF"), Color.parseColor("#6E00FF"), Color.parseColor("#F5E4FF")},
                null, Shader.TileMode.CLAMP));
        strokePaint.setStrokeWidth(Math.max(2.4f, h * 0.022f));
        canvas.drawPath(outerPath, strokePaint);
        strokePaint.setShader(null);

        // 1. Traveling Neon Border Energy Comets + 4-Point Lens Flare Sparkles!
        float len = pathMeasure.getLength();
        if (len > 0) {
            float segLen = len * 0.15f;
            float d1 = ((t * 0.27f) % 1.0f) * len;
            drawWrappedSegment(canvas, d1, segLen, len, cometGlowPaint);
            drawWrappedSegment(canvas, d1 + segLen * 0.25f, segLen * 0.48f, len, cometCorePaint);
            if (pathMeasure.getPosTan((d1 + segLen * 0.5f) % len, posArr, null)) {
                drawStarFlare(canvas, posArr[0], posArr[1], h * 0.09f);
            }

            float d2 = (d1 + len * 0.5f) % len;
            drawWrappedSegment(canvas, d2, segLen * 0.85f, len, cometGlowPaint);
            drawWrappedSegment(canvas, d2 + segLen * 0.2f, segLen * 0.40f, len, cometCorePaint);
            if (pathMeasure.getPosTan((d2 + segLen * 0.4f) % len, posArr, null)) {
                drawStarFlare(canvas, posArr[0], posArr[1], h * 0.075f);
            }
        }

        postInvalidateOnAnimation();
    }

    private void drawStarFlare(Canvas c, float cx, float cy, float r) {
        drawRadialGlow(c, cx, cy, r * 1.4f, Color.argb(180, 235, 160, 255));
        strokePaint.setColor(Color.WHITE);
        strokePaint.setStrokeWidth(Math.max(1.5f, r * 0.16f));
        c.drawLine(cx - r, cy, cx + r, cy, strokePaint);
        c.drawLine(cx, cy - r, cx, cy + r, strokePaint);
    }

    private void drawWrappedSegment(Canvas c, float start, float segLen, float totalLen, Paint p) {
        segPath.reset();
        float s = start % totalLen;
        float e = s + segLen;
        if (e <= totalLen) pathMeasure.getSegment(s, e, segPath, true);
        else {
            pathMeasure.getSegment(s, totalLen, segPath, true);
            pathMeasure.getSegment(0, e - totalLen, segPath, true);
        }
        c.drawPath(segPath, p);
    }

    private void drawRadialGlow(Canvas c, float cx, float cy, float r, int color) {
        glowPaint.setShader(new RadialGradient(cx, cy, Math.max(4f, r),
                new int[]{color, Color.TRANSPARENT}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, glowPaint);
    }
}
