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
import android.widget.FrameLayout;

/**
 * 100% Pure-Code Recreation of the Crystalline Purple/Blue Cyberpunk Sidebar Frame (25275.png).
 * Zero PNG bitmaps. Includes top 3D Crown notch, indented right-edge cyan-violet circuit bevel,
 * bottom-right '///' slashes, dark smoky liquid glass core, and seamless 60 FPS traveling border comet.
 */
public class CyberPanelFrameLayout extends FrameLayout {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path outerPath = new Path();
    private final Path innerPath = new Path();
    private final Path rightNotchAccent = new Path();
    private final Path crownFront = new Path();
    private final Path crownDiamond = new Path();
    private final Path segPath = new Path();
    private final PathMeasure pm = new PathMeasure();

    private final long startNs;
    private float lastW = 0, lastH = 0;

    public CyberPanelFrameLayout(Context context) {
        super(context);
        startNs = System.nanoTime();
        init();
    }

    public CyberPanelFrameLayout(Context context, AttributeSet attrs) {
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
        cometGlowPaint.setColor(Color.argb(185, 195, 65, 255));

        cometCorePaint.setStyle(Paint.Style.STROKE);
        cometCorePaint.setStrokeCap(Paint.Cap.ROUND);
        cometCorePaint.setColor(Color.argb(245, 255, 245, 255));
    }

