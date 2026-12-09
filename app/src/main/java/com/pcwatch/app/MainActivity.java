package com.pcwatch.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 主界面：三平台登录 → 后台抓价 → 展示（价格 + 来源 + 数据时间）。
 * 价格抓取走隐藏 WebView，用户只需各平台登录一次。
 */
public class MainActivity extends Activity {

    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView result;
    private TextView status;
    private WebView web;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try { buildUi(); } catch (Throwable t) {
            android.widget.TextView tv = new android.widget.TextView(this);
            tv.setText("界面初始化失败（已捕获，避免闪退）:\n" + t);
            tv.setPadding(24, 24, 24, 24);
            setContentView(tv);
        }
    }

    private void buildUi() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        TextView title = new TextView(this);
        title.setText("配件盯盘 · " + WatchTargets.KEYWORD);
        title.setTextSize(26f);
        title.setPadding(0, 0, 0, 12);
        root.addView(title);

        LinearLayout logins = new LinearLayout(this);
        logins.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"登录京东", "登录淘宝", "登录拼多多"};
        for (int i = 0; i < names.length; i++) {
            Button b = new Button(this);
            b.setText(names[i]);
            final String url = WatchTargets.LOGIN[i][1];
            b.setOnClickListener(v -> {
                web.setVisibility(WebView.VISIBLE);
                web.loadUrl(url);
                status.setText("请在下方完成登录，登录成功后 Cookie 自动保存在本机");
            });
            logins.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        root.addView(logins);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button refresh = new Button(this);
        refresh.setText("立即抓取");
        refresh.setOnClickListener(v -> {
            try {
                startService(new Intent(this, PriceService.class).putExtra("now", true));
                status.setText("已触发后台抓取（约 10 秒后更新）");
            } catch (Throwable t) {
                status.setText("启动抓取失败：" + t.getClass().getSimpleName());
            }
            ui.postDelayed(this::load, 12000);
        });

        Button hide = new Button(this);
        hide.setText("收起网页");
        hide.setOnClickListener(v -> {
            web.setVisibility(WebView.GONE);
            saveCookies();
            status.setText("登录态已保存");
        });

        actions.addView(refresh, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(hide, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(actions);

        status = new TextView(this);
        status.setPadding(0, 12, 0, 12);
        status.setText("首次使用：三个平台各登录一次（Cookie 存在本机）→ 收起网页 → 之后每小时自动抓最低价");
        root.addView(status);

        result = new TextView(this);
        result.setTextSize(18f);
        result.setTextColor(Color.parseColor("#0F766E"));
        root.addView(result);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient());
        web.setVisibility(WebView.GONE);
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        try {
            startService(new Intent(this, PriceService.class));
        } catch (Throwable t) {
            status.setText("后台服务启动失败：" + t.getClass().getSimpleName());
        }
        requestNotificationPermission();
        load();
    }

    private void requestNotificationPermission() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                if (checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001);
                }
            }
        } catch (Throwable ignore) { }
    }

    private void saveCookies() {
        CookieManager.getInstance().flush();
    }

    private void load() {
        String raw = getSharedPreferences("pcwatch", MODE_PRIVATE).getString("lastResult", "");
        String time = getSharedPreferences("pcwatch", MODE_PRIVATE).getString("lastTime", "");
        if (raw == null || raw.isEmpty()) {
            result.setText("还没有抓取结果，点「立即抓取」");
            return;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            Map<String, JSONObject> byPlatform = new LinkedHashMap<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                byPlatform.put(o.optString("platform"), o);
            }
            StringBuilder sb = new StringBuilder();
            String[] order = {"jd", "taobao", "pdd"};
            String[] label = {"京东", "淘宝", "拼多多"};
            for (int i = 0; i < order.length; i++) {
                JSONObject o = byPlatform.get(order[i]);
                if (o == null) { sb.append(label[i]).append("   未抓取\n"); continue; }
                if (o.optBoolean("buyable")) {
                    sb.append(label[i]).append("   ¥").append(o.optInt("price"))
                      .append("   ").append(o.optString("reason"));
                } else {
                    sb.append(label[i]).append("   ——   ").append(o.optString("reason"));
                }
                sb.append('\n');
            }
            sb.append("\n数据时间 ").append(time).append("（每小时自动刷新）");
            result.setText(sb.toString());
        } catch (Exception e) {
            result.setText("结果解析失败：" + e.getMessage());
        }
    }

    @Override protected void onResume() {
        super.onResume();
        load();
    }
}
