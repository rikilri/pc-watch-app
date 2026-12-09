package com.pcwatch.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * 品牌标识：小米式超椭圆（squircle）+ 白色价签图形。
 * 价签 = 圆角方框 + 穿孔点 + 右上斜切口，纯图形语言，无文字。
 * invert=true 时反色（白底 + 橙价签），用于橙色启动页。
 */
public class LogoView extends View {

    private static final int ORANGE = Color.parseColor("#FF5A00");
    private static final int ORANGE2 = Color.parseColor("#FF8C14");
    private static final int WHITE = Color.WHITE;

    private final Paint squirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint notchPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float progress = 1f;
    private boolean invert = false;

    public LogoView(Context c) { this(c, null); }

    public LogoView(Context c, AttributeSet a) {
        super(c, a);
        glyphPaint.setStyle(Paint.Style.STROKE);
        glyphPaint.setStrokeJoin(Paint.Join.ROUND);
        glyphPaint.setStrokeCap(Paint.Cap.BUTT);
        notchPaint.setStyle(Paint.Style.STROKE);
        notchPaint.setStrokeCap(Paint.Cap.BUTT);
        dotPaint.setStyle(Paint.Style.FILL);
    }

    public void setProgress(float p) { progress = Math.max(0f, Math.min(1f, p)); invalidate(); }

    /** true = 白底橙价签（橙色背景上用），false = 橙底白价签 */
    public void setInvert(boolean v) { invert = v; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float size = Math.min(w, h);
        float cx = w / 2f, cy = h / 2f;
        float scale = 0.88f + 0.12f * progress;

        canvas.save();
        canvas.scale(scale, scale, cx, cy);

        int[] colors = invert ? new int[]{WHITE, WHITE} : new int[]{ORANGE, ORANGE2};
        LinearGradient bgGrad = new LinearGradient(0, 0, 0, size, colors,
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);

        // 超椭圆底形
        squirclePaint.setShader(bgGrad);
        squirclePaint.setAlpha((int) (255 * progress));
        canvas.drawPath(superellipse(cx, cy, size * 0.5f - size * 0.01f), squirclePaint);

        int glyphColor = invert ? ORANGE : WHITE;
        float s = size * 0.30f;          // 价签半边长
        float lw = size * 0.058f;

        // 价签外框
        glyphPaint.setColor(glyphColor);
        glyphPaint.setStrokeWidth(lw);
        glyphPaint.setAlpha((int) (255 * progress));
        float r = size * 0.10f;
        canvas.drawRoundRect(cx - s, cy - s, cx + s, cy + s, r, r, glyphPaint);

        // 穿孔点
        dotPaint.setColor(glyphColor);
        dotPaint.setAlpha((int) (255 * progress));
        canvas.drawCircle(cx - s * 0.55f, cy - s * 0.55f, size * 0.045f, dotPaint);

        // 右上斜切口（用底色擦除）
        notchPaint.setShader(invert ? null : bgGrad);
        notchPaint.setColor(invert ? WHITE : ORANGE);
        notchPaint.setStrokeWidth(size * 0.085f);
        notchPaint.setAlpha((int) (255 * progress));
        float a = (float) Math.toRadians(45);
        float nx = (float) Math.cos(a), ny = (float) Math.sin(a);
        canvas.drawLine(cx + s * 0.55f, cy - s * 0.95f,
                        cx + s * 1.05f, cy - s * 0.45f, notchPaint);

        canvas.restore();
    }

    /** 小米式超椭圆：|x|^n + |y|^n = 1，n≈4.2 */
    private Path superellipse(float cx, float cy, float a) {
        Path p = new Path();
        int n = 720;
        double e = 4.2;
        for (int i = 0; i <= n; i++) {
            double t = 2 * Math.PI * i / n;
            double ct = Math.cos(t), st = Math.sin(t);
            float x = (float) (a * Math.signum(ct) * Math.pow(Math.abs(ct), 2 / e));
            float y = (float) (a * Math.signum(st) * Math.pow(Math.abs(st), 2 / e));
            if (i == 0) p.moveTo(cx + x, cy + y);
            else p.lineTo(cx + x, cy + y);
        }
        p.close();
        return p;
    }
}
