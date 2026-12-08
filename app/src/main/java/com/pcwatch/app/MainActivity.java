package com.pcwatch.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 最小壳：内嵌 WebView 登录京东网页版 → 抓到 Cookie → POST 给自己的价格服务。
 * 之后价格由服务端后台抓取，登录失效时这里会提示重新登录。
 */
public class MainActivity extends Activity {

    private static final String PREF = "pcwatch";
    // 静态数据地址（jsDelivr CDN）；备用：https://raw.githubusercontent.com/rikilri/pc-watch-app/main/data/prices.json
    private static final String DEFAULT_BASE = "https://cdn.jsdelivr.net/gh/rikilri/pc-watch-app@main/data/prices.json";
    private static final String SKU = "100147630258";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private EditText baseUrl;
    private TextView status;
    private TextView result;
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        baseUrl = new EditText(this);
        baseUrl.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        baseUrl.setHint("价格服务地址，如 http://192.168.1.100:8788");
        baseUrl.setText(prefs().getString("base", DEFAULT_BASE));
        root.addView(baseUrl, rowParams());

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        Button login = new Button(this);
        login.setText("打开京东登录");
        login.setOnClickListener(v -> {
            saveBase();
            web.loadUrl("https://m.jd.com");
            setStatus("请在上方网页里登录京东，登录成功后点「保存登录态」");
        });

        Button save = new Button(this);
        save.setText("保存登录态");
        save.setOnClickListener(v -> {
            saveBase();
            String cookie = CookieManager.getInstance().getCookie("https://m.jd.com");
            if (cookie == null || cookie.isEmpty()) {
                setStatus("还没拿到 Cookie：先在上面登录京东，再点这里");
                return;
            }
            setStatus("正在把登录态交给价格服务…");
            postCookie(cookie);
        });

