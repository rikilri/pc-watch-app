package com.pcwatch.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * 功能页（链接模式）：
 * 绑定商品链接 → 每小时抓详情页价格 → 大盘/曲线/各平台对比
 */
public class MainActivity extends Activity {

    private static final int BG = Color.parseColor("#FAFCFF");
    private static final int CARD = Color.WHITE;
    private static final int STROKE = Color.parseColor("#EAEEF6");
    private static final int PINK = Color.parseColor("#F76A96");
    private static final int BLUE = Color.parseColor("#3A5CC8");
    private static final int TEXT = Color.parseColor("#1A1C30");
    private static final int MUTED = Color.parseColor("#8A90A8");

    private ProductStore ps;
    private String current;          // product key
    private int range = 2;           // 0 年 1 月 2 周

    private LinearLayout chips;
    private TextView heroPrice, heroDelta, heroMeta, curveMeta, forecastText;
    private LinearLayout kpiRow, platformList;
    private SparkView spark;
    private Button[] tabs = new Button[3];

    private final Handler ui = new Handler(Looper.getMainLooper());
    private long lastSeen = 0;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ps = new ProductStore(this);
        try { buildUi(); } catch (Throwable t) { fallback(t); return; }
        List<ProductStore.Product> list = ps.all();
        if (!list.isEmpty()) select(list.get(0).key);
        try { startService(new Intent(this, PriceService.class)); } catch (Throwable ignore) { }
        autoFetchIfStale();
    }

    private void fallback(Throwable t) {
        TextView tv = new TextView(this);
        tv.setText("界面初始化失败：\n" + t);
        tv.setPadding(dp(20), dp(20), dp(20), dp(20));
        setContentView(tv);
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(26), dp(20), dp(30));
        scroll.addView(root);

        // 品牌行
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);

        LogoView mark = new LogoView(this);
        mark.setProgress(1f);
        mark.setShowBackground(false);
        brandRow.addView(mark, new LinearLayout.LayoutParams(dp(26), dp(26)));

        TextView brand = new TextView(this);
        brand.setText("好物盯盘");
        brand.setTextColor(TEXT);
        brand.setTextSize(19f);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = dp(8);
        brandRow.addView(brand, blp);
        brandRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        brandRow.addView(topAction("粘贴", v -> pasteLink()));
        brandRow.addView(topAction("刷新", v -> triggerFetch()));
        brandRow.addView(topAction("设置", v -> openSettings()));
        root.addView(brandRow);

        // 绑定商品胶囊
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(chips);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(14);
        root.addView(hs, hlp);

        // ① 大盘形势
        LinearLayout market = card("① 大盘形势");
        heroPrice = new TextView(this);
        heroPrice.setText("—");
        heroPrice.setTextColor(TEXT);
        heroPrice.setTextSize(38f);
        heroPrice.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        market.addView(heroPrice);

        heroDelta = new TextView(this);
        heroDelta.setText("尚未添加商品");
        heroDelta.setTextSize(13f);
        heroDelta.setTextColor(MUTED);
        market.addView(heroDelta);

        heroMeta = new TextView(this);
        heroMeta.setText("今日最低价");
        heroMeta.setTextSize(11f);
        heroMeta.setTextColor(MUTED);
        market.addView(heroMeta);

        kpiRow = new LinearLayout(this);
        kpiRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        klp.topMargin = dp(12);
        market.addView(kpiRow, klp);
        root.addView(market);

        // ② 价格曲线
        LinearLayout curve = card("② 价格曲线");
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"年度", "月度", "周度"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            Button b = pill(names[i], i == range);
            b.setOnClickListener(v -> { range = idx; refreshTabs(); render(); });
            tabs[i] = b;
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            tlp.rightMargin = dp(8);
            tabRow.addView(b, tlp);
        }
        curve.addView(tabRow);

        spark = new SparkView(this);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(90));
        slp.topMargin = dp(8);
        curve.addView(spark, slp);

        curveMeta = new TextView(this);
        curveMeta.setText("添加商品后开始记录");
        curveMeta.setTextSize(11f);
        curveMeta.setTextColor(MUTED);
        curve.addView(curveMeta);
        root.addView(curve);

        // ③ 下个周期形势
        LinearLayout forecast = card("③ 下个周期形势");
        forecastText = new TextView(this);
        forecastText.setText("累积 3 次抓取后给出判断");
        forecastText.setTextSize(14f);
        forecastText.setTextColor(TEXT);
        forecast.addView(forecastText);
        root.addView(forecast);

        // ④ 最低价商品
        LinearLayout lowest = card("④ 最低价商品");
        lowestRow(lowest, "厂家", "vendorValue");
        lowestRow(lowest, "型号", "modelValue");
        lowestRow(lowest, "容量 / 尺寸", "specValue");
        lowestRow(lowest, "最低平台", "bestValue");
        TextView hint = new TextView(this);
        hint.setText("直达商品页");
        hint.setTextSize(11f);
        hint.setTextColor(MUTED);
        LinearLayout.LayoutParams hlp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp2.topMargin = dp(8);
        lowest.addView(hint, hlp2);
        Button open = outlineButton("打开商品页");
        open.setOnClickListener(v -> openCurrent());
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
        olp.topMargin = dp(8);
        lowest.addView(open, olp);
        root.addView(lowest);

        // ⑤ 各平台对比
        LinearLayout platforms = card("⑤ 三平台比价");
        platformList = new LinearLayout(this);
        platformList.setOrientation(LinearLayout.VERTICAL);
        platforms.addView(platformList);
        root.addView(platforms);

        setContentView(scroll);
    }

    private TextView topAction(String text, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(MUTED);
        t.setTextSize(13f);
        t.setPadding(dp(9), dp(6), dp(9), dp(6));
        t.setOnClickListener(l);
        return t;
    }

    private LinearLayout card(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), STROKE);
        box.setBackground(bg);
        box.setPadding(dp(16), dp(14), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        box.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(PINK);
        t.setTextSize(12.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = dp(8);
        box.addView(t, tlp);
        return box;
    }

    private TextView kv;

    private void lowestRow(LinearLayout parent, String label, String tag) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(3), 0, dp(3));
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(MUTED);
        l.setTextSize(11.5f);
        row.addView(l, new LinearLayout.LayoutParams(dp(88), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView v = new TextView(this);
        v.setText("—");
        v.setTextColor(TEXT);
        v.setTextSize(13.5f);
        v.setTag(tag);
        row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row);
    }

    private Button pill(String text, boolean active) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12f);
        b.setTextColor(active ? Color.WHITE : MUTED);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(active ? PINK : Color.TRANSPARENT);
        bg.setCornerRadius(dp(15));
        if (!active) bg.setStroke(dp(1), STROKE);
        b.setBackground(bg);
        b.setPadding(dp(12), 0, dp(12), 0);
        return b;
    }

    private Button outlineButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13f);
        b.setTextColor(PINK);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.TRANSPARENT);
        bg.setStroke(dp(1), PINK);
        bg.setCornerRadius(dp(19));
        b.setBackground(bg);
        return b;
    }

    // ───────── 数据 ─────────
    private void select(String key) {
        current = key;
        renderChips();
        render();
    }

    private void renderChips() {
        chips.removeAllViews();
        for (final ProductStore.Product p : ps.all()) {
            Button b = pill(shortTitle(p), p.key.equals(current));
            b.setOnClickListener(v -> select(p.key));
            b.setOnLongClickListener(v -> { confirmRemove(p); return true; });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(32));
            lp.rightMargin = dp(8);
            chips.addView(b, lp);
        }
        Button plus = pill("＋ 粘贴链接", false);
        plus.setOnClickListener(v -> pasteLink());
        chips.addView(plus, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)));
    }

    private String shortTitle(ProductStore.Product p) {
        String t = p.title == null || p.title.isEmpty() ? pname(p.platform) + " " + p.itemId : p.title;
        return t.length() > 12 ? t.substring(0, 12) + "…" : t;
    }

    private void refreshTabs() {
        String[] names = {"年度", "月度", "周度"};
        for (int i = 0; i < tabs.length; i++) {
            boolean active = i == range;
            tabs[i].setText(names[i]);
            tabs[i].setTextColor(active ? Color.WHITE : MUTED);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(active ? PINK : Color.TRANSPARENT);
            bg.setCornerRadius(dp(15));
            if (!active) bg.setStroke(dp(1), STROKE);
            tabs[i].setBackground(bg);
        }
    }

    private ProductStore.Product cur() {
        for (ProductStore.Product p : ps.all()) if (p.key.equals(current)) return p;
        return null;
    }

    private void render() {
        ProductStore.Product p = cur();
        if (p == null) {
            heroPrice.setText("—");
            heroDelta.setText("点顶部「粘贴」添加商品链接");
            heroMeta.setText("今日最低价");
            spark.setValues(new float[0]);
            curveMeta.setText("添加商品后开始记录");
            forecastText.setText("累积 3 次抓取后给出判断");
            platformList.removeAllViews();
            fillKpi(0, 0, 0, 0);
            return;
        }

        heroPrice.setText(p.price > 0 ? "¥" + p.price : "—");
        long span = range == 0 ? 365L * 24 * 3600 * 1000 : range == 1 ? 30L * 24 * 3600 * 1000 : 7L * 24 * 3600 * 1000;
        List<long[]> hist = ps.history(p.key, System.currentTimeMillis() - span);
        List<long[]> all = ps.history(p.key, 0);

        if (p.price > 0 && !all.isEmpty()) {
            int prev = (int) all.get(all.size() - 1)[1];
            int d = p.price - prev;
            if (d == 0) { heroDelta.setText("较昨日持平"); heroDelta.setTextColor(MUTED); }
            else {
                heroDelta.setText((d < 0 ? "↓ ¥" + (-d) : "↑ ¥" + d) + " 较昨日");
                heroDelta.setTextColor(d < 0 ? PINK : Color.parseColor("#E4572E"));
            }
        } else {
            heroDelta.setText(p.at > 0 ? "尚未取到价格" : "等待首次抓取");
            heroDelta.setTextColor(MUTED);
        }
        String yAvg = all.isEmpty() ? "—" : ("¥" + all.get(0)[1]);
        heroMeta.setText(pname(p.platform) + " · 昨日均价 " + yAvg
                + " · " + (p.at > 0 ? timeText(p.at) : "未更新"));

        float[] series = new float[hist.size()];
        for (int i = 0; i < hist.size(); i++) series[i] = (float) hist.get(i)[1];
        spark.setValues(series);
        curveMeta.setText(rangeName(range) + "走势 · 已记录 " + all.size() + " 次"
                + (all.size() < 2 ? "（再抓 1 次成线）" : (isFlat(series) ? "（价格持平）" : "")));

        if (all.size() >= 3) {
            int first = (int) all.get(0)[1], last = (int) all.get(all.size() - 1)[1];
            float pct = first == 0 ? 0 : (last - first) * 100f / first;
            forecastText.setText((pct < -1 ? "下探中" : pct > 1 ? "上探中" : "横盘")
                    + String.format(java.util.Locale.US, " · 期间 %+.1f%%", pct)
                    + "\n依据已记录的 " + all.size() + " 次抓取估算");
        } else {
            forecastText.setText("累积 3 次抓取后给出判断（当前 " + all.size() + " 次）");
        }

        int withPrice = 0, weekLow = Integer.MAX_VALUE, weekHigh = 0, histLow = Integer.MAX_VALUE;
        long weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
        for (long[] pt : all) {
            int v = (int) pt[1];
            if (v > 0) withPrice++;
            if (v < histLow) histLow = v;
            if (pt[0] >= weekAgo) { if (v < weekLow) weekLow = v; if (v > weekHigh) weekHigh = v; }
        }
        fillKpi(weekLow, weekHigh, histLow, p.price);

        setTagText("vendorValue", vendorOf(p.title));
        setTagText("modelValue", p.title == null || p.title.isEmpty() ? "—" : p.title);
        setTagText("specValue", pname(p.platform) + " · ID " + p.itemId);
        setTagText("bestValue", p.price > 0 ? pname(p.platform) + " · ¥" + p.price : "未取到");

        // ⑤ 各平台对比：把已绑定商品按平台分组显示
        platformList.removeAllViews();
        List<ProductStore.Product> list = ps.all();
        int low = Integer.MAX_VALUE;
        for (ProductStore.Product q : list) if (q.price > 0 && q.price < low) low = q.price;
        String[] order = {"jd", "taobao", "pdd"};
        String[] label = {"京东", "淘宝", "拼多多"};
        for (int i = 0; i < order.length; i++) {
            ProductStore.Product hit = null;
            for (ProductStore.Product q : list) if (order[i].equals(q.platform)) { hit = q; break; }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(9), 0, dp(9));

            TextView n = new TextView(this);
            n.setText(label[i]);
            n.setTextColor(TEXT);
            n.setTextSize(14f);
            row.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView v = new TextView(this);
            if (hit == null) {
                v.setText("未绑定");
                v.setTextColor(MUTED);
                v.setTextSize(12f);
            } else if (hit.price > 0) {
                v.setText("¥" + hit.price);
                v.setTextColor(hit.price == low ? PINK : TEXT);
                v.setTypeface(Typeface.DEFAULT_BOLD);
                v.setTextSize(15f);
            } else {
                v.setText("未取到价");
                v.setTextColor(MUTED);
                v.setTextSize(12f);
            }
            row.addView(v);
            platformList.addView(row);

            if (i < order.length - 1) {
                View line = new View(this);
                line.setBackgroundColor(STROKE);
                platformList.addView(line, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
        }
    }

    private void fillKpi(int weekLow, int weekHigh, int histLow, int curPrice) {
        kpiRow.removeAllViews();
        kpiRow.setWeightSum(4f);
        addKpi("本周低点", weekLow == Integer.MAX_VALUE ? "—" : "¥" + weekLow);
        String amp = (weekLow > 0 && weekHigh > 0)
                ? String.format(java.util.Locale.US, "%.1f%%", (weekHigh - weekLow) * 100f / weekLow) : "—";
        addKpi("区间振幅", amp);
        addKpi("历史底价", histLow == Integer.MAX_VALUE ? "—" : "¥" + histLow);
        String gap = "—";
        if (curPrice > 0 && histLow < Integer.MAX_VALUE) {
            int d = curPrice - histLow;
            gap = d == 0 ? "已是底价" : "¥" + d;
        }
        addKpi("底价差价", gap);
    }

    private void addKpi(String label, String value) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(TEXT);
        v.setTextSize(15f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(MUTED);
        l.setTextSize(10.5f);
        col.addView(v);
        col.addView(l);
        kpiRow.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private void setTagText(String tag, String text) {
        View v = findViewWithTag(getWindow().getDecorView(), tag);
        if (v instanceof TextView) ((TextView) v).setText(text);
    }

    private View findViewWithTag(View root, String tag) {
        if (root == null) return null;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = findViewWithTag(g.getChildAt(i), tag);
                if (hit != null) return hit;
            }
        }
        return tag.equals(root.getTag()) ? root : null;
    }

    private boolean isFlat(float[] a) {
        for (int i = 1; i < a.length; i++) if (Math.abs(a[i] - a[0]) > 0.01f) return false;
        return true;
    }

    private String rangeName(int r) { return r == 0 ? "年度" : r == 1 ? "月度" : "周度"; }

    private String timeText(long at) {
        return new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US)
                .format(new java.util.Date(at));
    }

    private String vendorOf(String title) {
        if (title == null) return "—";
        String t = title.toLowerCase();
        if (t.contains("amd") || t.contains("ryzen") || t.contains("锐龙")) return "AMD";
        if (t.contains("intel") || t.contains("酷睿")) return "Intel";
        if (t.contains("nvidia") || t.contains("rtx") || t.contains("geforce")) return "NVIDIA";
        if (t.contains("ddr")) return "内存";
        if (t.contains("ssd") || t.contains("固态")) return "存储";
        return "—";
    }

    // ───────── 操作 ─────────
    private void pasteLink() {
        final EditText et = new EditText(this);
        et.setHint("粘贴商品链接或分享文字");
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setTextColor(TEXT);
        String clip = readClipboard();
        if (clip != null && Link.parse(clip) != null) et.setText(clip);

        new AlertDialog.Builder(this)
                .setTitle("绑定商品链接")
                .setMessage("支持京东 / 淘宝 / 拼多多商品链接；绑定后每小时自动抓这一件的价格")
                .setView(et)
                .setPositiveButton("绑定", (d, w) -> {
                    Link l = Link.parse(et.getText().toString());
                    if (l == null) { toast("没认出链接，请贴完整商品链接"); return; }
                    if (!ps.add(l)) { toast("这个商品已经绑定过了"); select(l.key); return; }
                    toast("已绑定 " + l.platformName() + " 商品 " + l.itemId);
                    select(l.key);
                    triggerFetch();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String readClipboard() {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    getSystemService(CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) return null;
            CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            return cs == null ? null : cs.toString();
        } catch (Throwable t) { return null; }
    }

    private void confirmRemove(final ProductStore.Product p) {
        new AlertDialog.Builder(this)
                .setTitle("移除商品")
                .setMessage("不再盯：" + shortTitle(p))
                .setPositiveButton("移除", (d, w) -> {
                    ps.remove(p.key);
                    List<ProductStore.Product> left = ps.all();
                    if (left.isEmpty()) { current = null; render(); renderChips(); }
                    else select(left.get(0).key);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void openCurrent() {
        ProductStore.Product p = cur();
        if (p == null) { toast("先绑定一个商品"); return; }
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(p.url))); }
        catch (Throwable t) { toast("打开失败：" + t.getMessage()); }
    }

    private void triggerFetch() {
        try {
            startService(new Intent(this, PriceService.class).putExtra("now", true));
            toast("已在后台抓取，约 20~40 秒");
            ui.postDelayed(this::render, 40000);
        } catch (Throwable t) { toast("启动失败"); }
    }

    private void openSettings() {
        final String[] items = {"每 30 分钟", "每 60 分钟", "每 120 分钟", "仅 WiFi 时抓取"};
        new AlertDialog.Builder(this).setTitle("设置")
                .setItems(items, (d, which) -> {
                    Store s = new Store(this);
                    if (which == 0) s.setIntervalMinutes(30);
                    if (which == 1) s.setIntervalMinutes(60);
                    if (which == 2) s.setIntervalMinutes(120);
                    if (which == 3) s.setWifiOnly(!s.wifiOnly());
                }).show();
    }

    private void autoFetchIfStale() {
        long last = 0;
        for (ProductStore.Product p : ps.all()) if (p.at > last) last = p.at;
        if (System.currentTimeMillis() - last < 5 * 60 * 1000L) return;
        if (ps.all().isEmpty()) return;
        try { startService(new Intent(this, PriceService.class).putExtra("now", true)); } catch (Throwable ignore) { }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    @Override protected void onResume() {
        super.onResume();
        try { android.webkit.CookieManager.getInstance().flush(); } catch (Throwable ignore) { }
        render();
        autoFetchIfStale();
        lastSeen = System.currentTimeMillis();
        ui.removeCallbacks(tick);
        ui.postDelayed(tick, 10000);
    }

    @Override protected void onPause() {
        super.onPause();
        ui.removeCallbacks(tick);
        try { android.webkit.CookieManager.getInstance().flush(); } catch (Throwable ignore) { }
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            render();
            ui.postDelayed(this, 10000);
        }
    };

    private String pname(String platform) {
        return "jd".equals(platform) ? "京东" : "taobao".equals(platform) ? "淘宝" : "拼多多";
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
