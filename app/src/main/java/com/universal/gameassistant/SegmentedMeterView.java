package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

public class SegmentedMeterView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF segRect = new RectF();
    private int activeSegments = 3;

    public SegmentedMeterView(Context context) { super(context); }
    public SegmentedMeterView(Context context, AttributeSet attrs) { super(context, attrs); }
    public SegmentedMeterView(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); }

    public void setPercent(int percent) {
        int clamped = Math.max(0, Math.min(100, percent));
        int segs = clamped <= 15 ? 1 : (clamped <= 45 ? 2 : (clamped <= 75 ? 3 : 4));
        if (segs != activeSegments) {
            activeSegments = segs;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float d = getResources().getDisplayMetrics().density;
        float gap = 2.5f * d;
        float segH = (h - gap * 3f) / 4f;
        float rad = 3.8f * d;

        for (int i = 0; i < 4; i++) {
            int fromBottom = 3 - i;
            boolean lit = fromBottom < activeSegments;
            float top = i * (segH + gap);
            segRect.set(0f, top, w, top + segH);

            if (lit) {
                paint.setShader(new LinearGradient(0, top, w, top + segH,
                        Color.parseColor("#B54CFF"), Color.parseColor("#7E1CE8"), Shader.TileMode.CLAMP));
            } else {
                paint.setShader(null);
                paint.setColor(Color.parseColor("#282436"));
            }
            canvas.drawRoundRect(segRect, rad, rad, paint);
        }
    }
}
