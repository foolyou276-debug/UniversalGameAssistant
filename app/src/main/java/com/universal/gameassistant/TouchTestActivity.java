package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import java.util.HashMap;
import java.util.Map;

public class TouchTestActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(new TouchCanvasView(this));
    }

    static class TouchCanvasView extends View {
        private final Paint bgPaint = new Paint();
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final Map<Integer, float[]> pointers = new HashMap<>();
        private int eventCount = 0;
        private long windowStart = 0;
        private int currentHz = 0;
        private int peakHz = 0;
        private int maxFingers = 0;

        TouchCanvasView(Context ctx) {
            super(ctx);
            bgPaint.setColor(Color.parseColor("#0B0D12"));
            textPaint.setColor(Color.parseColor("#00E5FF"));
            textPaint.setTextSize(54f);
            textPaint.setFakeBoldText(true);
            subPaint.setColor(Color.parseColor("#D0D8E8"));
            subPaint.setTextSize(34f);
            circlePaint.setColor(Color.parseColor("#00E676"));
            circlePaint.setStyle(Paint.Style.STROKE);
            circlePaint.setStrokeWidth(7f);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            long now = System.currentTimeMillis();
            if (windowStart == 0) windowStart = now;
            eventCount += Math.max(1, e.getHistorySize() + 1);
            if (now - windowStart >= 500) {
                currentHz = (int) ((eventCount * 1000L) / Math.max(1, now - windowStart));
                if (currentHz > peakHz) peakHz = currentHz;
                eventCount = 0;
                windowStart = now;
            }

            pointers.clear();
            int action = e.getActionMasked();
            if (action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL) {
                int count = e.getPointerCount();
                if (count > maxFingers) maxFingers = count;
                for (int i = 0; i < count; i++) {
                    pointers.put(e.getPointerId(i), new float[]{e.getX(i), e.getY(i)});
                }
            }
            invalidate();
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawRect(0, 0, getWidth(), getHeight(), bgPaint);
            c.drawText("TOUCH POLLING RATE TESTER", 48f, 110f, textPaint);
            c.drawText("Swipe rapidly with 1 or more fingers!", 48f, 165f, subPaint);
            c.drawText("Live Rate: " + currentHz + " Hz   |   Peak: " + peakHz + " Hz", 48f, 240f, textPaint);
            c.drawText("Active Fingers: " + pointers.size() + "   |   Max Multi-Touch: " + maxFingers, 48f, 300f, subPaint);

            for (Map.Entry<Integer, float[]> entry : pointers.entrySet()) {
                float[] xy = entry.getValue();
                c.drawCircle(xy[0], xy[1], 75f, circlePaint);
                c.drawText("#" + (entry.getKey() + 1), xy[0] - 20f, xy[1] - 90f, subPaint);
            }
        }
    }
}
