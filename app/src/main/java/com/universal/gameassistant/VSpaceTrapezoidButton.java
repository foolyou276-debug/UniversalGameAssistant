package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatButton;

public class VSpaceTrapezoidButton extends AppCompatButton {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public VSpaceTrapezoidButton(Context context) { super(context); init(); }
    public VSpaceTrapezoidButton(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public VSpaceTrapezoidButton(Context context, AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        setBackground(null);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setColor(Color.WHITE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float d = getResources().getDisplayMetrics().density;
        float bevel = 20f * d;

        path.reset();
        path.moveTo(bevel, 2f * d);
        path.lineTo(w - bevel, 2f * d);
        path.lineTo(w - 2f * d, h);
        path.lineTo(2f * d, h);
        path.close();

        fillPaint.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{Color.parseColor("#FAE8FF"), Color.parseColor("#E879F9"), Color.parseColor("#C026D3")},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(path, fillPaint);

        strokePaint.setStrokeWidth(2.2f * d);
        canvas.drawPath(path, strokePaint);

        super.onDraw(canvas);
    }
}