        Button openItem = new Button(this);
        openItem.setText("打开商品页");
        openItem.setOnClickListener(v -> {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://item.jd.com/" + SKU + ".html"));
                startActivity(i);
                setStatus("在打开的页面里看价格，长按复制或记下来，回来点「读剪贴板补价」");
            } catch (Exception e) {
                setStatus("打开失败：" + e.getMessage());
            }
        });

        Button readClip = new Button(this);
        readClip.setText("读剪贴板补价");
        readClip.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            CharSequence cs = cm != null ? cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0
                    ? cm.getPrimaryClip().getItemAt(0).coerceToText(this) : null : null;
            if (cs == null) { setStatus("剪贴板是空的"); return; }
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("[¥￥]?\\s*(\\d{3,6})(?:\\.\\d{1,2})?\\s*元?").matcher(cs.toString());
            if (!m.find()) { setStatus("剪贴板里没找到价格数字"); return; }
            int price = Integer.parseInt(m.group(1));
            prefs().edit().putInt("manualPrice", price).putLong("manualAt", System.currentTimeMillis()).apply();
            setStatus("已记录手动价 ¥" + price + "（仅本机）");
            runOnUiThread(() -> result.setText(result.getText() + "\n手动补价   ¥" + price + "  ← 本机"));
        });

        Button refresh = new Button(this);
        refresh.setText("刷新价格");
        refresh.setOnClickListener(v -> {
            saveBase();
            fetchQuote();
        });

        buttons.addView(openItem, weightParams());
        buttons.addView(readClip, weightParams());
        buttons.addView(login, weightParams());
        buttons.addView(save, weightParams());
        buttons.addView(refresh, weightParams());
        root.addView(buttons);

        status = new TextView(this);
        status.setText("先填价格服务地址 → 打开京东登录 → 保存登录态");
        status.setPadding(0, 16, 0, 16);
        root.addView(status, rowParams());

        result = new TextView(this);
        result.setTextSize(20f);
        result.setTextColor(Color.parseColor("#0F766E"));
        result.setPadding(0, 8, 0, 16);
        root.addView(result, rowParams());

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUserAgentString(s.getUserAgentString());
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient());
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private LinearLayout.LayoutParams rowParams() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams weightParams() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREF, MODE_PRIVATE);
    }

    private void saveBase() {
        prefs().edit().putString("base", baseUrl.getText().toString().trim()).apply();
    }

    private String base() {
        String b = prefs().getString("base", DEFAULT_BASE);
        return b.endsWith("/") ? b.substring(0, b.length() - 1) : b;
    }

    private void setStatus(String text) {
        ui.post(() -> status.setText(text));
    }

    private void postCookie(String cookie) {
        new Thread(() -> {
            try {
                URL url = new URL(base() + "/login?platform=jd");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                try (OutputStream os = c.getOutputStream()) {
                    os.write(cookie.getBytes(StandardCharsets.UTF_8));
                }
                int code = c.getResponseCode();
                setStatus(code == 200 ? "登录态已保存，正在拉价格…" : "保存失败 HTTP " + code);
                if (code == 200) fetchQuote();
            } catch (Exception e) {
                setStatus("保存失败：" + e.getMessage());
            }
        }).start();
    }

    private void fetchQuote() {
        new Thread(() -> {
            try {
                String body = fetchText(base());
                JSONObject root = new JSONObject(body);
                org.json.JSONArray arr = root.optJSONArray("items");
                JSONObject item = null;
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    if (SKU.equals(o.optString("sku"))) { item = o; break; }
                }
                final CharSequence shown;
                if (item == null) {
                    shown = "还没抓到数据，稍后再试";
                } else {
                    android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(item.optString("name"));
                    org.json.JSONArray ps = item.optJSONArray("platforms");
                    if (ps != null && ps.length() > 0) {
                        for (int i = 0; i < ps.length(); i++) {
                            JSONObject p = ps.getJSONObject(i);
                            String name = p.optString("name");
                            int price = p.optInt("price");
                            String src = sourceLabel(p.optString("source"));
                            long mins = minutesSince(p.optString("observedAt"));
                            String age = humanAge(mins);
                            String line = "\n" + name + "   ¥" + price + "   " + src + " · " + age;
                            int start = sb.length();
                            sb.append(line);
                            if (i == 0) sb.append("  ← 最低");
                            int color = ageColor(mins);
                            if (color != 0) {
                                sb.setSpan(new android.text.style.ForegroundColorSpan(color), start, sb.length(),
                                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            }
                        }
                    } else {
                        sb.append("\n暂无可买价格：").append(item.optString("reason"));
                        if (!item.isNull("lastGoodPrice")) sb.append("\n上次价格 ¥").append(String.valueOf(item.optInt("lastGoodPrice")));
                    }
                    shown = sb;
                }
                prefs().edit().putString("lastText", shown.toString()).putString("lastAt", root.optString("updatedAt")).apply();
                JSONObject health = root.optJSONObject("health");
                String status = health == null ? "" : health.optString("status");
                String warn = "ok".equals(status) || status.isEmpty()
                        ? ""
                        : (("fail".equals(status) ? "\n⚠ 数据源连续失败，价格可能已过期" : "\n⚠ 数据源异常，价格可能不是最新"));
                ui.post(() -> result.setText(shown + warn));
                setStatus("数据时间 " + root.optString("updatedAt"));
            } catch (Exception e) {
                // 断网/数据源未就绪：显示上次结果，绝不留白屏
                String cached = prefs().getString("lastText", "");
                String at = prefs().getString("lastAt", "");
                if (!cached.isEmpty()) {
                    final String shown = cached;
                    ui.post(() -> result.setText(shown));
                    setStatus("离线显示上次结果（" + at + "）· " + e.getMessage());
                } else {
                    setStatus("拉取失败：" + e.getMessage());
                }
            }
        }).start();
    }

    private static String sourceLabel(String src) {
        if ("union".equals(src)) return "官方接口";
        if ("public_api".equals(src)) return "公开接口";
        if ("page_parse".equals(src)) return "页面解析";
        if ("user_report".equals(src)) return "用户上报";
        return "未知来源";
    }

    /** 距 observedAt 多少分钟；解析失败返回 -1 */
    private static long minutesSince(String iso) {
        if (iso == null || iso.isEmpty()) return -1;
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", java.util.Locale.US);
            java.util.Date d = f.parse(iso.replace("Z", "+00:00"));
            return (System.currentTimeMillis() - d.getTime()) / 60000L;
        } catch (Exception e) {
            return -1;
        }
    }

    private static String humanAge(long mins) {
        if (mins < 0) return "时间未知";
        if (mins < 1) return "刚刚";
        if (mins < 60) return mins + " 分钟前";
        if (mins < 1440) return (mins / 60) + " 小时前";
        return (mins / 1440) + " 天前";
    }

    /** 超过 24 小时橙色、超过 72 小时红色，其余用默认色 */
    private static int ageColor(long mins) {
        if (mins < 0) return 0xFFB88000;
        if (mins >= 72 * 60) return 0xFFC63E30;
        if (mins >= 24 * 60) return 0xFFB88000;
        return 0;
    }

    private String fetchText(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(25000);
        c.setRequestProperty("accept", "application/json");
        int code = c.getResponseCode();
        if (code != 200) throw new Exception("HTTP " + code);
        return readAll(c.getInputStream());
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
