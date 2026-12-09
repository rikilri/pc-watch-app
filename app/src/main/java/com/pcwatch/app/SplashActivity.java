package com.pcwatch.app;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;

/**
 * 启动页：渐变底 + 艺术字标语（盯好物 买好价 / 上好物盯盘）+ 四字 ID + 进度条。
 * 标语先入、四字随后，进度走满后淡出进登录页。
 */
public class SplashActivity extends Activity {

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final SplashView view = new SplashView(this);
        setContentView(view, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(1600);
        anim.setInterpolator(new AccelerateDecelerateInterpolator());
        anim.addUpdateListener(a -> view.setProgress((float) a.getAnimatedValue()));
        anim.start();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            view.animate().alpha(0f).setDuration(300).withEndAction(() -> {
                boolean allIn = true;
                for (String p : Auth.PLATFORMS) {
                    if (!(Auth.loggedIn(p) || Auth.markedLogin(this, p))) { allIn = false; break; }
                }
                startActivity(new Intent(this, allIn ? MainActivity.class : LoginActivity.class));
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                finish();
            }).start();
        }, 1850);
    }
}
