package com.pcwatch.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 登录页：品牌区 + 三平台登录卡 + 进入按钮。
 * 登录在隐藏 WebView 中完成，Cookie 存本机；也可以先跳过。
 */
public class LoginActivity extends Activity {

    private WebView web;
    private final String[][] platforms = {
            {"京东", "https://plogin.m.jd.com/login/login"},
            {"淘宝", "https://login.taobao.com/member/login.jhtml"},
            {"拼多多", "https://mobile.yangpuangduo.com/login.html"}
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0C1418"));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(56), dp(24), dp(32));
        scroll.addView(root);

        // 品牌区
        LogoView logo = new LogoView(this);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(96), dp(96));
        llp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(logo, llp);
        logo.setProgress(1f);
        logo.setInvert(false);
        logo.setShowBackground(false);
        logo.setAlpha(0f);
        logo.animate().alpha(1f).setDuration(600).start();

        TextView name = new TextView(this);
        name.setText("好物盯盘");
        name.setTextColor(Color.parseColor("#EAF6F3"));
        name.setTextSize(24f);
        name.setGravity(Gravity.CENTER);
        name.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(16);
        root.addView(name, nlp);

        TextView sub = new TextView(this);
        sub.setText("登录一次，之后每小时自动帮你抓最低价");
        sub.setTextColor(Color.parseColor("#7FB8B0"));
        sub.setTextSize(12f);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(8);
        root.addView(sub, slp);

        // 三平台登录卡
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#132024"));
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), Color.parseColor("#1E3A38"));
        card.setBackground(bg);
        card.setPadding(dp(18), dp(8), dp(18), dp(8));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(28);
        root.addView(card, clp);

        String[][] list = {
                {"京东", "https://plogin.m.jd.com/login/login"},
                {"淘宝", "https://login.taobao.com/member/login.jhtml"},
                {"拼多多", "https://mobile.yangkeduo.com/login.html"}
        };
        for (int i = 0; i < list.length; i++) {
            final String label = list[i][0];
            final String url = list[i][1];
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(12), 0, dp(12));

            TextView t = new TextView(this);
            t.setText(label);
            t.setTextColor(Color.parseColor("#DDEBE8"));
            t.setTextSize(16f);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button b = new Button(this);
            b.setText("登录");
            b.setAllCaps(false);
            b.setTextColor(Color.parseColor("#5EEAD4"));
            b.setBackgroundColor(Color.TRANSPARENT);
            b.setOnClickListener(v -> openLogin(url, label));
            row.addView(b);

            card.addView(row);
            if (i < list.length - 1) {
                View line = new View(this);
                line.setBackgroundColor(Color.parseColor("#1E3A38"));
                card.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
        }

        // 进入按钮
        Button enter = new Button(this);
        enter.setText("进入盯盘");
        enter.setAllCaps(false);
        enter.setTextSize(16f);
        enter.setTextColor(Color.parseColor("#04201C"));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#5EEAD4"));
        btnBg.setCornerRadius(dp(26));
        enter.setBackground(btnBg);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        elp.topMargin = dp(28);
        root.addView(enter, elp);
        enter.setAlpha(0f);
        enter.setTranslationY(dp(16));
        enter.animate().alpha(1f).translationY(0f).setStartDelay(220).setDuration(420)
                .setInterpolator(new DecelerateInterpolator()).start();
        enter.setOnClickListener(v -> goMain());

        TextView skip = new TextView(this);
        skip.setText("稍后再说");
        skip.setTextColor(Color.parseColor("#6B8B87"));
        skip.setTextSize(13f);
        skip.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        klp.topMargin = dp(18);
        root.addView(skip, klp);
        skip.setOnClickListener(v -> goMain());

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUserAgentString("Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36");
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                return !(u.startsWith("http") || u.startsWith("about:"));
            }
        });
        web.setVisibility(WebView.GONE);
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        setContentView(scroll);
    }

    private void openLogin(String url, String label) {
        web.setVisibility(WebView.VISIBLE);
        web.getLayoutParams().height = dp(760);
        web.requestLayout();
        web.loadUrl(url);
        Toast.makeText(this, "在下方完成" + label + "登录，按返回键回到本页", Toast.LENGTH_LONG).show();
    }

    private void goMain() {
        CookieManager.getInstance().flush();
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
