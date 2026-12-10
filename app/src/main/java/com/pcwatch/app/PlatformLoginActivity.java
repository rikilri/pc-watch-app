package com.pcwatch.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 独立的全屏平台登录页（登录前置页 ↔ 功能页 之间）。
 * 顶部：返回 + 平台名 + 状态；主体：全屏 WebView；底部：完成登录。
 */
public class PlatformLoginActivity extends Activity {

    private static final int BG = Color.WHITE;
    private static final int INK = Color.parseColor("#152A25");
    private static final int SUB = Color.parseColor("#7C8B87");
    private static final int TEAL = Color.parseColor("#2E6B5E");
    private static final int MINT = Color.parseColor("#EDF4F1");
    private static final int LINE = Color.parseColor("#E6EAEF");

    private String platform = "jd";
    private String platformName = "京东";
    private WebView web;
    private TextView statusView, doneBtn;
    private String startUrl;

    private final Handler poll = new Handler(Looper.getMainLooper());
    private final Runnable checkTask = new Runnable() {
        @Override public void run() {
            boolean in = Auth.loggedIn(platform) || WebScraper.likelyLoggedIn(platform);
            statusView.setText(in ? "已登录 · 可以返回了" : "等待登录…");
            statusView.setTextColor(in ? Color.parseColor("#1F9D6B") : SUB);
            if (in) { Auth.markLogin(PlatformLoginActivity.this, platform); doneBtn.setAlpha(1f); }
            CookieManager.getInstance().flush();
            poll.postDelayed(this, 1500);
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        platform = getIntent().getStringExtra("platform");
        if (platform == null) platform = "jd";
        platformName = "jd".equals(platform) ? "京东" : "taobao".equals(platform) ? "淘宝" : "拼多多";

        switch (platform) {
            case "jd": startUrl = "https://plogin.m.jd.com/login/login"; break;
            case "taobao": startUrl = "https://login.taobao.com/member/login.jhtml"; break;
            default: startUrl = "https://mobile.yangkeduo.com/login.html"; break;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        // ── 顶部栏 ──
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(BG);
        bar.setPadding(dp(6), dp(10), dp(10), dp(10));

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(26f);
        back.setTextColor(TEAL);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setPadding(dp(10), 0, dp(12), dp(4));
        back.setOnClickListener(v -> finish());
        bar.addView(back);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText("登录 " + platformName);
        t.setTextSize(16f);
        t.setTextColor(INK);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        titleBox.addView(t);
        statusView = new TextView(this);
        statusView.setText("等待登录…");
        statusView.setTextSize(11f);
        statusView.setTextColor(SUB);
        titleBox.addView(statusView);
        bar.addView(titleBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView reload = new TextView(this);
        reload.setText("刷新");
        reload.setTextSize(13f);
        reload.setTextColor(TEAL);
        reload.setPadding(dp(8), dp(6), dp(8), dp(6));
        reload.setOnClickListener(v -> { if (web != null) web.reload(); });
        bar.addView(reload);
        root.addView(bar);

        View divider = new View(this);
        divider.setBackgroundColor(LINE);
        root.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        // ── WebView ──
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                String u = req.getUrl().toString();
                return !(u.startsWith("http") || u.startsWith("about:"));
            }
            @Override public void onPageFinished(WebView v, String url) {
                CookieManager.getInstance().flush();
                injectPhone(v);
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ── 底部完成按钮 ──
        doneBtn = new TextView(this);
        doneBtn.setText("完成登录，返回");
        doneBtn.setTextSize(15f);
        doneBtn.setTextColor(Color.WHITE);
        doneBtn.setTypeface(Typeface.DEFAULT_BOLD);
        doneBtn.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(TEAL);
        g.setCornerRadius(dp(22));
        doneBtn.setBackground(g);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        dlp.setMargins(dp(16), dp(10), dp(16), dp(14));
        doneBtn.setLayoutParams(dlp);
        doneBtn.setOnClickListener(v -> {
            CookieManager.getInstance().flush();
            boolean in = Auth.loggedIn(platform) || WebScraper.likelyLoggedIn(platform);
            if (in) Auth.markLogin(this, platform);
            Toast.makeText(this, in ? "已登录 " + platformName : "还没检测到登录态，可再试一次",
                    Toast.LENGTH_SHORT).show();
            finish();
        });
        root.addView(doneBtn);

        setContentView(root);
        web.loadUrl(startUrl);
        poll.postDelayed(checkTask, 1500);
    }

    /** 自动填手机号（best effort，不代填验证码） */
    private void injectPhone(WebView v) {
        String phone = Auth.ownNumber(this);
        if (phone == null || phone.isEmpty()) return;
        String js =
            "(function(){var P='" + phone + "';"
          + "function vis(e){var r=e.getBoundingClientRect();return r.width>4&&r.height>4;}"
          + "function set(el,val){el.focus();try{var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');"
          + "d.set.call(el,val);}catch(e){el.value=val;}"
          + "['input','change','keyup'].forEach(function(t){try{el.dispatchEvent(new Event(t,{bubbles:true}));}catch(e){}});}"
          + "var ins=[].slice.call(document.querySelectorAll('input'));"
          + "for(var i=0;i<ins.length;i++){var e=ins[i];var ty=(e.type||'text').toLowerCase();"
          + "if(ty==='checkbox'||ty==='radio'||ty==='password'||ty==='hidden')continue;"
          + "if(!vis(e)||e.readOnly)continue;"
          + "var k=((e.name||'')+(e.id||'')+(e.className||'')+(e.placeholder||'')).toLowerCase();"
          + "if(/code|authcode|验证码|verify/.test(k))continue;"
          + "if(/phone|mobile|tel|手机|号码/.test(k)||ty==='tel'){set(e,P);return 'filled';}}"
          + "return 'nofield';})()";
        try { v.evaluateJavascript(js, null); } catch (Throwable ignore) { }
    }

    @Override protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override protected void onDestroy() {
        poll.removeCallbacks(checkTask);
        try { if (web != null) web.destroy(); } catch (Throwable ignore) { }
        super.onDestroy();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
