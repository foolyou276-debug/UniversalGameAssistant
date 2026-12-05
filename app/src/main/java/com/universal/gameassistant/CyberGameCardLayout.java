package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.widget.LinearLayout;

/**
 * 100% Pure-Code Recreation of 25282.png (Royal Spiked Purple/White/Crimson Mecha Game Card Frame).
 * Zero PNG bitmaps. Features top Crown crest, bottom winged diamond gem, glowing crimson LED edge vents,
 * metallic silver-white armor bevels, and frosted translucent glass core.
 */
public class CyberGameCardLayout extends LinearLayout {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint redPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path outerPath = new Path();
    private final Path innerPath = new Path();
    private final Path topCrown = new Path();
    private final Path botDiamond = new Path();
    private final Path botWingL = new Path();
    private final Path botWingR = new Path();
    private float lastW = 0, lastH = 0;

    public CyberGameCardLayout(Context context) {
        super(context);
        init();
    }

    public CyberGameCardLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setWillNotDraw(false);
        strokePaint.setStyle(Paint.Style.STROKE);
        redPaint.setStyle(Paint.Style.STROKE);
        redPaint.setStrokeCap(Paint.Cap.ROUND);
        redPaint.setColor(Color.parseColor("#FF1744"));
    }

    private void buildGeometry(float w, float h) {
        lastW = w; lastH = h;
        float p = 4f;
        float cut = Math.min(18f, h * 0.20f);
        float cx = w * 0.5f;

        // Spiked cyberpunk mecha outer frame matching 25282.png
        outerPath.reset();
        outerPath.moveTo(p + cut, p + 4f);
        outerPath.lineTo(w - p - cut, p + 4f);
        outerPath.lineTo(w - p, p + cut + 2f);
        outerPath.lineTo(w - p, h - p - cut - 2f);
        outerPath.lineTo(w - p - cut, h - p - 4f);
        outerPath.lineTo(p + cut, h - p - 4f);
        outerPath.lineTo(p, h - p - cut - 2f);
        outerPath.lineTo(p, p + cut + 2f);
        outerPath.close();

        float ins = 6f;
        innerPath.reset();
        innerPath.moveTo(p + cut + 2f, p + 4f + ins);
        innerPath.lineTo(w - p - cut - 2f, p + 4f + ins);
        innerPath.lineTo(w - p - ins, p + cut + 4f);
        innerPath.lineTo(w - p - ins, h - p - cut - 4f);
        innerPath.lineTo(w - p - cut - 2f, h - p - 4f - ins);
        innerPath.lineTo(p + cut + 2f, h - p - 4f - ins);
        innerPath.lineTo(p + ins, h - p - cut - 4f);
        innerPath.lineTo(p + ins, p + cut + 4f);
        innerPath.close();

        // Top-Center Spiky Royal Crown Emblem
        topCrown.reset();
        topCrown.moveTo(cx - 24f, p + 12f);
        topCrown.lineTo(cx - 32f, p + 2f);
        topCrown.lineTo(cx - 12f, p + 7f);
        topCrown.lineTo(cx, p - 2f);
        topCrown.lineTo(cx + 12f, p + 7f);
        topCrown.lineTo(cx + 32f, p + 2f);
        topCrown.lineTo(cx + 24f, p + 12f);
        topCrown.close();

        // Bottom-Center Winged Diamond Crystal Crest
        float by = h - p - 5f;
        botDiamond.reset();
        botDiamond.moveTo(cx, by - 10f);
        botDiamond.lineTo(cx + 9f, by);
        botDiamond.lineTo(cx, by + 9f);
        botDiamond.lineTo(cx - 9f, by);
        botDiamond.close();

        botWingL.reset();
        botWingL.moveTo(cx - 10f, by);
        botWingL.lineTo(cx - 30f, by - 6f);
        botWingL.lineTo(cx - 20f, by + 4f);
        botWingL.close();

        botWingR.reset();
        botWingR.moveTo(cx + 10f, by);
        botWingR.lineTo(cx + 30f, by - 6f);
        botWingR.lineTo(cx + 20f, by + 4f);
        botWingR.close();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) { super.onDraw(canvas); return; }
        if (w != lastW || h != lastH) buildGeometry(w, h);

        // Dark obsidian-violet metallic armor frame
        fillPaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.argb(220, 42, 10, 76), Color.argb(230, 14, 5, 28), Color.argb(220, 56, 12, 92)},
                null, Shader.TileMode.CLAMP));
        canvas.drawPath(outerPath, fillPaint);

        // Frosted translucent glass center
        fillPaint.setShader(new LinearGradient(0, 0, 0, h,
                Color.argb(195, 20, 7, 38), Color.argb(215, 10, 4, 20), Shader.TileMode.CLAMP));
        canvas.drawPath(innerPath, fillPaint);

        // Glowing Crimson Red LED Energy Vents (top-left, top-right, bottom-left, bottom-right, sides)
        redPaint.setStrokeWidth(3.0f);
        canvas.drawLine(w * 0.14f, 10f, w * 0.28f, 10f, redPaint);
        canvas.drawLine(w * 0.72f, 10f, w * 0.86f, 10f, redPaint);
        canvas.drawLine(w * 0.14f, h - 10f, w * 0.28f, h - 10f, redPaint);
        canvas.drawLine(w * 0.72f, h - 10f, w * 0.86f, h - 10f, redPaint);
        canvas.drawLine(8f, h * 0.36f, 8f, h * 0.64f, redPaint);
        canvas.drawLine(w - 8f, h * 0.36f, w - 8f, h * 0.64f, redPaint);

        // Crisp Neon Purple + Silver-White Outer Armor Rim
        strokePaint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.parseColor("#F5E6FF"), Color.parseColor("#B300FF"), Color.parseColor("#FFFFFF"), Color.parseColor("#B300FF")},
                null, Shader.TileMode.CLAMP));
        strokePaint.setStrokeWidth(2.6f);
        canvas.drawPath(outerPath, strokePaint);
        strokePaint.setShader(null);

        // Top Crown + Bottom Winged Diamond Crest
        fillPaint.setShader(new LinearGradient(0, 0, 0, 18f,
                Color.WHITE, Color.parseColor("#B300FF"), Shader.TileMode.CLAMP));
        canvas.drawPath(topCrown, fillPaint);

        fillPaint.setShader(new LinearGradient(0, h - 18f, 0, h,
                Color.WHITE, Color.parseColor("#C828FF"), Shader.TileMode.CLAMP));
        canvas.drawPath(botWingL, fillPaint);
        canvas.drawPath(botWingR, fillPaint);
        canvas.drawPath(botDiamond, fillPaint);

        super.onDraw(canvas);
    }
}
