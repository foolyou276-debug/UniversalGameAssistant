package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class HyperBoostGaugeView extends View {
    private final Paint domePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint domeRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint meniscusPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();
    private final RectF menRect = new RectF();

    private String topLabel = "Frame rate";
    private String valueText = "120";
    private String unitText = "fps";
    private float sweepPercent = 0.85f;
    private int accentColor = Color.parseColor("#FF2E55");

    public HyperBoostGaugeView(Context context) { super(context); init(); }
    public HyperBoostGaugeView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public HyperBoostGaugeView(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        domeRimPaint.setStyle(Paint.Style.STROKE);
        domeRimPaint.setColor(Color.parseColor("#88FFFFFF"));

        bgRingPaint.setStyle(Paint.Style.STROKE);
        bgRingPaint.setStrokeCap(Paint.Cap.ROUND);
        bgRingPaint.setColor(Color.parseColor("#38FFFFFF"));

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        tipPaint.setStyle(Paint.Style.FILL);
        tipPaint.setColor(Color.WHITE);

        labelPaint.setColor(Color.parseColor("#D8FFFFFF"));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(Color.WHITE);
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);
        valuePaint.setTextSkewX(-0.14f);

        unitPaint.setColor(Color.parseColor("#B8FFFFFF"));
        unitPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setGaugeData(String label, String val, String unit, float pct) {
        this.topLabel = label;
        this.valueText = val;
        this.unitText = unit;
        this.sweepPercent = Math.max(0.12f, Math.min(1f, pct));
        invalidate();
    }

    public void setAccentColor(int color) {
        if (this.accentColor != color) {
            this.accentColor = color;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        float size = Math.min(w, h);
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float domeR = size * 0.48f;

        // 3D Frosted Crystal Glass Dome Well
        domePaint.setShader(new RadialGradient(cx - domeR * 0.25f, cy - domeR * 0.3f, domeR * 1.35f,
                new int[]{Color.parseColor("#52FFFFFF"), Color.parseColor("#18FFFFFF"), Color.parseColor("#620A0C16")},
                new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, domeR, domePaint);

        domeRimPaint.setStrokeWidth(1.2f * d);
        canvas.drawCircle(cx, cy, domeR - 0.6f * d, domeRimPaint);

        // Curved Wet-Glass Top Specular Meniscus
        menRect.set(cx - domeR * 0.62f, cy - domeR * 0.88f, cx + domeR * 0.62f, cy - domeR * 0.36f);
        meniscusPaint.setShader(new LinearGradient(cx, menRect.top, cx, menRect.bottom,
                Color.parseColor("#88FFFFFF"), Color.TRANSPARENT, Shader.TileMode.CLAMP));
        canvas.drawOval(menRect, meniscusPaint);

        float r = domeR - 6.5f * d;
        float startDeg = 130f;
        float totalDeg = 280f;

        // Subtle Crystal Dial Micro-Ticks
        for (int i = 0; i <= 16; i++) {
            float frac = i / 16f;
            double ang = Math.toRadians(startDeg + totalDeg * frac);
            tickPaint.setColor(frac <= sweepPercent ? Color.parseColor("#CCFFFFFF") : Color.parseColor("#32FFFFFF"));
            tickPaint.setStrokeWidth((i % 4 == 0 ? 1.8f : 1f) * d);
            float rIn = r - 6f * d;
            float rOut = r - 3f * d;
            canvas.drawLine(
                    cx + (float) Math.cos(ang) * rIn, cy + (float) Math.sin(ang) * rIn,
                    cx + (float) Math.cos(ang) * rOut, cy + (float) Math.sin(ang) * rOut, tickPaint);
        }

        arcRect.set(cx - r, cy - r, cx + r, cy + r);
        bgRingPaint.setStrokeWidth(3.4f * d);
        canvas.drawArc(arcRect, startDeg, totalDeg, false, bgRingPaint);

        // Tapered Comet-Tail Glowing Liquid Arc
        int steps = 28;
        float activeDeg = totalDeg * sweepPercent;
        int cr = Color.red(accentColor), cg = Color.green(accentColor), cb = Color.blue(accentColor);
        for (int i = 0; i < steps; i++) {
            float f0 = i / (float) steps;
            float f1 = (i + 1) / (float) steps;
            arcPaint.setColor(Color.argb((int) (45 + 210 * f1), cr, cg, cb));
            arcPaint.setStrokeWidth((1.8f + 3.4f * f1) * d);
            canvas.drawArc(arcRect, startDeg + activeDeg * f0, (activeDeg / steps) + 1.5f, false, arcPaint);
        }

        // Bright White Crystal Specular Orb at Leading Tip
        double tipRad = Math.toRadians(startDeg + activeDeg);
        float tx = cx + (float) Math.cos(tipRad) * r;
        float ty = cy + (float) Math.sin(tipRad) * r;
        canvas.drawCircle(tx, ty, 3f * d, tipPaint);

        // Crisp Typography inside Crystal Dome
        labelPaint.setTextSize(7.6f * d);
        valuePaint.setTextSize(17.5f * d);
        unitPaint.setTextSize(7.6f * d);
        canvas.drawText(topLabel, cx, cy - 10.5f * d, labelPaint);
        canvas.drawText(valueText, cx, cy + 7f * d, valuePaint);
        canvas.drawText(unitText, cx, cy + 17.5f * d, unitPaint);
    }
}
