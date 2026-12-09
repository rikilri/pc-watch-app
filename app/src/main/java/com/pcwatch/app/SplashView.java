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
 * 启动页画布：白→粉→蓝渐变底，艺术字标语（蓝→粉对角渐变），四字 ID，进度条。
 * setProgress(0→1) 驱动整段入场动画。
 */
public class SplashView extends View {

    private static final int WHITE = Color.WHITE;
    private static final int PINK = Color.parseColor("#F7548C");
    private static final int BLUE = Color.parseColor("#3A5CC8");
    private static final int INK = Color.parseColor("#1A1C30");
    private static final int SUB = Color.parseColor("#686E88");
    private static final int BAR = Color.parseColor("#F76A96");

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t1 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint brand = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ver = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float p = 0f;

    public SplashView(Context c) { this(c, null); }

    public SplashView(Context c, AttributeSet a) {
        super(c, a);
        Typeface bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD);
        t1.setTypeface(bold);
        t1.setTextAlign(Paint.Align.CENTER);
        t2.setTypeface(bold);
        t2.setTextAlign(Paint.Align.CENTER);
        brand.setTypeface(bold);
        brand.setTextAlign(Paint.Align.CENTER);
        brand.setColor(INK);
        sub.setTextAlign(Paint.Align.CENTER);
        sub.setColor(SUB);
        ver.setTextAlign(Paint.Align.CENTER);
        ver.setColor(SUB);
        dot.setColor(Color.parseColor("#FF4081"));
    }

    public void setProgress(float v) { p = Math.max(0f, Math.min(1f, v)); invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();

        // 背景：白 → 粉 → 蓝（对角）
        bg.setShader(new LinearGradient(0, 0, w, h,
                new int[]{Color.WHITE, Color.parseColor("#FFE9F1"),
                        Color.parseColor("#E4ECFF"), Color.parseColor("#D6E4FF")},
                new float[]{0f, 0.40f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, bg);

        // 标语第一行
        float a1 = clamp(p / 0.55f);
        if (a1 > 0) {
            t1.setTextSize(w * 0.107f);
            t1.setShader(new LinearGradient(w * 0.18f, h * 0.30f, w * 0.82f, h * 0.38f,
                    new int[]{BLUE, PINK}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            t1.setAlpha((int) (255 * a1));
            canvas.drawText("盯好物  买好价", w / 2f, h * 0.355f + (1 - a1) * 26, t1);
        }

        // 标语第二行
        float a2 = clamp((p - 0.42f) / 0.58f);
        if (a2 > 0) {
            t2.setTextSize(w * 0.059f);
            t2.setShader(new LinearGradient(w * 0.25f, h * 0.38f, w * 0.75f, h * 0.44f,
                    new int[]{BLUE, PINK}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            t2.setLetterSpacing(0.18f);
            t2.setAlpha((int) (255 * a2));
            canvas.drawText("上好物盯盘", w / 2f, h * 0.432f + (1 - a2) * 20, t2);
        }

        // 四字 ID
        float a3 = clamp((p - 0.55f) / 0.45f);
        if (a3 > 0) {
            brand.setTextSize(w * 0.104f);
            brand.setLetterSpacing(0.10f);
            brand.setAlpha((int) (255 * a3));
            canvas.drawText("好物盯盘", w / 2f, h * 0.665f + (1 - a3) * 18, brand);

            sub.setTextSize(w * 0.028f);
            sub.setAlpha((int) (255 * a3));
            canvas.drawText("三平台比价 · 每小时自动盯价", w / 2f, h * 0.715f, sub);
        }

        // 进度条
        float bw = w * 0.352f;
        float by = h * 0.762f;
        barTrack.setColor(Color.parseColor("#1A1C30"));
        barTrack.setAlpha(22);
        RectF track = new RectF(w / 2f - bw / 2f, by, w / 2f + bw / 2f, by + h * 0.006f);
        canvas.drawRoundRect(track, track.height(), track.height(), barTrack);
        barFill.setColor(BAR);
        RectF fill = new RectF(track.left, track.top, track.left + bw * p, track.bottom);
        canvas.drawRoundRect(fill, fill.height(), fill.height(), barFill);

        ver.setTextSize(w * 0.026f);
        ver.setAlpha(170);
        canvas.drawText("v1.0 · 本地抓取，不上传数据", w / 2f, h * 0.945f, ver);
    }

    private float clamp(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
}
