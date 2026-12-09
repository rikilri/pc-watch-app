package com.pcwatch.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 主界面：选商品（关键词）→ 三平台网页登录一次 → 开始抓取（后台）→ 看最低价。
 * 说明：本地 App 的登录态与网页端不互通，所以授权登录必须在下方网页里完成；
 * 「打开本地 App」只用于你自己核对价格。
 */
public class MainActivity extends Activity {

    private EditText keyword;
    private TextView status;
    private TextView result;
    private WebView web;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try { buildUi(); } catch (Throwable t) {
            TextView tv = new TextView(this);
            tv.setText("界面初始化失败（已捕获）：\n" + t);
            tv.setPadding(24, 24, 24, 24);
            setContentView(tv);
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("配件盯盘");
        title.setTextSize(24f);
        root.addView(title);

        keyword = new EditText(this);
        keyword.setInputType(InputType.TYPE_CLASS_TEXT);
        keyword.setHint("要盯的商品，如：AMD 9800X3D 盒装");
        keyword.setText(prefs().getString("keyword", WatchTargets.DEFAULT_KEYWORD));
        root.addView(keyword);

        // ① 三平台网页登录（授权只能在这里做）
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
                status.setText("请在下方面板完成登录（当前账号会保存在本机，只需一次）");
            });
            logins.addView(b, lp());
        }
        root.addView(logins);

        // ② 主按钮：开始抓取
        Button start = new Button(this);
        start.setText("开始抓取最低价");
        start.setOnClickListener(v -> {
            saveKeyword();
            try {
                startService(new Intent(this, PriceService.class).putExtra("now", true));
                status.setText("已开始后台抓取，约 10~20 秒；会自动每小时刷新");
                new android.os.Handler(getMainLooper()).postDelayed(this::load, 22000);
            } catch (Throwable t) {
                status.setText("启动抓取失败：" + t.getClass().getSimpleName());
            }
        });
        root.addView(start);

        // ③ 打开本地 App 核对（不用于授权）
        LinearLayout natives = new LinearLayout(this);
        natives.setOrientation(LinearLayout.HORIZONTAL);
        String[] nNames = {"京东App", "淘宝App", "拼多多App"};
        for (int i = 0; i < nNames.length; i++) {
            Button b = new Button(this);
            b.setText(nNames[i]);
            final int idx = i;
            b.setOnClickListener(v -> openNative(idx));
            natives.addView(b, lp());
        }
        root.addView(natives);

        Button hide = new Button(this);
        hide.setText("收起网页");
        hide.setOnClickListener(v -> {
            web.setVisibility(WebView.GONE);
            CookieManager.getInstance().flush();
            status.setText("登录态已保存");
        });
        root.addView(hide);

        status = new TextView(this);
        status.setPadding(0, 12, 0, 12);
        status.setText("第一次使用：三个平台各在下方网页登录一次 → 点「开始抓取最低价」");
        root.addView(status);

        result = new TextView(this);
        result.setTextSize(18f);
        result.setTextColor(Color.parseColor("#0F766E"));
        root.addView(result);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadsImagesAutomatically(false);
        s.setUserAgentString("Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36");
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            // 关键修复：拦掉 pinduoduo:// openapp.jdmobile:// taobao:// 之类的自定义 scheme
            // 否则页面会显示 ERR_UNKNOWN_URL_SCHEME
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleScheme(request.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleScheme(url);
            }
        });
        web.setVisibility(WebView.GONE);
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 900));

        setContentView(scroll);

        try { startService(new Intent(this, PriceService.class)); } catch (Throwable ignore) { }
        load();
    }

    private boolean handleScheme(String url) {
        if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("about:")) return false;
        // 页面想拉起原生 App：静默忽略，保持在网页里继续登录
        toastOnce("已拦截跳转：请在本页完成登录");
        return true;
    }

    private boolean toasted = false;
    private void toastOnce(String msg) {
        if (toasted) return;
        toasted = true;
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        new android.os.Handler(getMainLooper()).postDelayed(() -> toasted = false, 4000);
    }

    private void openNative(int idx) {
        String kw = keyword.getText().toString().trim();
        String url = idx == 0 ? WatchTargets.nativeJd() : idx == 1 ? WatchTargets.nativeTaobao(kw) : WatchTargets.nativePdd(kw);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "未安装对应 App", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "打开失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private SharedPreferences prefs() { return getSharedPreferences("pcwatch", MODE_PRIVATE); }

    private void saveKeyword() {
        prefs().edit().putString("keyword", keyword.getText().toString().trim()).apply();
    }

    private LinearLayout.LayoutParams lp() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private void load() {
        String raw = prefs().getString("lastResult", "");
        String time = prefs().getString("lastTime", "");
        if (raw == null || raw.isEmpty()) { result.setText("还没有抓取结果"); return; }
        try {
            JSONArray arr = new JSONArray(raw);
            Map<String, JSONObject> by = new LinkedHashMap<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                by.put(o.optString("platform"), o);
            }
            StringBuilder sb = new StringBuilder();
            String[] order = {"jd", "taobao", "pdd"};
            String[] label = {"京东", "淘宝", "拼多多"};
            for (int i = 0; i < order.length; i++) {
                JSONObject o = by.get(order[i]);
                if (o == null) { sb.append(label[i]).append("   未抓取\n"); continue; }
                if (o.optBoolean("buyable")) {
                    sb.append(label[i]).append("   ¥").append(o.optInt("price")).append("   ").append(o.optString("reason"));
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

    @Override protected void onResume() { super.onResume(); load(); }
}
