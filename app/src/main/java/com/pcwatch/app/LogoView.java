package com.pcwatch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/**
 * 几何 logo：外层六边形（带缺口）+ 内层旋转六边形 + 中心圆点。
 * 支持 progress 0→1 做入场动画（旋转 + 缩放 + 透明度 + 缺口扫过）。
 */
public class LogoView extends View {

    private static final int MINT = Color.parseColor("#5EEAD4");
    private static final int TEAL = Color.parseColor("#0F766E");

    private final Paint outer = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress = 1f;

    public LogoView(Context c) { this(c, null); }
    public LogoView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        outer.setStyle(Paint.Style.STROKE);
        outer.setColor(MINT);
        outer.setStrokeJoin(Paint.Join.ROUND);
        outer.setStrokeCap(Paint.Cap.BUTT);
        inner.setStyle(Paint.Style.STROKE);
        inner.setColor(TEAL);
        inner.setStrokeJoin(Paint.Join.ROUND);
        dot.setStyle(Paint.Style.FILL);
        dot.setColor(MINT);
    }

    public void setProgress(float p) {
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float R = Math.min(w, h) * 0.36f * (0.82f + 0.18f * progress);
        float rotation = -18f + 18f * progress;

        outer.setStrokeWidth(Math.max(2f, R * 0.085f));
        outer.setAlpha((int) (255 * progress));
        inner.setStrokeWidth(Math.max(1.5f, R * 0.045f));
        inner.setAlpha((int) (255 * progress));
        dot.setAlpha((int) (255 * progress));

        // 外层六边形：第 0 条边留缺口
        Path p = new Path();
        for (int i = 0; i < 6; i++) {
            float[] a = vertex(cx, cy, R, i, rotation);
            float[] b = vertex(cx, cy, R, i + 1, rotation);
            if (i == 0) {
                // 从 65% 处开始画到顶点，形成缺口
                float sx = a[0] + (b[0] - a[0]) * 0.62f;
                float sy = a[1] + (b[1] - a[1]) * 0.62f;
                p.moveTo(sx, sy);
                p.lineTo(b[0], b[1]);
            } else {
                p.moveTo(a[0], a[1]);
                p.lineTo(b[0], b[1]);
            }
        }
        canvas.drawPath(p, outer);

        // 内层六边形：反向旋转 30°
        Path p2 = new Path();
        float Ri = R * 0.58f;
        for (int i = 0; i < 6; i++) {
            float[] a = vertex(cx, cy, Ri, i, rotation + 30 + (1 - progress) * 24);
            float[] b = vertex(cx, cy, Ri, i + 1, rotation + 30 + (1 - progress) * 24);
            p2.moveTo(a[0], a[1]);
            p2.lineTo(b[0], b[1]);
        }
        canvas.drawPath(p2, inner);

        // 中心圆点
        float r = R * 0.135f * (0.6f + 0.4f * progress);
        canvas.drawCircle(cx, cy, r, dot);
    }

    private float[] vertex(float cx, float cy, float R, int i, float rot) {
        double ang = Math.toRadians(60 * i - 90 + rot);
        return new float[]{(float) (cx + R * Math.cos(ang)), (float) (cy + R * Math.sin(ang))};
    }
}