    private void buildGeometry(float w, float h) {
        lastW = w;
        lastH = h;

        float pad = Math.max(4f, w * 0.015f);
        float topY = pad + 26f; // Room for top Crown peak

        // Exact chamfered silhouette matching 25275.png (top crown dip, indented right edge, bottom-right bevel)
        outerPath.reset();
        outerPath.moveTo(w * 0.14f, topY);
        outerPath.lineTo(w * 0.36f, topY);
        outerPath.lineTo(w * 0.41f, topY + 14f);
        outerPath.lineTo(w * 0.59f, topY + 14f);
        outerPath.lineTo(w * 0.64f, topY);
        outerPath.lineTo(w * 0.87f, topY);
        outerPath.lineTo(w - pad, topY + 26f);
        // Right side with cyberpunk indented notch
        outerPath.lineTo(w - pad, h * 0.30f);
        outerPath.lineTo(w - pad - 18f, h * 0.34f);
        outerPath.lineTo(w - pad - 18f, h * 0.45f);
        outerPath.lineTo(w - pad, h * 0.49f);
        outerPath.lineTo(w - pad, h - pad - 34f);
        outerPath.lineTo(w - pad - 34f, h - pad);
        // Bottom-right slash step
        outerPath.lineTo(w * 0.14f, h - pad);
        outerPath.lineTo(pad, h - pad - 30f);
        outerPath.lineTo(pad, topY + 34f);
        outerPath.close();
        pm.setPath(outerPath, true);

        // Inner dark smoky glass inset
        float ins = 8f;
        innerPath.reset();
        innerPath.moveTo(w * 0.15f, topY + ins);
        innerPath.lineTo(w * 0.35f, topY + ins);
        innerPath.lineTo(w * 0.40f, topY + 14f + ins);
        innerPath.lineTo(w * 0.60f, topY + 14f + ins);
        innerPath.lineTo(w * 0.65f, topY + ins);
        innerPath.lineTo(w * 0.86f, topY + ins);
        innerPath.lineTo(w - pad - ins, topY + 28f);
        innerPath.lineTo(w - pad - ins, h * 0.295f);
        innerPath.lineTo(w - pad - 18f - ins, h * 0.335f);
        innerPath.lineTo(w - pad - 18f - ins, h * 0.455f);
        innerPath.lineTo(w - pad - ins, h * 0.495f);
        innerPath.lineTo(w - pad - ins, h - pad - 36f);
        innerPath.lineTo(w - pad - 36f, h - pad - ins);
        innerPath.lineTo(w * 0.15f, h - pad - ins);
        innerPath.lineTo(pad + ins, h - pad - 32f);
        innerPath.lineTo(pad + ins, topY + 36f);
        innerPath.close();

        // Cyan-violet glowing accent inside right mechanical notch
        rightNotchAccent.reset();
        rightNotchAccent.moveTo(w - pad - 2f, h * 0.32f);
        rightNotchAccent.lineTo(w - pad - 12f, h * 0.35f);
        rightNotchAccent.lineTo(w - pad - 12f, h * 0.44f);
        rightNotchAccent.lineTo(w - pad - 2f, h * 0.47f);
        rightNotchAccent.close();

        // Top Center 3D Crown Emblem
        float cx = w * 0.50f, cy = topY + 2f, cw = 46f, ch = 26f;
        crownFront.reset();
        crownFront.moveTo(cx - cw * 0.44f, cy + ch * 0.42f);
        crownFront.lineTo(cx - cw * 0.60f, cy - ch * 0.32f);
        crownFront.lineTo(cx - cw * 0.22f, cy + ch * 0.04f);
        crownFront.lineTo(cx, cy - ch * 0.72f);
        crownFront.lineTo(cx + cw * 0.22f, cy + ch * 0.04f);
        crownFront.lineTo(cx + cw * 0.60f, cy - ch * 0.32f);
        crownFront.lineTo(cx + cw * 0.44f, cy + ch * 0.42f);
        crownFront.close();

        crownDiamond.reset();
        crownDiamond.moveTo(cx, cy - ch * 0.04f);
        crownDiamond.lineTo(cx + 5f, cy + ch * 0.16f);
        crownDiamond.lineTo(cx, cy + ch * 0.34f);
        crownDiamond.lineTo(cx - 5f, cy + ch * 0.16f);
        crownDiamond.close();

        cometGlowPaint.setStrokeWidth(7.5f);
        cometCorePaint.setStrokeWidth(2.6f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (w != lastW || h != lastH) buildGeometry(w, h);

        float t = (System.nanoTime() - startNs) / 1_000_000_000f;

        // Outer translucent violet-blue crystalline bezel
        fillPaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.argb(230, 88, 22, 185), Color.argb(238, 16, 7, 36), Color.argb(230, 120, 26, 205)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(outerPath, fillPaint);

        // Dark smoky frosted glass interior
        fillPaint.setShader(new LinearGradient(0, 0, 0, h,
                Color.argb(240, 20, 16, 28), Color.argb(245, 11, 9, 18), Shader.TileMode.CLAMP));
        canvas.drawPath(innerPath, fillPaint);

        // Right-edge glowing blue-cyan mechanical notch accent
        fillPaint.setShader(new LinearGradient(0, h * 0.32f, 0, h * 0.47f,
                Color.parseColor("#38B6FF"), Color.parseColor("#8A2BE2"), Shader.TileMode.CLAMP));
        canvas.drawPath(rightNotchAccent, fillPaint);

        // Bottom-right 3 slanted neon slashes ///
        float baseY = h - 13f;
        fillPaint.setShader(null);
        fillPaint.setColor(Color.parseColor("#E055FF"));
        for (int i = 0; i < 3; i++) {
            float sx = w * 0.56f + i * 16f;
            Path sl = new Path();
            sl.moveTo(sx + 6f, baseY - 8f);
            sl.lineTo(sx + 13f, baseY - 8f);
            sl.lineTo(sx + 7f, baseY + 3f);
            sl.lineTo(sx, baseY + 3f);
            sl.close();
            canvas.drawPath(sl, fillPaint);
        }

        // Sharp neon purple-white outer rim
        strokePaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.parseColor("#F5E6FF"), Color.parseColor("#B300FF"), Color.parseColor("#38B6FF"), Color.parseColor("#F5E6FF")},
                null, Shader.TileMode.CLAMP));
        strokePaint.setStrokeWidth(3.0f);
        canvas.drawPath(outerPath, strokePaint);
        strokePaint.setShader(null);

        // Traveling neon border energy comets
        float len = pm.getLength();
        if (len > 0) {
            float segLen = len * 0.12f;
            float d1 = ((t * 0.22f) % 1.0f) * len;
            drawWrapped(canvas, d1, segLen, len, cometGlowPaint);
            drawWrapped(canvas, d1 + segLen * 0.25f, segLen * 0.45f, len, cometCorePaint);

            float d2 = (d1 + len * 0.5f) % len;
            drawWrapped(canvas, d2, segLen * 0.85f, len, cometGlowPaint);
            drawWrapped(canvas, d2 + segLen * 0.2f, segLen * 0.4f, len, cometCorePaint);
        }

        // Top Center 3D Pulsing Crown
        float crownPulse = 0.55f + 0.45f * (float) Math.sin(t * 2.6f);
        glowPaint.setShader(new RadialGradient(w * 0.5f, 28f, 44f,
                new int[]{Color.argb((int) (135 * crownPulse), 205, 65, 255), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(w * 0.5f, 28f, 44f, glowPaint);

        fillPaint.setShader(new LinearGradient(0, 8f, 0, 40f,
                Color.WHITE, Color.parseColor("#C828FF"), Shader.TileMode.CLAMP));
        canvas.drawPath(crownFront, fillPaint);
        fillPaint.setShader(null);
        fillPaint.setColor(Color.parseColor("#18062E"));
        canvas.drawPath(crownDiamond, fillPaint);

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
