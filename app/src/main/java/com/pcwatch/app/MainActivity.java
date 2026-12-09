package com.pcwatch.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 主页：石墨黑 + 薄荷 + 几何卡片。
 * 六大板块（契约 spec/ui-contract.json）：
 * 商品选择器 / ① 大盘形势 / ② 价格曲线 / ③ 下个周期形势 / ④ 最低价商品 / ⑤ 三平台比价
 */
public class MainActivity extends Activity {

    private static final int BG = Color.parseColor("#FAFCFF");
    private static final int CARD = Color.parseColor("#FFFFFF");
    private static final int STROKE = Color.parseColor("#EAEEF6");
    private static final int MINT = Color.parseColor("#F76A96");
    private static final int TEAL = Color.parseColor("#3A5CC8");
    private static final int TEXT = Color.parseColor("#1A1C30");
    private static final int MUTED = Color.parseColor("#8A90A8");

    private Store store;
    private String current;

    private LinearLayout chipsRow;
    private TextView heroPrice, heroDelta, heroMeta;
    private LinearLayout kpiRow;
    private SparkView spark;
    private TextView curveMeta, forecastText, lowestVendor, lowestModel, lowestSpec, lowestSeller;
    private LinearLayout platformList;
    private LinearLayout sourceList;
    private TextView sourceHint;
    private TextView footNote;
    private Button[] rangeTabs = new Button[3];
    private int range = 2; // 0 年度 1 月度 2 周度

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        try { buildUi(); } catch (Throwable t) { fallback(t); return; }
        if (!store.disclaimerAccepted()) showDisclaimer();
        List<String> ps = store.products();
        select(ps.get(0));
        try { startService(new Intent(this, PriceService.class)); } catch (Throwable ignore) { }
        autoFetchIfStale();
    }

    private void fallback(Throwable t) {
        TextView tv = new TextView(this);
        tv.setText("界面初始化失败（已捕获）：\n" + t);
        tv.setTextColor(TEXT);
        tv.setBackgroundColor(BG);
        tv.setPadding(dp(24), dp(24), dp(24), dp(24));
        setContentView(tv);
    }

    // ───────────────────────── UI 构建 ─────────────────────────
    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(36));
        scroll.addView(root);

        // 顶部品牌行
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);

        LogoView mark = new LogoView(this);
        mark.setProgress(1f);
        mark.setShowBackground(false);
        brandRow.addView(mark, new LinearLayout.LayoutParams(dp(28), dp(28)));

        TextView brand = new TextView(this);
        brand.setText("好物盯盘");
        brand.setTextColor(TEXT);
        brand.setTextSize(20f);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLetterSpacing(0.1f);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = dp(10);
        brandRow.addView(brand, blp);

        View spacer = new View(this);
        brandRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView searchTop = new TextView(this);
        searchTop.setText("搜索");
        searchTop.setTextColor(MUTED);
        searchTop.setTextSize(13f);
        searchTop.setPadding(dp(10), dp(6), dp(10), dp(6));
        searchTop.setOnClickListener(v -> openSearch());
        brandRow.addView(searchTop);

        TextView refreshTop = new TextView(this);
        refreshTop.setText("刷新");
        refreshTop.setTextColor(MUTED);
        refreshTop.setTextSize(13f);
        refreshTop.setPadding(dp(10), dp(6), dp(10), dp(6));
        refreshTop.setOnClickListener(v -> triggerFetch());
        brandRow.addView(refreshTop);

        TextView settings = new TextView(this);
        settings.setText("设置");
        settings.setTextColor(MUTED);
        settings.setTextSize(13f);
        settings.setPadding(dp(10), dp(6), dp(10), dp(6));
        settings.setOnClickListener(v -> openSettings());
        brandRow.addView(settings);

        root.addView(brandRow);

        // 商品胶囊
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hl.topMargin = dp(16);
        hs.addView(chipsRow);
        root.addView(hs, hl);

        // ① 大盘形势
        LinearLayout market = card("① 大盘形势");
        heroPrice = new TextView(this);
        heroPrice.setText("—");
        heroPrice.setTextColor(TEXT);
        heroPrice.setTextSize(40f);
        heroPrice.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        market.addView(heroPrice);

        LinearLayout heroLine = new LinearLayout(this);
        heroLine.setOrientation(LinearLayout.HORIZONTAL);
        heroLine.setGravity(Gravity.CENTER_VERTICAL);
        heroDelta = new TextView(this);
        heroDelta.setText("较昨日 —");
        heroDelta.setTextSize(13f);
        heroDelta.setTextColor(MUTED);
        heroLine.addView(heroDelta);
        heroMeta = new TextView(this);
        heroMeta.setText("今日最低价");
        heroMeta.setTextSize(12f);
        heroMeta.setTextColor(MUTED);
        LinearLayout.LayoutParams hml = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hml.leftMargin = dp(12);
        heroLine.addView(heroMeta, hml);
        market.addView(heroLine);

        TextView yesterday = new TextView(this);
        yesterday.setText("昨日均价 —");
        yesterday.setTextSize(12f);
        yesterday.setTextColor(MUTED);
        LinearLayout.LayoutParams ylp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ylp.topMargin = dp(2);
        market.addView(yesterday, ylp);

        kpiRow = new LinearLayout(this);
        kpiRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        klp.topMargin = dp(14);
        market.addView(kpiRow, klp);
        root.addView(market);

        // ② 价格曲线
        LinearLayout curve = card("② 价格曲线");
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"年度", "月度", "周度"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            Button b = pill(names[i], i == range);
            b.setOnClickListener(v -> { range = idx; refreshTabs(); render(); });
            rangeTabs[i] = b;
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(32));
            plp.rightMargin = dp(8);
            tabs.addView(b, plp);
        }
        curve.addView(tabs);

        spark = new SparkView(this);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(96));
        slp.topMargin = dp(10);
        curve.addView(spark, slp);

        curveMeta = new TextView(this);
        curveMeta.setText("累积抓取后显示走势");
        curveMeta.setTextSize(12f);
        curveMeta.setTextColor(MUTED);
        LinearLayout.LayoutParams cml = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cml.topMargin = dp(6);
        curve.addView(curveMeta, cml);
        root.addView(curve);

        // ③ 下个周期形势
        LinearLayout forecast = card("③ 下个周期形势");
        forecastText = new TextView(this);
        forecastText.setText("依据最近价格动量估算（累积数据后生效）");
        forecastText.setTextSize(14f);
        forecastText.setTextColor(TEXT);
        forecast.addView(forecastText);
        root.addView(forecast);

        // ④ 最低价商品
        LinearLayout lowest = card("④ 最低价商品");
        lowestVendor = kvBlock(lowest, "厂家", "—");
        lowestModel = kvBlock(lowest, "型号", "—");
        lowestSpec = kvBlock(lowest, "容量 / 尺寸", "—");
        lowestSeller = kvBlock(lowest, "最低平台", "—");

        TextView linkHint = new TextView(this);
        linkHint.setText("直达商品页");
        linkHint.setTextSize(11f);
        linkHint.setTextColor(MUTED);
        LinearLayout.LayoutParams lhl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lhl.topMargin = dp(10);
        lowest.addView(linkHint, lhl);

        Button open = new Button(this);
        open.setText("打开商品页");
        open.setAllCaps(false);
        open.setTextColor(MINT);
        open.setTextSize(14f);
        GradientDrawable ob = new GradientDrawable();
        ob.setColor(Color.TRANSPARENT);
        ob.setStroke(dp(1), MINT);
        ob.setCornerRadius(dp(20));
        open.setBackground(ob);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
        olp.topMargin = dp(12);
        open.setOnClickListener(v -> openProductPage());
        lowest.addView(open, olp);
        root.addView(lowest);

        // ⑤ 三平台比价
        LinearLayout platforms = card("⑤ 三平台比价");
        platformList = new LinearLayout(this);
        platformList.setOrientation(LinearLayout.VERTICAL);
        platforms.addView(platformList);
        footNote = new TextView(this);
        footNote.setTextSize(11f);
        footNote.setTextColor(MUTED);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = dp(10);
        platforms.addView(footNote, flp);
        root.addView(platforms);

        // ⑥ 数据源状态（多源降级可视化）
        LinearLayout sources = card("⑥ 数据源状态");
        sourceList = new LinearLayout(this);
        sourceList.setOrientation(LinearLayout.VERTICAL);
        sources.addView(sourceList);
        sourceHint = new TextView(this);
        sourceHint.setTextSize(11f);
        sourceHint.setTextColor(MUTED);
        LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shlp.topMargin = dp(8);
        sources.addView(sourceHint, shlp);
        root.addView(sources);

        setContentView(scroll);
        fadeIn(root, 0);
    }

    /** 卡片容器：标题 + 圆角描边 */
    private LinearLayout card(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), STROKE);
        box.setBackground(bg);
        box.setPadding(dp(18), dp(16), dp(18), dp(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        box.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(MINT);
        t.setTextSize(13f);
        t.setLetterSpacing(0.06f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = dp(10);
        box.addView(t, tlp);
        return box;
    }

    /** 键值一行 */
    private TextView kvBlock(LinearLayout parent, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(4), 0, dp(4));
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(MUTED);
        l.setTextSize(12f);
        row.addView(l, new LinearLayout.LayoutParams(dp(96), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(TEXT);
        v.setTextSize(14f);
        row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row);
        return v;
    }

    /** 胶囊按钮 */
    private Button pill(String text, boolean active) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12.5f);
        b.setTextColor(active ? Color.WHITE : MUTED);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(active ? MINT : Color.TRANSPARENT);
        bg.setCornerRadius(dp(16));
        if (!active) bg.setStroke(dp(1), STROKE);
        b.setBackground(bg);
        b.setPadding(dp(14), 0, dp(14), 0);
        return b;
    }

    private void fadeIn(View root, int delay) {
        if (!(root instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) root;
        for (int i = 0; i < g.getChildCount(); i++) {
            View child = g.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(dp(14));
            child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(delay + i * 60L)
                    .setDuration(380)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    // ───────────────────────── 数据渲染 ─────────────────────────
    /** 数据源健康：绿/黄/红 + 最近成功时间 + 失败原因 */
    private void renderSources() {
        if (sourceList == null) return;
        sourceList.removeAllViews();
        SourceStatus ss = new SourceStatus(this);
        for (String src : SourceStatus.ALL) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, dp(8));

            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            int lv = ss.level(src);
            g.setColor(lv == 0 ? Color.parseColor("#22C55E")
                    : lv == 1 ? Color.parseColor("#F59E0B") : Color.parseColor("#EF4444"));
            dot.setBackground(g);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(8), dp(8));
            dlp.rightMargin = dp(8);
            row.addView(dot, dlp);

            TextView name = new TextView(this);
            name.setText(ss.label(src));
            name.setTextColor(TEXT);
            name.setTextSize(13.5f);
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView info = new TextView(this);
            long last = ss.lastOk(src);
            String t = last == 0 ? "从未成功" : android.text.format.DateFormat.format("HH:mm", last).toString();
            String r = ss.reason(src);
            info.setText(r.isEmpty() ? t : (t + " · " + (r.length() > 10 ? r.substring(0, 10) : r)));
            info.setTextSize(11f);
            info.setTextColor(MUTED);
            row.addView(info);

            sourceList.addView(row);
        }
        sourceHint.setText("任一源连续失败 3 次会自动降级到下一个源；全部失败时仍显示上次缓存");
    }

    private void renderChips() {
        chipsRow.removeAllViews();
        for (final String kw : store.products()) {
            boolean active = kw.equals(current);
            Button b = pill(kw.length() > 10 ? kw.substring(0, 10) + "…" : kw, active);
            b.setOnClickListener(v -> select(kw));
            b.setOnLongClickListener(v -> { confirmRemove(kw); return true; });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
            lp.rightMargin = dp(8);
            chipsRow.addView(b, lp);
        }
        Button plus = pill("＋", false);
        plus.setOnClickListener(v -> addProduct());
        chipsRow.addView(plus, new LinearLayout.LayoutParams(dp(48), dp(34)));
    }

    private void refreshTabs() {
        String[] names = {"年度", "月度", "周度"};
        for (int i = 0; i < rangeTabs.length; i++) {
            Button b = rangeTabs[i];
            boolean active = i == range;
            b.setTextColor(active ? Color.WHITE : MUTED);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(active ? MINT : Color.TRANSPARENT);
            bg.setCornerRadius(dp(16));
            if (!active) bg.setStroke(dp(1), STROKE);
            b.setBackground(bg);
        }
    }

    private void select(String kw) {
        current = kw;
        renderChips();
        render();
    }

    private void render() {
        JSONArray arr = store.resultOf(current);
        int low = Integer.MAX_VALUE;
        JSONObject lowRow = null;
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null || !o.optBoolean("buyable")) continue;
            int p = o.optInt("price");
            if (p > 0 && p < low) { low = p; lowRow = o; }
        }

        if (lowRow == null) {
            java.util.List<long[]> hist = store.history(current, 0);
            if (!hist.isEmpty()) {
                int lastP = (int) hist.get(hist.size() - 1)[1];
                heroPrice.setText("¥" + lastP);
                heroDelta.setText("本次未抓到 · 显示上次记录");
                heroDelta.setTextColor(MUTED);
                heroMeta.setText("上次抓取");
            } else {
                heroPrice.setText("—");
                heroDelta.setText("正在后台抓取，通常 30~60 秒");
                heroMeta.setText("今日最低价");
            }
        } else {
            heroPrice.setText("¥" + low);
            int prev = store.lastPrice(current, lowRow.optString("platform"));
            if (prev > 0 && prev != low) {
                int d = low - prev;
                heroDelta.setText((d < 0 ? "↓ ¥" + (-d) : "↑ ¥" + d) + "  较上次");
                heroDelta.setTextColor(d < 0 ? MINT : Color.parseColor("#F0A0A0"));
            } else {
                heroDelta.setText("与上次持平");
                heroDelta.setTextColor(MUTED);
            }
            heroMeta.setText("今日最低价 · " + lowRow.optString("platform"));
        }

        kpiRow.removeAllViews();
        kpiRow.setWeightSum(4f);
        java.util.List<long[]> all = store.history(current, 0);
        long weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
        int weekLow = Integer.MAX_VALUE, histLow = Integer.MAX_VALUE, weekHigh = 0;
        for (long[] pt : all) {
            int p2 = (int) pt[1];
            if (p2 < histLow) histLow = p2;
            if (pt[0] >= weekAgo) {
                if (p2 < weekLow) weekLow = p2;
                if (p2 > weekHigh) weekHigh = p2;
            }
        }
        int curPrice = low == Integer.MAX_VALUE ? 0 : low;
        if (weekLow == Integer.MAX_VALUE && curPrice > 0) { weekLow = curPrice; weekHigh = curPrice; }
        if (histLow == Integer.MAX_VALUE && curPrice > 0) histLow = curPrice;

        String amp = (weekLow > 0 && weekHigh > 0)
                ? String.format(java.util.Locale.US, "%.1f%%", (weekHigh - weekLow) * 100f / weekLow) : "—";
        String gap = (curPrice > 0 && histLow < Integer.MAX_VALUE) ? "¥" + (curPrice - histLow) : "—";
        kpi("本周低点", weekLow == Integer.MAX_VALUE ? "—" : "¥" + weekLow);
        kpi("区间振幅", amp);
        kpi("历史底价", histLow == Integer.MAX_VALUE ? "—" : "¥" + histLow);
        kpi("底价差价", gap);

        float[] series = historySeries(current);
        spark.setValues(series);
        String[] rn = {"年度", "月度", "周度"};
        int cnt = store.history(current, 0).size();
        String fetchState = store.lastTime();
        String meta = rn[range] + "走势 · 已记录 " + cnt + " 次抓取";
        if (cnt < 2) meta += "（再抓 " + (2 - cnt) + " 次成线）";
        if (fetchState != null && !fetchState.isEmpty()) meta += " · 最近更新 " + fetchState;
        curveMeta.setText(meta);

        if (series.length >= 2) {
            float first = series[0], last = series[series.length - 1];
            float pct = first == 0 ? 0 : (last - first) / first * 100f;
            forecastText.setText((pct < 0 ? "下探中" : pct > 0 ? "上探中" : "横盘")
                    + String.format(Locale.US, " · 期间 %+.1f%%", pct)
                    + "\n依据已记录的 " + all.size() + " 次抓取估算");
        } else {
            forecastText.setText("累积 2 次以上抓取后给出形势判断");
        }

        lowestVendor.setText(vendorOf(current));
        lowestModel.setText(current);
        lowestSpec.setText(specOf(current));
        lowestSeller.setText(lowRow == null ? "—"
                : lowRow.optString("name") + " · ¥" + low);

        platformList.removeAllViews();
        String[] order = {"jd", "taobao", "pdd"};
        String[] label = {"京东", "淘宝", "拼多多"};
        for (int i = 0; i < order.length; i++) {
            JSONObject o = null;
            for (int k = 0; arr != null && k < arr.length(); k++) {
                JSONObject t = arr.optJSONObject(k);
                if (t != null && order[i].equals(t.optString("platform"))) { o = t; break; }
            }
            platformList.addView(platformRow(label[i], o, low));
        }
        footNote.setText("数据时间 " + store.lastTime() + " · 每 " + store.intervalMinutes() + " 分钟自动刷新");
        renderSources();

        // 入场动画
        for (int i = 0; i < platformList.getChildCount(); i++) {
            View v = platformList.getChildAt(i);
            v.setAlpha(0f);
            v.animate().alpha(1f).setStartDelay(i * 70L).setDuration(300).start();
        }
    }

    private View platformRow(String name, JSONObject o, int low) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));

        TextView n = new TextView(this);
        n.setText(name);
        n.setTextColor(TEXT);
        n.setTextSize(15f);
        row.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView p = new TextView(this);
        if (o == null) {
            p.setText("未抓取");
            p.setTextColor(MUTED);
        } else if (o.optBoolean("buyable")) {
            String shop = o.optString("shop", "");
            if (!shop.isEmpty() && shop.length() > 18) shop = shop.substring(0, 18) + "…";
            p.setText("¥" + o.optInt("price") + (shop.isEmpty() ? "" : "\n" + shop));
            p.setTextColor(o.optInt("price") == low ? MINT : TEXT);
            p.setTypeface(Typeface.DEFAULT_BOLD);
        } else {
            p.setText(o.optString("reason"));
            p.setTextColor(MUTED);
            p.setTextSize(12f);
        }
        p.setTextSize(o != null && o.optBoolean("buyable") ? 16f : 12f);
        row.addView(p);

        if (o != null && o.optBoolean("buyable") && o.optInt("price") == low) {
            TextView badge = new TextView(this);
            badge.setText("最低");
            badge.setTextSize(10f);
            badge.setTextColor(Color.WHITE);
            GradientDrawable bd = new GradientDrawable();
            bd.setColor(MINT);
            bd.setCornerRadius(dp(8));
            badge.setBackground(bd);
            badge.setPadding(dp(6), dp(2), dp(6), dp(2));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.leftMargin = dp(8);
            row.addView(badge, blp);
        }
        return row;
    }

    private void kpi(String label, String value) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(TEXT);
        v.setTextSize(17f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(MUTED);
        l.setTextSize(11f);
        col.addView(v);
        col.addView(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        kpiRow.addView(col, lp);
    }

    // ───────────────────────── 数据辅助 ─────────────────────────
    /** 按区间取历史：range 0=年 1=月 2=周 */
    private float[] historySeries(String kw) {
        long span = range == 0 ? 365L * 24 * 3600 * 1000
                 : range == 1 ? 30L * 24 * 3600 * 1000
                 : 7L * 24 * 3600 * 1000;
        java.util.List<long[]> pts = store.history(kw, System.currentTimeMillis() - span);
        if (pts.size() >= 2) {
            float[] out = new float[pts.size()];
            for (int i = 0; i < pts.size(); i++) out[i] = (float) pts.get(i)[1];
            return out;
        }
        // 只有一个点（或没有）：用当前快照补一条，保证曲线不是空白
        JSONArray arr = store.resultOf(kw);
        int low = Integer.MAX_VALUE;
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optBoolean("buyable")) {
                int p = o.optInt("price");
                if (p > 0 && p < low) low = p;
            }
        }
        if (pts.size() == 1 && low != Integer.MAX_VALUE) {
            return new float[]{(float) pts.get(0)[1], (float) low};
        }
        if (low != Integer.MAX_VALUE) return new float[]{(float) low};
        return new float[0];
    }

    private String vendorOf(String kw) {
        String k = kw.toLowerCase();
        if (k.contains("x3d") || k.contains("ryzen")) return "AMD";
        if (k.contains("4070") || k.contains("4060") || k.contains("5070") || k.contains("5080")) return "NVIDIA 合作厂商";
        if (k.contains("ddr5")) return "金士顿 / 光威";
        if (k.contains("tiplus") || k.contains("990")) return "致态 / 三星";
        return "—";
    }

    private String specOf(String kw) {
        String k = kw.toLowerCase();
        if (k.contains("9800x3d")) return "8 核 16 线程 · 96MB 缓存 · AM5";
        if (k.contains("4070 super")) return "12GB GDDR6X · 192bit · 315mm";
        if (k.contains("ddr5")) return "32GB (16G×2) · DDR5-6000";
        if (k.contains("tiplus7100")) return "2TB · PCIe 4.0 · M.2 2280";
        return "—";
    }

    // ───────────────────────── 交互 ─────────────────────────
    /** 抓取结果健康检查：全失败时告诉用户原因，而不是让曲线空着 */
    private void reportFetchHealth() {
        JSONArray arr = store.resultOf(current);
        if (arr == null) return;
        int ok = 0;
        StringBuilder why = new StringBuilder();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            if (o.optBoolean("buyable")) ok++;
            else if (why.length() < 40) why.append(" · ").append(o.optString("reason"));
        }
        if (ok == 0) curveMeta.setText("三平台都没拿到价格" + why);
    }

    /** 进入页面自动抓一次；5 分钟内抓过则跳过，避免频繁打扰 */
    private void autoFetchIfStale() {
        long last = store.lastFetchAt();
        if (System.currentTimeMillis() - last < 5 * 60 * 1000L) return;
        try {
            startService(new Intent(this, PriceService.class).putExtra("now", true));
        } catch (Throwable ignore) { }
    }

    /** 后台抓完自动回显（每 15 秒看一次，有变化才重绘） */
    private final android.os.Handler uiTick = new android.os.Handler(android.os.Looper.getMainLooper());
    private long lastSeenAt = 0;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (current != null) {
                long at = store.lastFetchAt();
                if (at != lastSeenAt) {
                    lastSeenAt = at;
                    render();
                }
            }
            uiTick.postDelayed(this, 15000);
        }
    };

    private void triggerFetch() {
        try {
            startService(new Intent(this, PriceService.class).putExtra("now", true));
            Toast.makeText(this, "已开始抓取，约 30~60 秒", Toast.LENGTH_SHORT).show();
            new android.os.Handler(getMainLooper()).postDelayed(() -> { render(); reportFetchHealth(); }, 55000);
        } catch (Throwable t) {
            Toast.makeText(this, "启动失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /** 关键词 → 候选列表（离线知识库）→ 选中即加入盯盘 */
    private void openSearch() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));

        final EditText input = new EditText(this);
        input.setHint("输入型号关键词，如 9800X3D / 4070 / DDR5");
        input.setTextColor(TEXT);
        input.setTextSize(15f);
        box.addView(input);

        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(list);
        LinearLayout.LayoutParams svlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300));
        svlp.topMargin = dp(8);
        box.addView(sv, svlp);

        final android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setTitle("添加盯盘商品")
                .setView(box)
                .setNegativeButton("关闭", null)
                .create();

        final Runnable render = new Runnable() {
            @Override public void run() {
                list.removeAllViews();
                java.util.List<Kb.Item> hits = Kb.search(MainActivity.this, input.getText().toString(), 12);
                if (hits.isEmpty()) {
                    TextView t = new TextView(MainActivity.this);
                    t.setText("本地库里没有匹配项，可直接用这个关键词去平台搜");
                    t.setTextSize(12f);
                    t.setTextColor(MUTED);
                    list.addView(t);
                }
                for (final Kb.Item it : hits) {
                    TextView row = new TextView(MainActivity.this);
                    row.setText(it.name + "\n" + it.key + " · " + it.cat);
                    row.setTextSize(14f);
                    row.setTextColor(TEXT);
                    row.setPadding(dp(8), dp(10), dp(8), dp(10));
                    row.setOnClickListener(v -> {
                        store.addProduct(it.key);
                        select(it.key);
                        dlg.dismiss();
                        new android.os.Handler(getMainLooper()).postDelayed(() -> triggerFetch(), 400);
                    });
                    list.addView(row);
                    View line = new View(MainActivity.this);
                    line.setBackgroundColor(STROKE);
                    list.addView(line, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
                }
            }
        };

        input.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s1, int a, int b, int c) { }
            public void onTextChanged(CharSequence s1, int a, int b, int c) { render.run(); }
            public void afterTextChanged(android.text.Editable e) { }
        });
        render.run();
        dlg.show();
        input.requestFocus();
    }

    private void addProduct() {
        final EditText et = new EditText(this);
        et.setHint("商品关键词，如：RTX 4070 SUPER 金属大师");
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setTextColor(TEXT);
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

    private void openProductPage() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(WatchTargets.jdSearch(current))));
        } catch (Throwable t) {
            Toast.makeText(this, "打开失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openSettings() {
        final String[] items = {"每 30 分钟", "每 60 分钟", "每 120 分钟", "仅 WiFi 时抓取"};
        new AlertDialog.Builder(this).setTitle("设置")
                .setItems(items, (d, which) -> {
                    if (which == 0) store.setIntervalMinutes(30);
                    if (which == 1) store.setIntervalMinutes(60);
                    if (which == 2) store.setIntervalMinutes(120);
                    if (which == 3) store.setWifiOnly(!store.wifiOnly());
                    render();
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

    @Override protected void onResume() {
        super.onResume();
        try { android.webkit.CookieManager.getInstance().flush(); } catch (Throwable ignore) { }
        uiTick.removeCallbacks(tick);
        if (current != null) render();
        checkSessions();
        autoFetchIfStale();
        lastSeenAt = store.lastFetchAt();
        uiTick.removeCallbacks(tick);
        uiTick.postDelayed(tick, 15000);
    }

    /** 有过登录记录但现在掉线 → 回登录页补登 */
    private void checkSessions() {
        boolean dropped = false;
        for (String p : Auth.PLATFORMS) {
            boolean marked = Auth.markedLogin(this, p);
            boolean now = Auth.loggedIn(p);
            if (marked && !now && !"pdd".equals(p)) dropped = true;   // 拼多多靠 localStorage 探针，不在这里判
        }
        if (dropped && !isFinishing()) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("有平台登录已失效")
                    .setMessage("检测到登录状态掉线，需要重新登录才能继续抓价")
                    .setPositiveButton("去登录", (d, w) -> {
                        startActivity(new Intent(this, LoginActivity.class));
                        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                        finish();
                    })
                    .setNegativeButton("稍后", null)
                    .show();
        }
    }

    @Override protected void onPause() {
        super.onPause();
        try { android.webkit.CookieManager.getInstance().flush(); } catch (Throwable ignore) { }
        uiTick.removeCallbacks(tick);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
