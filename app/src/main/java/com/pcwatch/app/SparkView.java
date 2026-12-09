package com.pcwatch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/** 迷你走势：折线 + 渐变面积 + 末端圆点。没有数据时画一条平直的参考线。 */
public class SparkView extends View {

    private static final int MINT = Color.parseColor("#5EEAD4");
    private static final int MINT_DIM = Color.parseColor("#1F5B52");
    private float[] values = new float[0];

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SparkView(Context c) { super(c); init(); }

    private void init() {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(3f);
        line.setColor(MINT);
        line.setStrokeJoin(Paint.Join.ROUND);
        fill.setStyle(Paint.Style.FILL);
        dot.setStyle(Paint.Style.FILL);
        dot.setColor(MINT);
        base.setStyle(Paint.Style.STROKE);
        base.setStrokeWidth(1f);
        base.setColor(MINT_DIM);
    }

    public void setValues(float[] v) {
        values = v == null ? new float[0] : v;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float pad = 6f;
        // 基线
        canvas.drawLine(pad, h - pad, w - pad, h - pad, base);

        if (values.length == 0) {
            float y = h / 2f;
            canvas.drawLine(pad, y, w - pad, y, base);
            return;
        }
        if (values.length == 1) {
            float y = h / 2f;
            canvas.drawLine(pad, y, w - pad, y, line);
            canvas.drawCircle(w - pad, y, 6f, dot);
            return;
        }

        float min = values[0], max = values[0];
        for (float v : values) { if (v < min) min = v; if (v > max) max = v; }
        boolean flat = (max - min) < 0.001f;
        if (flat) { max = min + 1; }

        Path p = new Path();
        float stepX = (w - pad * 2) / (values.length - 1);
        float midY = h / 2f;
        for (int i = 0; i < values.length; i++) {
            float x = pad + stepX * i;
            float y = flat ? midY : (h - pad - (values[i] - min) / (max - min) * (h - pad * 2));
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        canvas.drawPath(p, line);

        // 面积渐变
        Path area = new Path(p);
        area.lineTo(w - pad, h - pad);
        area.lineTo(pad, h - pad);
        area.close();
        fill.setShader(new LinearGradient(0, 0, 0, h,
                Color.parseColor("#405EEAD4"), Color.parseColor("#005EEAD4"), Shader.TileMode.CLAMP));
        canvas.drawPath(area, fill);

        // 末端点
        float lastX = w - pad;
        float lastY = flat ? midY : (h - pad - (values[values.length - 1] - min) / (max - min) * (h - pad * 2));
        canvas.drawCircle(lastX, lastY, 5f, dot);
    }
}
