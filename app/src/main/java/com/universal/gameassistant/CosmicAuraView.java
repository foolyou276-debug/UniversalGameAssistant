package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

public class CosmicAuraView extends View {

    private static class Spark {
        float x, y, vx, vy, size, alpha, rot, vrot;
        int color;
        boolean isDiamond;
    }

    private final Spark[] sparks = new Spark[34];
    private final Paint sparkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path diamondPath = new Path();
    private final Random rng = new Random();
    private float pulsePhase = 0f;
    private boolean initialized = false;

    private static final int[] PALETTE = {
            Color.parseColor("#B300FF"), // Neon Violet
            Color.parseColor("#FF1744"), // Crimson Red
            Color.parseColor("#E0B0FF"), // Soft Lavender
            Color.WHITE                  // Pure White
    };

    public CosmicAuraView(Context context) {
        super(context);
    }

    public CosmicAuraView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    private void initSparks(int w, int h) {
        for (int i = 0; i < sparks.length; i++) {
            sparks[i] = new Spark();
            resetSpark(sparks[i], w, h, true);
        }
        initialized = true;
    }

    private void resetSpark(Spark s, int w, int h, boolean randomY) {
        s.x = rng.nextFloat() * w;
        s.y = randomY ? rng.nextFloat() * h : h + rng.nextFloat() * 80f;
        s.vx = (rng.nextFloat() - 0.5f) * 1.4f;
        s.vy = -(1.2f + rng.nextFloat() * 2.6f);
        s.size = 3.5f + rng.nextFloat() * 9.5f;
        s.alpha = 0.35f + rng.nextFloat() * 0.65f;
        s.rot = rng.nextFloat() * 360f;
        s.vrot = (rng.nextFloat() - 0.5f) * 3.5f;
        s.color = PALETTE[rng.nextInt(PALETTE.length)];
        s.isDiamond = rng.nextInt(3) == 0;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (!initialized) initSparks(w, h);

        pulsePhase += 0.045f;
        float glowRadius = Math.min(w, h) * (0.48f + 0.06f * (float) Math.sin(pulsePhase));

        // Central cosmic violet-crimson radial aura matching the skull-ninja moon artwork
        RadialGradient rg = new RadialGradient(
                w * 0.5f, h * 0.45f, Math.max(10f, glowRadius),
                new int[]{Color.argb(95, 179, 0, 255), Color.argb(55, 255, 23, 68), Color.TRANSPARENT},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP);
        auraPaint.setShader(rg);
        canvas.drawCircle(w * 0.5f, h * 0.45f, glowRadius, auraPaint);

        // Drifting neon crystal shards & glowing sparks
        for (Spark s : sparks) {
            s.x += s.vx;
            s.y += s.vy;
            s.rot += s.vrot;
            if (s.y < -30f || s.x < -30f || s.x > w + 30f) {
                resetSpark(s, w, h, false);
            }

            sparkPaint.setColor(s.color);
            sparkPaint.setAlpha((int) (s.alpha * 220));
            if (s.isDiamond) {
                canvas.save();
                canvas.translate(s.x, s.y);
                canvas.rotate(s.rot);
                diamondPath.reset();
                diamondPath.moveTo(0, -s.size * 1.4f);
                diamondPath.lineTo(s.size * 0.7f, 0);
                diamondPath.lineTo(0, s.size * 1.4f);
                diamondPath.lineTo(-s.size * 0.7f, 0);
                diamondPath.close();
                canvas.drawPath(diamondPath, sparkPaint);
                canvas.restore();
            } else {
                canvas.drawCircle(s.x, s.y, s.size * 0.45f, sparkPaint);
            }
        }

        postInvalidateOnAnimation();
    }
}
