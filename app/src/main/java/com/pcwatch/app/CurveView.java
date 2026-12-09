package com.pcwatch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** 价格曲线（壳子版）：网格 + Y 轴刻度 + 折线点 + 一个悬浮提示 */
public class CurveView extends View {

    private static final int GRID = Color.parseColor("#E3E7EE");
    private static final int AXIS = Color.parseColor("#8A94A6");
    private static final int LINE = Color.parseColor("#3B6FE0");
    private static final int INK = Color.parseColor("#1B2A41");

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

    // 壳子数据：与设计稿一致的示例点位
    private final float[] values = {2940f, 2932f, 2902f, 2888f, 2880f, 2879f};
    private final String[] xLabels = {"12/3", "12/5", "12/7", "12/9"};
    private final float[] yLabels = {2960f, 2940f, 2900f, 2880f, 2860f};

    public CurveView(Context c) { this(c, null); }
    public CurveView(Context c, AttributeSet a) { super(c, a); }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float padL = dp(48), padR = dp(12), padT = dp(10), padB = dp(28);
        float plotW = w - padL - padR, plotH = h - padT - padB;

        float min = 2855f, max = 2965f;

        text.setTextSize(dp(10.5f));
        text.setColor(AXIS);

        // Y 轴网格与刻度
        for (float v : yLabels) {
            float y = padT + (max - v) / (max - min) * plotH;
            p.setColor(GRID); p.setStrokeWidth(dp(1));
            canvas.drawLine(padL, y, w - padR, y, p);
            String s = String.format("%,.0f", v);
            canvas.drawText(s, dp(6), y + dp(3.5f), text);
        }

        // X 轴刻度
        for (int i = 0; i < xLabels.length; i++) {
            float x = padL + plotW * (i / (float) (xLabels.length - 1)) * 0.9f + plotW * 0.04f;
            canvas.drawText(xLabels[i], x - dp(10), h - dp(8), text);
        }

        // 折线
        Path path = new Path();
        float[] xs = new float[values.length];
        float[] ys = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            xs[i] = padL + plotW * (i / (float) (values.length - 1));
            ys[i] = padT + (max - values[i]) / (max - min) * plotH;
            if (i == 0) path.moveTo(xs[i], ys[i]); else path.lineTo(xs[i], ys[i]);
        }
        p.setColor(LINE); p.setStrokeWidth(dp(2f)); p.setStyle(Paint.Style.STROKE);
        canvas.drawPath(path, p);

        // 数据点
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < xs.length; i++) {
            canvas.drawCircle(xs[i], ys[i], dp(3.2f), p);
        }

        // 悬浮提示（第一个点）
        float bx = xs[0], by = ys[0];
        float boxW = dp(150), boxH = dp(58);
        float left = Math.min(Math.max(padL, bx - boxW * 0.35f), w - padR - boxW);
        float top = by + dp(10);
        RectF box = new RectF(left, top, left + boxW, top + boxH);
        p.setColor(Color.WHITE);
        p.setShadowLayer(dp(6), 0, dp(2), Color.parseColor("#22000000"));
        canvas.drawRoundRect(box, dp(10), dp(10), p);
        p.clearShadowLayer();

        Paint t2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        t2.setColor(AXIS); t2.setTextSize(dp(11f));
        canvas.drawText("12/3", left + dp(12), top + dp(20), t2);

        t2.setColor(INK); t2.setTextSize(dp(16f));
        p.setColor(LINE); p.setStrokeWidth(dp(2.5f));
        canvas.drawLine(left + dp(14), top + dp(38), left + dp(26), top + dp(38), p);
        canvas.drawText("2,940", left + dp(32), top + dp(44), t2);

        t2.setColor(AXIS); t2.setTextSize(dp(12f));
        canvas.drawText("元 今日最低价", left + dp(88), top + dp(44), t2);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
}
