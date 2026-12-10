package com.pcwatch.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.pcwatch.app.engine.Brands;
import com.pcwatch.app.engine.SearchResult;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 功能页：盘中形势（大盘 / 价格曲线 / 最低价商品）。
 * 数据源：京东联盟实时搜索（JdUnion），历史存本地 PriceHistory。
 */
public class MainActivity extends Activity {

    private static final int BG = Color.WHITE;
    private static final int INK = Color.parseColor("#152A25");
    private static final int SUB = Color.parseColor("#7C8B87");
    private static final int TEAL = Color.parseColor("#2E6B5E");
    private static final int MINT = Color.parseColor("#EDF4F1");
    private static final int CARD = Color.parseColor("#FAFBFC");
    private static final int LINE = Color.parseColor("#E0E6E4");
    private static final int GREEN = Color.parseColor("#1F9D6B");
    private static final int RED = Color.parseColor("#D64545");
    private static final int BORDER = Color.parseColor("#BFD5CE");

    private static final String[] CHIPS = {"9800X3D", "RTX4070S"};
    private String keyword = "9800X3D";

    private LinearLayout dataBox, chipsBox;
    private TextView titleView, subtitleView;

    private int range = 2; // 0 年 1 月 2 周

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(16), dp(18), dp(28));
        scroll.addView(root);

        // 品牌行
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        LogoView mark = new LogoView(this);
        mark.setProgress(1f);
        mark.setShowBackground(false);
        brandRow.addView(mark, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView brand = new TextView(this);
        brand.setText("  好物盯盘");
        brand.setTextSize(15f);
        brand.setTextColor(INK);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brandRow.addView(brand);
        brandRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView ver = new TextView(this);
        ver.setText("v" + versionName());
        ver.setTextSize(11f);
        ver.setTextColor(Color.parseColor("#B4B9C8"));
        brandRow.addView(ver);
        root.addView(brandRow);

        // ── 顶部搜索栏：细长胶囊（高 42dp，全宽，全圆角） ──
        LinearLayout searchBar = new LinearLayout(this);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(Color.parseColor("#F3F5F8"));
        sbg.setCornerRadius(dp(21));
        searchBar.setBackground(sbg);
        searchBar.setPadding(dp(16), 0, dp(14), 0);
        LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        sblp.topMargin = dp(12);
        searchBar.setLayoutParams(sblp);
        searchBar.setClickable(true);
        searchBar.setOnClickListener(v -> {
            startActivity(new Intent(this, SearchActivity.class));
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        });

        android.widget.ImageView mag = new android.widget.ImageView(this);
        mag.setImageResource(android.R.drawable.ic_menu_search);
        mag.setColorFilter(Color.parseColor("#9AA3B2"));
        LinearLayout.LayoutParams mlp2 = new LinearLayout.LayoutParams(dp(16), dp(16));
        mlp2.rightMargin = dp(9);
        searchBar.addView(mag, mlp2);

        TextView sHint = new TextView(this);
        sHint.setText("搜商品型号，如 9800X3D / RTX 4070");
        sHint.setTextSize(13.5f);
        sHint.setTextColor(Color.parseColor("#9AA3B2"));
        sHint.setSingleLine(true);
        searchBar.addView(sHint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView sGo = new TextView(this);
        sGo.setText("›");
        sGo.setTextSize(20f);
        sGo.setTextColor(Color.parseColor("#B6BDC9"));
        searchBar.addView(sGo);

        root.addView(searchBar);

        // 品类胶囊
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        chipsBox = new LinearLayout(this);
        chipsBox.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(chipsBox);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(14);
        root.addView(hs, hlp);

        // 标题
        titleView = new TextView(this);
        titleView.setTextSize(24f);
        titleView.setTextColor(INK);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(20);
        root.addView(titleView, tlp);

        subtitleView = new TextView(this);
        subtitleView.setTextSize(12f);
        subtitleView.setTextColor(SUB);
        subtitleView.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(6);
        root.addView(subtitleView, slp);

        // 数据区（动态重建）
        dataBox = new LinearLayout(this);
        dataBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(16);
        root.addView(dataBox, dlp);

        // 刷新
        TextView refresh = new TextView(this);
        refresh.setText("刷新");
        refresh.setTextSize(15f);
        refresh.setTextColor(TEAL);
        refresh.setTypeface(Typeface.DEFAULT_BOLD);
        refresh.setGravity(Gravity.CENTER);
        GradientDrawable rb = new GradientDrawable();
        rb.setColor(BG);
        rb.setCornerRadius(dp(22));
        rb.setStroke(dp(1), TEAL);
        refresh.setBackground(rb);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        rlp.topMargin = dp(18);
        refresh.setLayoutParams(rlp);
        refresh.setOnClickListener(v -> loadData());
        root.addView(refresh);

        setContentView(scroll);

        renderChips();
        loadData();
    }

    private void renderChips() {
        chipsBox.removeAllViews();
        for (final String c : CHIPS) {
            boolean on = c.equals(keyword);
            TextView chip = new TextView(this);
            chip.setText((on ? "✓  " : "") + c);
            chip.setTextSize(14f);
            chip.setTextColor(on ? TEAL : INK);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(16), dp(9), dp(16), dp(9));
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(12));
            g.setColor(on ? MINT : BG);
            g.setStroke(dp(1), on ? TEAL : LINE);
            chip.setBackground(g);
            chip.setOnClickListener(v -> { keyword = c; renderChips(); loadData(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(10);
            chipsBox.addView(chip, lp);
        }
    }

    private void loadData() {
        titleView.setText(keyword);
        subtitleView.setText("正在抓取…");

        JdUnion.search(this, keyword, (items, err) -> {
            if (err != null) {
                subtitleView.setText("抓取失败：" + err);
                renderEmpty();
                return;
            }
            if (items == null || items.isEmpty()) {
                subtitleView.setText("没有搜到结果");
                renderEmpty();
                return;
            }
            int low = Integer.MAX_VALUE;
            SearchResult best = null;
            for (SearchResult r : items) {
                if (r.price > 0 && r.price < low) { low = r.price; best = r; }
            }
            if (best == null) {
                subtitleView.setText("结果里没有有效价格");
                renderEmpty();
                return;
            }
            PriceHistory.append(this, keyword, best.price);
            render(items, best);
        });
    }

    private void render(List<SearchResult> items, SearchResult best) {
        dataBox.removeAllViews();
        subtitleView.setText("实时抓取 · " + hhmm(System.currentTimeMillis()) + " 更新 · 京东 " + items.size() + " 条");

        List<long[]> hist = PriceHistory.all(this, keyword);
        int cur = best.price;
        int prev = PriceHistory.prev(this, keyword);

        // ── 大盘形势 ──
        LinearLayout market = mintCard("大盘形势");
        market.addView(label("今日最低价"));

        TextView price = new TextView(this);
        price.setText("¥" + num(cur));
        price.setTextSize(30f);
        price.setTextColor(INK);
        price.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(4);
        market.addView(price, plp);

        CurveView spark = new CurveView(this);
        spark.setMini(true);
        float[] all = series(hist, 0);
        spark.setData(all, new String[0]);
        LinearLayout.LayoutParams sklp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        sklp.topMargin = dp(6);
        market.addView(spark, sklp);

        if (prev > 0) {
            int d = cur - prev;
            String txt = d == 0 ? "持平" : (d < 0 ? "−¥" + (-d) : "+¥" + d)
                    + " · " + String.format(Locale.US, "%+.1f%%", d * 100f / prev);
            market.addView(kv("较上次", txt, d < 0 ? GREEN : d > 0 ? RED : SUB));
        } else {
            market.addView(kv("较上次", "首次记录", SUB));
        }
        market.addView(kv("昨日均价", avgText(hist, 1), INK));
        market.addView(divider());

        long weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000;
        int wLow = Integer.MAX_VALUE, wHigh = 0, hLow = Integer.MAX_VALUE;
        for (long[] pt : hist) {
            int v = (int) pt[1];
            if (v < hLow) hLow = v;
            if (pt[0] >= weekAgo) { if (v < wLow) wLow = v; if (v > wHigh) wHigh = v; }
        }
        if (wLow == Integer.MAX_VALUE) { wLow = cur; wHigh = cur; }
        if (hLow == Integer.MAX_VALUE) hLow = cur;

        market.addView(kv("本周低点", "¥" + num(wLow), GREEN));
        String amp = wLow > 0 ? String.format(Locale.US, "%.1f%%", (wHigh - wLow) * 100f / wLow) : "—";
        market.addView(kv("区间振幅", amp, INK));
        market.addView(divider());
        market.addView(kv("历史底价", "¥" + num(hLow), INK));
        int gap = cur - hLow;
        market.addView(kv("底价差价", gap == 0 ? "已是底价" : "+¥" + gap, gap == 0 ? GREEN : INK));
        dataBox.addView(market);

        // ── 价格曲线 ──
        LinearLayout curve = plainCard();
        TextView ct = new TextView(this);
        ct.setText("价格曲线");
        ct.setTextSize(19f);
        ct.setTextColor(INK);
        ct.setTypeface(Typeface.DEFAULT_BOLD);
        ct.setGravity(Gravity.CENTER_HORIZONTAL);
        curve.addView(ct);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams tlpp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlpp.topMargin = dp(12);
        curve.addView(tabs, tlpp);
        String[] names = {"年度", "月度", "周度"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            boolean on = i == range;
            TextView tab = new TextView(this);
            tab.setText((on ? "✓ " : "") + names[i]);
            tab.setTextSize(14f);
            tab.setTextColor(on ? TEAL : INK);
            tab.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dp(18), dp(8), dp(18), dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(12));
            g.setColor(on ? MINT : BG);
            g.setStroke(dp(1), on ? TEAL : LINE);
            tab.setBackground(g);
            tab.setOnClickListener(v -> { range = idx; render(items, best); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            tabs.addView(tab, lp);
        }

        TextView unit = new TextView(this);
        unit.setText("单位：元");
        unit.setTextSize(12f);
        unit.setTextColor(SUB);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = dp(14);
        curve.addView(unit, ulp);

        long span = range == 0 ? 365L * 24 * 3600 * 1000 : range == 1 ? 30L * 24 * 3600 * 1000 : 7L * 24 * 3600 * 1000;
        List<long[]> pts = PriceHistory.get(this, keyword, System.currentTimeMillis() - span);
        float[] vals = series(pts, 0);
        String[] labels = new String[pts.size()];
        SimpleDateFormat f = new SimpleDateFormat("M/d", Locale.US);
        for (int i = 0; i < pts.size(); i++) labels[i] = f.format(new Date(pts.get(i)[0]));

        CurveView chart = new CurveView(this);
        chart.setData(vals, labels);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(200));
        clp.topMargin = dp(6);
        curve.addView(chart, clp);

        int rLow = cur, rHigh = cur;
        for (float v : vals) { if (v < rLow) rLow = (int) v; if (v > rHigh) rHigh = (int) v; }
        TextView rangeTxt = new TextView(this);
        rangeTxt.setText(names[range] + "区间 · ¥" + num(rLow) + "–¥" + num(rHigh)
                + (pts.size() < 2 ? "（再记录 " + (2 - pts.size()) + " 次成线）" : ""));
        rangeTxt.setTextSize(12.5f);
        rangeTxt.setTextColor(SUB);
        LinearLayout.LayoutParams rtlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rtlp.topMargin = dp(8);
        curve.addView(rangeTxt, rtlp);

        int first = vals.length > 0 ? (int) vals[0] : cur;
        float pct = first == 0 ? 0 : (cur - first) * 100f / first;
        curve.addView(kv("区间涨跌", String.format(Locale.US, "%+.1f%%", pct), pct < 0 ? GREEN : pct > 0 ? RED : INK));
        curve.addView(kv("起点", "¥" + num(first), INK));
        curve.addView(kv("最新", "¥" + num(cur), INK));
        curve.addView(divider());

        TextView trendLabel = new TextView(this);
        trendLabel.setText("下个周期形势");
        trendLabel.setTextSize(12.5f);
        trendLabel.setTextColor(SUB);
        curve.addView(trendLabel);

        String trend = pct < -1 ? "跌" : pct > 1 ? "涨" : "横盘";
        TextView trendView = new TextView(this);
        trendView.setText(trend);
        trendView.setTextSize(26f);
        trendView.setTextColor(pct < -1 ? GREEN : pct > 1 ? RED : SUB);
        trendView.setTypeface(Typeface.DEFAULT_BOLD);
        curve.addView(trendView);

        TextView trendNote = new TextView(this);
        trendNote.setText("依据已记录的 " + pts.size() + " 次抓取 · 区间 " + String.format(Locale.US, "%+.1f%%", pct));
        trendNote.setTextSize(12.5f);
        trendNote.setTextColor(SUB);
        curve.addView(trendNote);
        dataBox.addView(curve);

        // ── 最低价商品 ──
        LinearLayout lowest = outlineCard();
        LinearLayout lhead = new LinearLayout(this);
        lhead.setOrientation(LinearLayout.HORIZONTAL);
        TextView lt = new TextView(this);
        lt.setText("最低价商品");
        lt.setTextSize(19f);
        lt.setTextColor(INK);
        lt.setTypeface(Typeface.DEFAULT_BOLD);
        lhead.addView(lt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView live = new TextView(this);
        live.setText("实时抓取");
        live.setTextSize(11.5f);
        live.setTextColor(SUB);
        lhead.addView(live);
        lowest.addView(lhead);

        TextView b = new TextView(this);
        b.setText(Brands.of(best.title) == null ? "—" : Brands.of(best.title));
        b.setTextSize(17f);
        b.setTextColor(INK);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(12);
        lowest.addView(b, blp);

        TextView m = new TextView(this);
        m.setText(best.title);
        m.setTextSize(15f);
        m.setTextColor(INK);
        m.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(8);
        lowest.addView(m, mlp);

        LinearLayout spec = new LinearLayout(this);
        spec.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        splp.topMargin = dp(8);
        TextView sk = new TextView(this);
        sk.setText("容量 / 尺寸");
        sk.setTextSize(13f);
        sk.setTextColor(SUB);
        spec.addView(sk, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sv = new TextView(this);
        sv.setText(best.shop);
        sv.setTextSize(13f);
        sv.setTextColor(INK);
        sv.setGravity(Gravity.END);
        spec.addView(sv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
        lowest.addView(spec, splp);

        lowest.addView(divider());
        TextView hint = new TextView(this);
        hint.setText("点一行直达该型号 · 京东 / 淘宝 / 拼多多");
        hint.setTextSize(12.5f);
        hint.setTextColor(SUB);
        lowest.addView(hint);

        LinearLayout prow = new LinearLayout(this);
        prow.setOrientation(LinearLayout.HORIZONTAL);
        prow.setGravity(Gravity.CENTER_VERTICAL);
        prow.setPadding(0, dp(12), 0, dp(12));
        LinearLayout pcol = new LinearLayout(this);
        pcol.setOrientation(LinearLayout.VERTICAL);
        TextView pn = new TextView(this);
        pn.setText("京东 · 最低");
        pn.setTextSize(14.5f);
        pn.setTextColor(INK);
        pn.setTypeface(Typeface.DEFAULT_BOLD);
        pcol.addView(pn);
        TextView ps = new TextView(this);
        ps.setText(best.shop);
        ps.setTextSize(11.5f);
        ps.setTextColor(SUB);
        pcol.addView(ps);
        prow.addView(pcol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView pp = new TextView(this);
        pp.setText("¥" + num(best.price));
        pp.setTextSize(15.5f);
        pp.setTextColor(INK);
        prow.addView(pp);
        TextView arrow = new TextView(this);
        arrow.setText("  ›");
        arrow.setTextSize(16f);
        arrow.setTextColor(SUB);
        prow.addView(arrow);
        prow.setOnClickListener(v -> open(best.link));
        lowest.addView(prow);

        lowest.addView(outlineBtn("直达商品页", () -> open(best.link)));
        lowest.addView(outlineBtn("复制链接", () -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("link", best.link));
            toast("已复制链接");
        }));

        TextView note = new TextView(this);
        note.setText("有该型号详情页就直达；没有则落到「型号 + 规格」的精确搜索");
        note.setTextSize(11.5f);
        note.setTextColor(SUB);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(10);
        lowest.addView(note, nlp);

        TextView foot = new TextView(this);
        foot.setText("京东 " + items.size() + " 条 · 最低 ¥" + num(best.price) + " · " + hhmm(System.currentTimeMillis()));
        foot.setTextSize(11.5f);
        foot.setTextColor(SUB);
        lowest.addView(foot);
        dataBox.addView(lowest);
    }

    private void renderEmpty() {
        dataBox.removeAllViews();
        TextView t = new TextView(this);
        t.setText("暂无数据 · 点下方刷新重试");
        t.setTextSize(13f);
        t.setTextColor(SUB);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(40), 0, dp(40));
        dataBox.addView(t);
    }

    // ── 视觉零件 ──
    private LinearLayout mintCard(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(MINT);
        g.setCornerRadius(dp(18));
        box.setBackground(g);
        box.setPadding(dp(18), dp(16), dp(18), dp(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        box.setLayoutParams(lp);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(17f);
        t.setTextColor(INK);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = dp(8);
        box.addView(t, tlp);
        return box;
    }

    private LinearLayout plainCard() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(dp(18));
        box.setBackground(g);
        box.setPadding(dp(16), dp(18), dp(16), dp(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        box.setLayoutParams(lp);
        return box;
    }

    private LinearLayout outlineCard() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(BG);
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), BORDER);
        box.setBackground(g);
        box.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        box.setLayoutParams(lp);
        return box;
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12.5f);
        t.setTextColor(SUB);
        return t;
    }

    private LinearLayout kv(String key, String value, int valueColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(7), 0, dp(7));
        TextView k = new TextView(this);
        k.setText(key);
        k.setTextSize(13.5f);
        k.setTextColor(SUB);
        row.addView(k, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(13.5f);
        v.setTextColor(valueColor);
        v.setGravity(Gravity.END);
        row.addView(v);
        return row;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(Color.parseColor("#DDE6E2"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(4);
        v.setLayoutParams(lp);
        return v;
    }

    private TextView outlineBtn(String text, Runnable onClick) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(14f);
        b.setTextColor(TEAL);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(BG);
        g.setCornerRadius(dp(14));
        g.setStroke(dp(1), TEAL);
        b.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> onClick.run());
        return b;
    }

    // ── 工具 ──
    private float[] series(List<long[]> hist, int unused) {
        float[] out = new float[hist.size()];
        for (int i = 0; i < hist.size(); i++) out[i] = (float) hist.get(i)[1];
        return out;
    }

    private String avgText(List<long[]> hist, int daysAgo) {
        long from = System.currentTimeMillis() - (daysAgo + 1) * 24L * 3600 * 1000;
        long to = System.currentTimeMillis() - daysAgo * 24L * 3600 * 1000;
        long sum = 0; int n = 0;
        for (long[] pt : hist) {
            if (pt[0] >= from && pt[0] < to) { sum += pt[1]; n++; }
        }
        return n > 0 ? "¥" + num((int) (sum / n)) : "—";
    }

    private String num(int v) { return String.format(Locale.US, "%,d", v); }
    private String hhmm(long t) { return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(t)); }

    private void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))); }
        catch (Throwable t) { toast("跳转失败"); }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Throwable t) { return "?"; }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
