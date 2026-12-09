package com.pcwatch.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * 品牌标识：直接搬 Soul 的图形语言——黑底、白色 S、平切端点。
 * 资源：res/drawable-nodpi/mark_s.png（同一张图用于图标/启动页/登录页/顶栏）
 * progress 0→1：缩放 + 淡入。
 */
public class LogoView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap mark;
    private float progress = 1f;
    private boolean showBackground = true;

    public LogoView(Context c) { this(c, null); }

    public LogoView(Context c, AttributeSet a) {
        super(c, a);
        try { mark = BitmapFactory.decodeResource(getResources(), R.drawable.mark_s); }
        catch (Throwable ignore) { }
        bgPaint.setColor(0xFF0B0B0B);
    }

    public void setProgress(float p) { progress = Math.max(0f, Math.min(1f, p)); invalidate(); }

    /** 兼容旧调用（当前只有一套配色，忽略） */
    public void setInvert(boolean v) { invalidate(); }

    /** 是否绘制深色底块（顶栏小尺寸时可关掉） */
    public void setShowBackground(boolean v) { showBackground = v; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float size = Math.min(w, h);
        float cx = w / 2f, cy = h / 2f;
        float scale = 0.88f + 0.12f * progress;

        if (showBackground) {
            RectF box = new RectF(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);
            bgPaint.setAlpha((int) (255 * progress));
            canvas.drawRoundRect(box, size * 0.235f, size * 0.235f, bgPaint);
        }

        if (mark != null) {
            float s = size * scale;
            RectF dst = new RectF(cx - s / 2f, cy - s / 2f, cx + s / 2f, cy + s / 2f);
            paint.setAlpha((int) (255 * progress));
            canvas.drawBitmap(mark, null, dst, paint);
        }
    }
}
