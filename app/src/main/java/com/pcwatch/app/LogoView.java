package com.pcwatch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * 官方标识「价梯」：三条价格线，最低一条点亮。
 * 语义 = 多平台价格排行，最低价被点亮；纯几何，无文字，28px 仍可辨。
 * 深色底用暖白 + 橙；浅色底用墨黑 + 橙（setInvert）。
 */
public class LogoView extends View {

    private static final int INK = Color.parseColor("#0E1113");
    private static final int PAPER = Color.parseColor("#FAF9F6");
    private static final int CREAM = Color.parseColor("#F5F1E8");
    private static final int ACCENT = Color.parseColor("#FF5A00");

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress = 1f;
    private boolean invert = false;      // true = 浅色底（墨黑条）
    private boolean showBg = false;      // true = 画超椭圆底

    public LogoView(Context c) { this(c, null); }
    public LogoView(Context c, AttributeSet a) { super(c, a); }

    public void setProgress(float p) { progress = Math.max(0f, Math.min(1f, p)); invalidate(); }
    public void setInvert(boolean v) { invert = v; invalidate(); }
    public void setShowBackground(boolean v) { showBg = v; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float size = Math.min(w, h);
        float ox = (w - size) / 2f, oy = (h - size) / 2f;

        if (showBg) {
            bgPaint.setColor(invert ? PAPER : INK);
            bgPaint.setAlpha((int) (255 * progress));
            canvas.drawPath(squircle(ox, oy, size), bgPaint);
        }

        int fg = invert ? INK : CREAM;
        float barH = size * 0.100f;
        float r = barH / 2f;
        float[] ys = {0.300f, 0.450f, 0.600f};
        float[] lens = {0.590f, 0.430f, 0.270f};
        float x0 = ox + size * 0.205f;

        for (int i = 0; i < 3; i++) {
            // 依次入场：progress 0→1 时三根条先后展开
            float local = Math.max(0f, Math.min(1f, (progress - i * 0.12f) / 0.64f));
            if (local <= 0f) continue;
            barPaint.setColor(i == 2 ? ACCENT : fg);
            barPaint.setAlpha((int) (255 * Math.min(1f, local * 1.4f)));
            float len = size * lens[i] * local;
            RectF box = new RectF(x0, oy + size * ys[i], x0 + len, oy + size * ys[i] + barH);
            canvas.drawRoundRect(box, r, r, barPaint);
        }
    }

    /** 超椭圆：|x|^5 + |y|^5 = 1 */
    private Path squircle(float ox, float oy, float size) {
        Path p = new Path();
        float a = size / 2f - size * 0.005f;
        float cx = ox + size / 2f, cy = oy + size / 2f;
        double e = 5.0;
        int n = 360;
        for (int i = 0; i <= n; i++) {
            double t = 2 * Math.PI * i / n;
            double ct = Math.cos(t), st = Math.sin(t);
            float x = (float) (a * Math.signum(ct) * Math.pow(Math.abs(ct), 2 / e));
            float y = (float) (a * Math.signum(st) * Math.pow(Math.abs(st), 2 / e));
            if (i == 0) p.moveTo(cx + x, cy + y); else p.lineTo(cx + x, cy + y);
        }
        p.close();
        return p;
    }
}
