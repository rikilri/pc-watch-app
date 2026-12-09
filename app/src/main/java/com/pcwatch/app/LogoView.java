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
    private final Paint cnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint enPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress = 1f;
    private boolean showBadge = true;

    public LogoView(Context c) { this(c, null); }

    public LogoView(Context c, AttributeSet a) {
        super(c, a);
        badgePaint.setStyle(Paint.Style.FILL);
        badgePaint.setColor(BADGE);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(1.6f));

        cnPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        cnPaint.setTextAlign(Paint.Align.CENTER);
        enPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        enPaint.setTextAlign(Paint.Align.CENTER);
        enPaint.setLetterSpacing(0.22f);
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

        int[] colors = new int[]{MINT, SKY, CORAL};
        float[] stops = new float[]{0f, 0.55f, 1f};

        // 汉字艺术字「好物」
        cnPaint.setTextSize(size * 0.33f);
        cnPaint.setShader(new LinearGradient(cx - size * 0.3f, 0, cx + size * 0.3f, 0,
                colors, stops, Shader.TileMode.CLAMP));
        cnPaint.setAlpha((int) (255 * progress));
        // 略粗：描边同色加粗，做出艺术字的力量感
        cnPaint.setStyle(Paint.Style.FILL_AND_STROKE);
        cnPaint.setStrokeWidth(size * 0.006f);

        // 大写「D P」
        enPaint.setTextSize(size * 0.24f);
        enPaint.setShader(new LinearGradient(cx - size * 0.2f, 0, cx + size * 0.2f, 0,
                colors, stops, Shader.TileMode.CLAMP));
        enPaint.setAlpha((int) (255 * progress));

        Paint.FontMetrics cnFm = cnPaint.getFontMetrics();
        Paint.FontMetrics enFm = enPaint.getFontMetrics();
        float cnH = cnFm.descent - cnFm.ascent;
        float enH = enFm.descent - enFm.ascent;
        float gap = size * 0.045f;
        float total = cnH + gap + enH;
        float top = cy - total / 2f;
        float lift = size * 0.05f * (1f - progress);

        canvas.drawText("好物", cx, top - cnFm.ascent + lift, cnPaint);
        canvas.drawText("DP", cx, top + cnH + gap - enFm.ascent + lift, enPaint);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
}
