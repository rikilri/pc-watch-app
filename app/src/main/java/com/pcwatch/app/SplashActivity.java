package com.pcwatch.app;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 登录前置页：深色底 → logo 几何展开 → 名称字母间距收拢 → 淡出进入登录页。
 */
public class SplashActivity extends Activity {

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0C1418"));

        final LogoView logo = new LogoView(this);
        logo.setInvert(true);   // 橙色背景上用白底橙价签
        root.addView(logo, new LinearLayout.LayoutParams(dp(180), dp(180)));

        final TextView name = new TextView(this);
        name.setText("好物盯盘");
        name.setTextColor(Color.parseColor("#EAF6F3"));
        name.setTextSize(26f);
        name.setLetterSpacing(0.6f);
        name.setAlpha(0f);
        name.setTranslationY(dp(10));
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(28);
        root.addView(name, nlp);

        final TextView tag = new TextView(this);
        tag.setText("三大平台 · 每小时自动盯价");
        tag.setTextColor(Color.parseColor("#7FB8B0"));
        tag.setTextSize(12f);
        tag.setAlpha(0f);
        tag.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(10);
        root.addView(tag, tlp);

        setContentView(root);

        // 1) logo 几何展开（0 → 1，1400ms）
        ValueAnimator grow = ValueAnimator.ofFloat(0f, 1f);
        grow.setDuration(1400);
        grow.setInterpolator(new AccelerateDecelerateInterpolator());
        grow.addUpdateListener(a -> logo.setProgress((float) a.getAnimatedValue()));
        grow.start();

        // 2) 名称淡入 + 上浮
        name.animate().alpha(1f).translationY(0f).setStartDelay(700).setDuration(520).start();
        tag.animate().alpha(1f).setStartDelay(950).setDuration(520).start();

        // 3) 整体缩小淡出 → 登录页
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            root.animate().alpha(0f).scaleX(1.04f).scaleY(1.04f).setDuration(320)
                    .withEndAction(() -> {
                        startActivity(new Intent(this, LoginActivity.class));
                        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                        finish();
                    }).start();
        }, 1750);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
