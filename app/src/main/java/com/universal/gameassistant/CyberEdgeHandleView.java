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
import android.view.View;

/**
 * 100% Pure-Code Recreation of the Crystalline Cyberpunk Floating Edge Handle (25274.png).
 * Zero PNG bitmaps. Auto-mirrors for Left or Right screen edge with 60 FPS animated neon chevrons & border glint.
 */
public class CyberEdgeHandleView extends View {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cometPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path bladePath = new Path();
    private final Path tabPath = new Path();
    private final Path segPath = new Path();
    private final PathMeasure pm = new PathMeasure();

    private final boolean isRightEdge;
    private final long startNs;
    private float lastW = 0, lastH = 0;

    public CyberEdgeHandleView(Context context, boolean isRightEdge) {
        super(context);
        this.isRightEdge = isRightEdge;
        this.startNs = System.nanoTime();
        setLayerType(LAYER_TYPE_HARDWARE, null);

        strokePaint.setStyle(Paint.Style.STROKE);
        cometPaint.setStyle(Paint.Style.STROKE);
        cometPaint.setStrokeCap(Paint.Cap.ROUND);
        cometPaint.setColor(Color.argb(235, 255, 235, 255));
    }

    private void buildPaths(float w, float h) {
        lastW = w;
        lastH = h;

        // Vertical tapered cyberpunk blade (designed for Left Edge, mirrored via canvas.scale if Right Edge)
        bladePath.reset();
        bladePath.moveTo(w * 0.04f, h * 0.02f);
        bladePath.lineTo(w * 0.56f, h * 0.11f);
        bladePath.lineTo(w * 0.56f, h * 0.30f);
        bladePath.lineTo(w * 0.42f, h * 0.36f);
        bladePath.lineTo(w * 0.42f, h * 0.64f);
        bladePath.lineTo(w * 0.56f, h * 0.70f);
        bladePath.lineTo(w * 0.56f, h * 0.89f);
        bladePath.lineTo(w * 0.04f, h * 0.98f);
        bladePath.close();

        // Protruding hexagonal center chevron tab
        tabPath.reset();
        tabPath.moveTo(w * 0.24f, h * 0.36f);
        tabPath.lineTo(w * 0.90f, h * 0.44f);
        tabPath.lineTo(w * 0.90f, h * 0.56f);
        tabPath.lineTo(w * 0.24f, h * 0.64f);
        tabPath.lineTo(w * 0.10f, h * 0.57f);
        tabPath.lineTo(w * 0.10f, h * 0.43f);
        tabPath.close();

        pm.setPath(bladePath, true);
        cometPaint.setStrokeWidth(Math.max(2f, w * 0.08f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (w != lastW || h != lastH) buildPaths(w, h);

        float t = (System.nanoTime() - startNs) / 1_000_000_000f;

        int save = canvas.save();
        if (isRightEdge) {
            canvas.scale(-1f, 1f, w * 0.5f, h * 0.5f);
        }

        // Main dark crystalline blade body
        fillPaint.setShader(new LinearGradient(0, 0, w * 0.6f, h,
                new int[]{Color.argb(235, 95, 25, 190), Color.argb(245, 14, 5, 30), Color.argb(235, 130, 30, 210)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(bladePath, fillPaint);

        // Glowing neon violet-white rim on blade
        strokePaint.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{Color.parseColor("#F5E0FF"), Color.parseColor("#B300FF"), Color.parseColor("#5D00FF"), Color.parseColor("#F5E0FF")},
                null, Shader.TileMode.CLAMP));
        strokePaint.setStrokeWidth(Math.max(1.8f, w * 0.065f));
        canvas.drawPath(bladePath, strokePaint);
        strokePaint.setShader(null);

        // Protruding hexagonal center crystal tab
        fillPaint.setShader(new LinearGradient(w * 0.1f, h * 0.36f, w * 0.9f, h * 0.64f,
                Color.argb(240, 48, 12, 92), Color.argb(245, 18, 5, 38), Shader.TileMode.CLAMP));
        canvas.drawPath(tabPath, fillPaint);

        strokePaint.setColor(Color.parseColor("#DF96FF"));
        strokePaint.setStrokeWidth(Math.max(1.6f, w * 0.06f));
        canvas.drawPath(tabPath, strokePaint);

        // Subtle pulsing purple glow behind chevrons
        float glowPulse = 0.55f + 0.45f * (float) Math.sin(t * 3.0f);
        glowPaint.setShader(new RadialGradient(w * 0.52f, h * 0.50f, w * 0.48f,
                new int[]{Color.argb((int) (135 * glowPulse), 210, 75, 255), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(w * 0.52f, h * 0.50f, w * 0.48f, glowPaint);

        // Sequential glowing double chevrons ">>"
        float cy = h * 0.50f;
        float ch = h * 0.042f;
        float cw = w * 0.16f;
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setStrokeWidth(Math.max(2.2f, w * 0.095f));

        for (int i = 0; i < 2; i++) {
            float wave = 0.45f + 0.55f * (float) Math.sin(t * 4.2f - i * 1.2f);
            float cx = w * (0.38f + i * 0.22f);
            strokePaint.setColor(Color.argb((int) (160 + 95 * wave), 255, 210, 255));
            Path chev = new Path();
            chev.moveTo(cx - cw * 0.5f, cy - ch);
            chev.lineTo(cx + cw * 0.5f, cy);
            chev.lineTo(cx - cw * 0.5f, cy + ch);
            canvas.drawPath(chev, strokePaint);
        }

        // Traveling neon glint along the blade perimeter
        float len = pm.getLength();
        if (len > 0) {
            float segLen = len * 0.14f;
            float s = ((t * 0.30f) % 1.0f) * len;
            segPath.reset();
            if (s + segLen <= len) pm.getSegment(s, s + segLen, segPath, true);
            else {
                pm.getSegment(s, len, segPath, true);
                pm.getSegment(0, (s + segLen) - len, segPath, true);
            }
            canvas.drawPath(segPath, cometPaint);
        }

        canvas.restoreToCount(save);
        postInvalidateOnAnimation();
    }
}
