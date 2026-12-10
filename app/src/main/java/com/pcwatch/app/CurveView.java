package com.pcwatch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** 价格曲线：支持真实数据（values + xLabels），无数据时显示占位 */
public class CurveView extends View {

    private static final int GRID = Color.parseColor("#E3E7EE");
    private static final int AXIS = Color.parseColor("#8A94A6");
    private static final int LINE = Color.parseColor("#3B6FE0");
    private static final int INK = Color.parseColor("#152A25");

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float[] values = new float[0];
    private String[] xLabels = new String[0];
    private boolean mini = false;

    public CurveView(Context c) { this(c, null); }
    public CurveView(Context c, AttributeSet a) { super(c, a); }

    public void setData(float[] v, String[] labels) {
        this.values = v == null ? new float[0] : v;
        this.xLabels = labels == null ? new String[0] : labels;
        invalidate();
    }

    /** 迷你模式（大盘卡里的那一小条） */
    public void setMini(boolean m) { this.mini = m; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (values.length == 0) {
            text.setTextSize(dp(11f));
            text.setColor(AXIS);
            canvas.drawText("暂无数据", dp(8), h / 2f + dp(4), text);
            return;
        }

        float padL = mini ? dp(4) : dp(46), padR = dp(10), padT = dp(10), padB = mini ? dp(4) : dp(26);
        float plotW = w - padL - padR, plotH = h - padT - padB;

        float min = values[0], max = values[0];
        for (float v : values) { if (v < min) min = v; if (v > max) max = v; }
        boolean flat = (max - min) < 0.01f;
        if (flat) { min -= 1; max += 1; }
        float span = max - min;
        min -= span * 0.12f; max += span * 0.12f;

        // 网格 + Y 刻度
        if (!mini) {
            text.setTextSize(dp(10f));
            text.setColor(AXIS);
            for (int i = 0; i <= 4; i++) {
                float v = min + (max - min) * i / 4f;
                float y = padT + plotH - (v - min) / (max - min) * plotH;
                p.setColor(GRID); p.setStrokeWidth(dp(1));
                canvas.drawLine(padL, y, w - padR, y, p);
                canvas.drawText(String.format("%,.0f", v), dp(4), y + dp(3.5f), text);
            }
        }

        // 折线
        Path path = new Path();
        float[] xs = new float[values.length], ys = new float[values.length];
        for (int i = 0; i < values.length; i++) {
            xs[i] = padL + plotW * (values.length == 1 ? 0.5f : i / (float) (values.length - 1));
            ys[i] = padT + plotH - (values[i] - min) / (max - min) * plotH;
            if (i == 0) path.moveTo(xs[i], ys[i]); else path.lineTo(xs[i], ys[i]);
        }
        p.setColor(LINE); p.setStrokeWidth(dp(mini ? 1.6f : 2f));
        p.setStyle(Paint.Style.STROKE);
        canvas.drawPath(path, p);

        // 数据点
        p.setStyle(Paint.Style.FILL);
        if (!mini) for (int i = 0; i < xs.length; i++) canvas.drawCircle(xs[i], ys[i], dp(3f), p);

        // X 轴标签
        if (!mini && xLabels.length > 0) {
            text.setTextSize(dp(10f));
            text.setColor(AXIS);
            int step = Math.max(1, xLabels.length / 4);
            for (int i = 0; i < xLabels.length; i += step) {
                float x = padL + plotW * (xLabels.length == 1 ? 0.5f : i / (float) (xLabels.length - 1));
                canvas.drawText(xLabels[i], Math.min(x - dp(12), w - padR - dp(30)), h - dp(6), text);
            }
        }

        // 最新点悬浮提示（仅非迷你）
        if (!mini && xs.length > 0) {
            int last = xs.length - 1;
            float bx = Math.min(Math.max(padL, xs[last] - dp(56)), w - padR - dp(112));
            float by = ys[last] - dp(40);
            if (by < padT) by = ys[last] + dp(8);
            RectF box = new RectF(bx, by, bx + dp(112), by + dp(32));
            p.setColor(Color.WHITE);
            p.setShadowLayer(dp(5), 0, dp(2), Color.parseColor("#22000000"));
            canvas.drawRoundRect(box, dp(8), dp(8), p);
            p.clearShadowLayer();
            Paint t2 = new Paint(Paint.ANTI_ALIAS_FLAG);
            t2.setColor(INK); t2.setTextSize(dp(12.5f));
            canvas.drawText("¥" + String.format("%,.0f", values[last]), bx + dp(10), by + dp(21), t2);
        }
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
}
