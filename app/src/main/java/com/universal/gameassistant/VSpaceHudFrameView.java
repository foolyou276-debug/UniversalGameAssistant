package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class VSpaceHudFrameView extends View {
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint notchFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint notchStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint xPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dustPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path framePath = new Path();
    private final Path notchPath = new Path();
    private final float[] dustX = new float[28];
    private final float[] dustY = new float[28];
    private final float[] dustS = new float[28];
    private boolean dustInit = false;
    private float phase = 0f;

    public VSpaceHudFrameView(Context context) { super(context); init(); }
    public VSpaceHudFrameView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public VSpaceHudFrameView(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setColor(Color.parseColor("#1BE879F9"));
        gridPaint.setStrokeWidth(1.5f);

        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setColor(Color.parseColor("#99E879F9"));

        cornerPaint.setStyle(Paint.Style.STROKE);
        cornerPaint.setStrokeCap(Paint.Cap.ROUND);

        notchFillPaint.setStyle(Paint.Style.FILL);
        notchFillPaint.setColor(Color.parseColor("#E60E091A"));

        notchStrokePaint.setStyle(Paint.Style.STROKE);
        notchStrokePaint.setColor(Color.parseColor("#FFE879F9"));

        xPaint.setStyle(Paint.Style.STROKE);
        xPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;

        if (!dustInit) {
            for (int i = 0; i < dustX.length; i++) {
                dustX[i] = (float) Math.random() * w;
                dustY[i] = (float) Math.random() * h;
                dustS[i] = (0.4f + (float) Math.random() * 0.9f) * d;
            }
            dustInit = true;
        }

        // Deep cosmic obsidian base + reactive violet radial glow
        canvas.drawColor(Color.parseColor("#090612"));
        bgPaint.setShader(new RadialGradient(w * 0.5f, h * 0.48f, w * 0.48f,
                new int[]{Color.parseColor("#4AD946EF"), Color.parseColor("#2A381460"), Color.TRANSPARENT},
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, bgPaint);

        // Subtle perspective cyber floor grid
        float horizonY = h * 0.64f;
        for (int i = -7; i <= 7; i++) {
            canvas.drawLine(w * 0.5f + i * w * 0.04f, horizonY, w * 0.5f + i * w * 0.15f, h, gridPaint);
        }
        for (int j = 0; j < 4; j++) {
            float frac = ((j * 0.25f) + (phase * 0.03f)) % 1f;
            float gy = horizonY + frac * (h - horizonY);
            canvas.drawLine(0, gy, w, gy, gridPaint);
        }

        // Floating magenta plasma embers
        dustPaint.setColor(Color.parseColor("#66E879F9"));
        for (int i = 0; i < dustX.length; i++) {
            dustY[i] -= dustS[i] * 0.55f;
            if (dustY[i] < 0) {
                dustY[i] = h;
                dustX[i] = (float) Math.random() * w;
            }
            canvas.drawCircle(dustX[i], dustY[i], 1.6f * d, dustPaint);
        }

        // Full-Screen Chamfered Cyber Perimeter Outline
        float m = 7f * d;
        float ch = 15f * d;
        float notchHalfTop = Math.min(w * 0.22f, 190f * d);
        float notchHalfBot = Math.min(w * 0.17f, 146f * d);
        float notchH = 34f * d;

        framePaint.setStrokeWidth(1.4f * d);
        framePath.reset();
        framePath.moveTo(m + ch, m);
        framePath.lineTo(w * 0.5f - notchHalfTop, m);
        framePath.moveTo(w * 0.5f + notchHalfTop, m);
        framePath.lineTo(w - m - ch, m);
        framePath.lineTo(w - m, m + ch);
        framePath.lineTo(w - m, h - m - ch);
        framePath.lineTo(w - m - ch, h - m);
        framePath.lineTo(m + ch, h - m);
        framePath.lineTo(m, h - m - ch);
        framePath.lineTo(m, m + ch);
        framePath.close();
        canvas.drawPath(framePath, framePaint);

        // Bright Corner Neon Brackets
        float cLen = 32f * d;
        cornerPaint.setStrokeWidth(2.6f * d);
        cornerPaint.setColor(Color.WHITE);
        canvas.drawLine(m, m + cLen, m, m + ch, cornerPaint);
        canvas.drawLine(m, m + ch, m + ch, m, cornerPaint);
        canvas.drawLine(m + ch, m, m + cLen, m, cornerPaint);

        canvas.drawLine(w - m - cLen, m, w - m - ch, m, cornerPaint);
        canvas.drawLine(w - m - ch, m, w - m, m + ch, cornerPaint);
        canvas.drawLine(w - m, m + ch, w - m, m + cLen, cornerPaint);

        cornerPaint.setColor(Color.parseColor("#E879F9"));
        canvas.drawLine(m, h - m - cLen, m, h - m - ch, cornerPaint);
        canvas.drawLine(m, h - m - ch, m + ch, h - m, cornerPaint);
        canvas.drawLine(m + ch, h - m, m + cLen, h - m, cornerPaint);

        canvas.drawLine(w - m - cLen, h - m, w - m - ch, h - m, cornerPaint);
        canvas.drawLine(w - m - ch, h - m, w - m, h - m - ch, cornerPaint);
        canvas.drawLine(w - m, h - m - ch, w - m, h - m - cLen, cornerPaint);

        // Top-Center Outlined Trapezoid Notch
        notchPath.reset();
        notchPath.moveTo(w * 0.5f - notchHalfTop, 0f);
        notchPath.lineTo(w * 0.5f - notchHalfBot, notchH);
        notchPath.lineTo(w * 0.5f + notchHalfBot, notchH);
        notchPath.lineTo(w * 0.5f + notchHalfTop, 0f);
        notchPath.close();
        canvas.drawPath(notchPath, notchFillPaint);

        notchStrokePaint.setStrokeWidth(2f * d);
        canvas.drawPath(notchPath, notchStrokePaint);

        // Pulsing Center X Emblem
        float pulse = 0.78f + 0.22f * (float) Math.sin(phase * 1.4f);
        xPaint.setColor(Color.argb((int)(255 * pulse), 255, 255, 255));
        xPaint.setStrokeWidth(3f * d);
        float cx = w * 0.5f;
        float cy = notchH * 0.52f;
        float xw = 16f * d;
        float xh = 7.5f * d;
        canvas.drawLine(cx - xw, cy - xh, cx + xw, cy + xh, xPaint);
        canvas.drawLine(cx + xw, cy - xh, cx - xw, cy + xh, xPaint);

        phase += 0.06f;
        postInvalidateDelayed(45);
    }
}
