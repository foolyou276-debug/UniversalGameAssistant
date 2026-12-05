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
import android.widget.LinearLayout;

public class TelemetryRadarCardView extends LinearLayout {
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF oval = new RectF();
    private final Path clipPath = new Path();
    private float pulsePhase = 0f;

    public TelemetryRadarCardView(Context context) { super(context); init(); }
    public TelemetryRadarCardView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public TelemetryRadarCardView(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        setWillNotDraw(false);
        wavePaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.5f);
        borderPaint.setColor(Color.parseColor("#1EFFFFFF"));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float d = getResources().getDisplayMetrics().density;
        float r = 20f * d;
        rect.set(1f, 1f, w - 1f, h - 1f);

        bgPaint.setShader(new LinearGradient(0, 0, 0, h,
                Color.parseColor("#0E0F17"), Color.parseColor("#0A0B11"), Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, r, r, bgPaint);

        canvas.save();
        clipPath.reset();
        clipPath.addRoundRect(rect, r, r, Path.Direction.CW);
        canvas.clipPath(clipPath);

        float cx = w * 0.5f;
        float cy = h * 0.88f;
        float breathe = 0.85f + 0.15f * (float) Math.sin(pulsePhase);

        // Deep violet ambient glow rising under the avatar
        glowPaint.setShader(new RadialGradient(cx, h * 0.62f, w * 0.54f,
                new int[]{Color.argb((int)(105 * breathe), 130, 32, 235),
                          Color.argb((int)(45 * breathe), 92, 18, 178),
                          Color.TRANSPARENT},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(rect, glowPaint);

        // 4 Smooth Elliptical Concentric Purple Radar Waves (exact flagship look)
        float[] rxList = {w * 0.22f, w * 0.34f, w * 0.46f, w * 0.58f};
        float[] ryList = {h * 0.38f, h * 0.58f, h * 0.78f, h * 0.98f};
        int[] alphas = {115, 92, 68, 44};
        for (int i = 0; i < rxList.length; i++) {
            float rx = rxList[i] * (0.98f + 0.02f * breathe);
            float ry = ryList[i] * (0.98f + 0.02f * breathe);
            oval.set(cx - rx, cy - ry, cx + rx, cy + ry);
            wavePaint.setColor(Color.argb((int)(alphas[i] * breathe), 156, 48, 255));
            wavePaint.setStrokeWidth((7.5f - i * 1.1f) * d);
            canvas.drawOval(oval, wavePaint);
        }
        canvas.restore();

        canvas.drawRoundRect(rect, r, r, borderPaint);
        super.onDraw(canvas);

        pulsePhase += 0.05f;
        postInvalidateDelayed(50);
    }
}
