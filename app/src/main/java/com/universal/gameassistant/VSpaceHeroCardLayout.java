package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.widget.FrameLayout;

public class VSpaceHeroCardLayout extends FrameLayout {
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bracketPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Matrix rotMatrix = new Matrix();
    private SweepGradient sweep;
    private float angle = 0f;

    public VSpaceHeroCardLayout(Context context) { super(context); init(); }
    public VSpaceHeroCardLayout(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public VSpaceHeroCardLayout(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        setWillNotDraw(false);
        borderPaint.setStyle(Paint.Style.STROKE);
        innerRimPaint.setStyle(Paint.Style.STROKE);
        innerRimPaint.setColor(Color.parseColor("#38FFFFFF"));
        bracketPaint.setStyle(Paint.Style.STROKE);
        bracketPaint.setColor(Color.WHITE);
        bracketPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            sweep = new SweepGradient(w * 0.5f, h * 0.5f,
                    new int[]{
                            Color.parseColor("#FF1744"),
                            Color.parseColor("#D946EF"),
                            Color.WHITE,
                            Color.parseColor("#9333EA"),
                            Color.parseColor("#FF1744")
                    }, null);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        float r = 22f * d;

        rect.set(2.5f * d, 2.5f * d, w - 2.5f * d, h - 2.5f * d);
        bgPaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.parseColor("#EA261044"), Color.parseColor("#F0130A24"), Color.parseColor("#F40C0716")},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, r, r, bgPaint);

        // Animated Running Neon Conic Outline
        if (sweep != null) {
            rotMatrix.setRotate(angle, w * 0.5f, h * 0.5f);
            sweep.setLocalMatrix(rotMatrix);
            borderPaint.setShader(sweep);
            borderPaint.setStrokeWidth(2.4f * d);
            canvas.drawRoundRect(rect, r, r, borderPaint);
        }

        // Crisp subtle inner rim
        RectF inner = new RectF(5f * d, 5f * d, w - 5f * d, h - 5f * d);
        innerRimPaint.setStrokeWidth(1f * d);
        canvas.drawRoundRect(inner, r - 2f * d, r - 2f * d, innerRimPaint);

        // 4 Sharp White Corner Brackets
        float pad = 10f * d;
        float bl = 14f * d;
        bracketPaint.setStrokeWidth(2.2f * d);
        canvas.drawLine(pad, pad + bl, pad, pad, bracketPaint);
        canvas.drawLine(pad, pad, pad + bl, pad, bracketPaint);
        canvas.drawLine(w - pad - bl, pad, w - pad, pad, bracketPaint);
        canvas.drawLine(w - pad, pad, w - pad, pad + bl, bracketPaint);
        canvas.drawLine(pad, h - pad - bl, pad, h - pad, bracketPaint);
        canvas.drawLine(pad, h - pad, pad + bl, h - pad, bracketPaint);
        canvas.drawLine(w - pad - bl, h - pad, w - pad, h - pad, bracketPaint);
        canvas.drawLine(w - pad, h - pad, w - pad, h - pad - bl, bracketPaint);

        super.onDraw(canvas);
        angle = (angle + 2.5f) % 360f;
        postInvalidateDelayed(40);
    }
}
