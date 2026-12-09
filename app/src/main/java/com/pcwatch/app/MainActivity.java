package com.pcwatch.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/**
 * 顶部点选商品 → 下面内容立即联动。
 * 首次启动先弹免责说明；三平台登录放在「登录」按钮里，只在需要时用。
 */
public class MainActivity extends Activity {

    private Store store;
    private LinearLayout chips;
    private TextView body;
    private TextView head;
    private WebView web;
    private String current;
    private LinearLayout sections;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        try { buildUi(); } catch (Throwable t) { fallback(t); return; }
        if (!store.disclaimerAccepted()) showDisclaimer();
        select(store.products().get(0));
        try { startService(new Intent(this, PriceService.class)); } catch (Throwable ignore) { }
    }

    private void fallback(Throwable t) {
        TextView tv = new TextView(this);
        tv.setText("界面初始化失败（已捕获）：\n" + t);
        tv.setPadding(24, 24, 24, 24);
        setContentView(tv);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        scroll.addView(root);

        // 顶部：品牌标题 + 商品胶囊
        TextView brand = new TextView(this);
        brand.setText("好物盯盘");
        brand.setTextSize(24f);
        brand.setTextColor(Color.parseColor("#0F766E"));
        brand.setTypeface(brand.getTypeface(), android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = 8;
        root.addView(brand, blp);

        head = new TextView(this);
        head.setTextSize(22f);
        root.addView(head);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(chips);
        root.addView(hs);

        // ── 内容区：严格按 spec/ui-contract.json 的六个板块渲染 ──
        sections = new LinearLayout(this);
        sections.setOrientation(LinearLayout.VERTICAL);
        root.addView(sections);

        body = new TextView(this);
        body.setTextSize(17f);
        body.setTextColor(Color.parseColor("#1A1C1E"));
        body.setPadding(0, 16, 0, 16);
        root.addView(body);

        // 操作
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(btn("抓取", v -> triggerFetch()), lp());
        row1.addView(btn("打开商品页", v -> openProductPage()), lp());
        row1.addView(btn("添加商品", v -> addProduct()), lp());
        root.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.addView(btn("登录三平台", v -> openLogin()), lp());
        row2.addView(btn("设置", v -> openSettings()), lp());
        root.addView(row2);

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
                return !(u.startsWith("http") || u.startsWith("about:"));   // 拦掉 pinduoduo:// 等
            }
        });
        web.setVisibility(WebView.GONE);
        root.addView(web, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 900));

        setContentView(scroll);
    }

    private Button btn(String text, android.view.View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout.LayoutParams lp() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private void renderChips() {
        chips.removeAllViews();
        for (final String kw : store.products()) {
            Button b = new Button(this);
            b.setText(kw.length() > 12 ? kw.substring(0, 12) + "…" : kw);
            b.setTextSize(13f);
            b.setOnClickListener(v -> select(kw));
            b.setOnLongClickListener(v -> { confirmRemove(kw); return true; });
            chips.addView(b);
        }
    }

    private void select(String kw) {
        current = kw;
        head.setText(kw);
        renderChips();
        renderBody();
    }

    /** 按契约渲染：选择器(顶部已有) → 大盘 → 曲线 → 下周期 → 最低价商品 → 三平台比价 */
    private void renderSections() {
        sections.removeAllViews();
        JSONArray arr = store.resultOf(current);
        int low = Integer.MAX_VALUE;
        JSONObject lowRow = null;
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null || !o.optBoolean("buyable")) continue;
            int p = o.optInt("price");
            if (p > 0 && p < low) { low = p; lowRow = o; }
        }
        String priceText = lowRow == null ? "—" : "¥" + low;
        String lowestName = lowRow == null ? "—" : lowRow.optString("name");

        sections.addView(card("① 大盘形势",
                "今日最低价   " + priceText + "\n"
              + "较昨日 / 昨日均价   " + lastDelta() + "\n"
              + "本周低点 / 区间振幅   " + weekStats() + "\n"
              + "历史底价 / 底价差价   " + histStats()));

        sections.addView(card("② 价格曲线（年度 / 月度 / 周度）",
                curveLine()));

        sections.addView(card("③ 下个周期形势", forecastLine()));

        sections.addView(card("④ 最低价商品",
                "厂家   " + vendorOf(current) + "\n"
              + "型号   " + current + "\n"
              + "容量 / 尺寸   " + specOf(current) + "\n"
              + "最低平台   " + lowestName + " · " + priceText + "\n"
              + "直达商品页   点下方「打开商品页」"));

        StringBuilder sb = new StringBuilder();
        String[] order = {"jd", "taobao", "pdd"};
        String[] label = {"京东", "淘宝", "拼多多"};
        for (int i = 0; i < order.length; i++) {
            JSONObject o = null;
            for (int k = 0; arr != null && k < arr.length(); k++) {
                JSONObject t = arr.optJSONObject(k);
                if (t != null && order[i].equals(t.optString("platform"))) { o = t; break; }
            }
            sb.append(label[i]).append("   ");
            if (o == null) sb.append("未抓取");
            else if (o.optBoolean("buyable")) {
                sb.append("¥").append(o.optInt("price"));
                if (o.optInt("price") == low) sb.append("   ← 最低");
                sb.append("\n         ").append(o.optString("reason"));
            } else sb.append("——   ").append(o.optString("reason"));
            sb.append('\n');
        }
        sb.append("\n数据时间 ").append(store.lastTime())
          .append(" · 每 ").append(store.intervalMinutes()).append(" 分钟自动刷新");
        sections.addView(card("⑤ 三平台比价", sb.toString()));
    }

    private android.view.View card(String title, String content) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(Color.parseColor("#F2F6F5"));
        box.setPadding(20, 16, 20, 16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 10, 0, 10);
        box.setLayoutParams(lp);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15f);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setTextColor(Color.parseColor("#0F766E"));
        box.addView(t);
        TextView c = new TextView(this);
        c.setText(content);
        c.setTextSize(15f);
        box.addView(c);
        return box;
    }

    private String lastDelta() { return "—"; }
    private String weekStats() { return "—"; }
    private String histStats() { return "—"; }
    private String curveLine() {
        JSONArray arr = store.resultOf(current);
        if (arr == null) return "尚无历史数据（每次抓取会累积）";
        return "最近一次：¥" + lowestOf(arr) + " · 历史曲线将在累积 3 次后显示";
    }
    private int lowestOf(JSONArray arr) {
        int low = Integer.MAX_VALUE;
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optBoolean("buyable")) {
                int p = o.optInt("price");
                if (p > 0 && p < low) low = p;
            }
        }
        return low == Integer.MAX_VALUE ? 0 : low;
    }
    private String forecastLine() { return "依据最近价格动量估算（累积数据后生效）"; }
    private String vendorOf(String kw) {
        if (kw.toLowerCase().contains("9800x3d") || kw.toLowerCase().contains("7800x3d")) return "AMD";
        if (kw.toLowerCase().contains("4070") || kw.toLowerCase().contains("4060")) return "NVIDIA 合作厂商";
        if (kw.toLowerCase().contains("ddr5")) return "金士顿 / 光威";
        return "—";
    }
    private String specOf(String kw) {
        if (kw.toLowerCase().contains("9800x3d")) return "8 核 16 线程 · 96MB 缓存 · AM5";
        if (kw.toLowerCase().contains("4070")) return "12GB GDDR6X · 192bit";
        if (kw.toLowerCase().contains("ddr5")) return "32GB (16G×2) · DDR5";
        return "—";
    }

    private void renderBody() {
        renderSections();
        JSONArray arr = store.resultOf(current);
        StringBuilder sb = new StringBuilder();
        if (arr == null) {
            sb.append("还没有数据\n\n点「抓取」开始（首次请先点「登录三平台」各登录一次）");
        } else {
            int low = Integer.MAX_VALUE;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (o.optBoolean("buyable")) {
                    int p = o.optInt("price");
                    if (p > 0 && p < low) low = p;
                }
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String name = o.optString("name");
                if (o.optBoolean("buyable")) {
                    int p = o.optInt("price");
                    sb.append(name).append("   ¥").append(p);
                    if (p == low) sb.append("   ← 最低");
                    sb.append("   ").append(o.optString("reason"));
                } else {
                    sb.append(name).append("   ——   ").append(o.optString("reason"));
                }
                sb.append('\n');
            }
            sb.append("\n数据时间 ").append(store.lastTime())
              .append(" · 每 ").append(store.intervalMinutes()).append(" 分钟自动刷新");
        }
        body.setText(sb.toString());
    }

    private void triggerFetch() {
        try {
            startService(new Intent(this, PriceService.class).putExtra("now", true));
            Toast.makeText(this, "已开始抓取，约 30~60 秒", Toast.LENGTH_SHORT).show();
            new android.os.Handler(getMainLooper()).postDelayed(this::renderBody, 60000);
        } catch (Throwable t) {
            Toast.makeText(this, "启动失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /** 直达商品页（按平台搜索结果打开） */
    private void openProductPage() {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(WatchTargets.jdSearch(current)));
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "打开失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void addProduct() {
        final EditText et = new EditText(this);
        et.setHint("商品关键词，如：RTX 4070 SUPER 金属大师");
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this).setTitle("添加商品").setView(et)
                .setPositiveButton("添加", (d, w) -> {
                    String kw = et.getText().toString().trim();
                    if (!kw.isEmpty()) { store.addProduct(kw); select(kw); }
                })
                .setNegativeButton("取消", null).show();
    }

    private void confirmRemove(final String kw) {
        new AlertDialog.Builder(this).setTitle("移除商品")
                .setMessage("不再盯盘：" + kw)
                .setPositiveButton("移除", (d, w) -> {
                    store.removeProduct(kw);
                    select(store.products().get(0));
                }).setNegativeButton("取消", null).show();
    }

    private void openLogin() {
        final String[] items = {"登录京东", "登录淘宝", "登录拼多多"};
        new AlertDialog.Builder(this).setTitle("选择要登录的平台")
                .setItems(items, (d, which) -> {
                    web.setVisibility(WebView.VISIBLE);
                    web.loadUrl(WatchTargets.LOGIN[which][1]);
                    Toast.makeText(this, "登录后点返回键回到本页即可", Toast.LENGTH_LONG).show();
                }).show();
    }

    private void openSettings() {
        final String[] items = {"每 30 分钟", "每 60 分钟", "每 120 分钟", "仅 WiFi 时抓取"};
        new AlertDialog.Builder(this).setTitle("设置")
                .setItems(items, (d, which) -> {
                    if (which == 0) store.setIntervalMinutes(30);
                    if (which == 1) store.setIntervalMinutes(60);
                    if (which == 2) store.setIntervalMinutes(120);
                    if (which == 3) store.setWifiOnly(!store.wifiOnly());
                    renderBody();
                }).show();
    }

    private void showDisclaimer() {
        new AlertDialog.Builder(this)
                .setTitle("使用前请知悉")
                .setMessage("1. 价格获取发生在你的设备上，使用你自己的账号与网络。\n"
                        + "2. 请自行遵守各平台的用户协议。\n"
                        + "3. 本应用不上传任何数据，所有记录只保存在本机。\n"
                        + "4. 价格仅供参考，以下单页面为准。")
                .setPositiveButton("我已知悉", (d, w) -> store.acceptDisclaimer())
                .setCancelable(false).show();
    }

    @Override protected void onResume() { super.onResume(); if (current != null) renderBody(); }
}
