package com.pcwatch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/**
 * 品牌标识：圆角徽章 + 「hwdp」字母（薄荷→天蓝→珊瑚渐变）。
 * progress 0→1 做入场：徽章描边扫过、字母上浮淡入。
 */
public class LogoView extends View {

    private static final int BADGE = Color.parseColor("#0A1216");
    private static final int MINT = Color.parseColor("#5EEAD4");
    private static final int SKY = Color.parseColor("#38BDF8");
    private static final int CORAL = Color.parseColor("#FB7185");

    private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress = 1f;
    private boolean showBadge = true;

    public LogoView(Context c) { this(c, null); }

    public LogoView(Context c, AttributeSet a) {
        super(c, a);
        badgePaint.setStyle(Paint.Style.FILL);
        badgePaint.setColor(BADGE);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(1.6f));

        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setLetterSpacing(-0.06f);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setProgress(float p) { progress = Math.max(0f, Math.min(1f, p)); invalidate(); }
    public void setShowBadge(boolean v) { showBadge = v; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float size = Math.min(w, h);
        float cx = w / 2f, cy = h / 2f;

        if (showBadge) {
            float inset = size * 0.02f;
            RectF box = new RectF(inset, inset, w - inset, h - inset);
            float r = size * 0.27f * (0.9f + 0.1f * progress);
            canvas.drawRoundRect(box, r, r, badgePaint);

            ringPaint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{MINT, SKY, CORAL}, new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
            ringPaint.setAlpha((int) (235 * progress));
            float o = size * 0.055f;
            RectF ring = new RectF(o, o, w - o, h - o);
            canvas.drawRoundRect(ring, size * 0.24f, size * 0.24f, ringPaint);
        }

        textPaint.setTextSize(size * 0.40f);
        textPaint.setShader(new LinearGradient(0, 0, w, 0,
                new int[]{MINT, SKY, CORAL}, new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        textPaint.setAlpha((int) (255 * progress));

        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) / 2f + size * 0.045f * (1f - progress);
        canvas.drawText("hwdp", cx, baseline, textPaint);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
}
