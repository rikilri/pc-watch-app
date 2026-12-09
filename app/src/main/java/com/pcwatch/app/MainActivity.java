package com.pcwatch.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 功能页「壳子」：只还原布局与视觉，不含任何抓取/存储逻辑。
 * 数据全部为设计稿示例值，接真实数据源时替换 setXxx 即可。
 */
public class MainActivity extends Activity {

    private static final int BG = Color.WHITE;
    private static final int INK = Color.parseColor("#152A25");
    private static final int SUB = Color.parseColor("#7C8B87");
    private static final int TEAL = Color.parseColor("#2E6B5E");
    private static final int MINT = Color.parseColor("#EDF4F1");
    private static final int LINE = Color.parseColor("#E6EAEF");
    private static final int GREEN = Color.parseColor("#1F9D6B");

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(14), dp(18), dp(24));
        scroll.addView(root);

        // 顶部品牌行（插件已下线，不再显示「插件内容」）
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);

        LogoView mark = new LogoView(this);
        mark.setProgress(1f);
        mark.setShowBackground(false);
        brandRow.addView(mark, new LinearLayout.LayoutParams(dp(24), dp(24)));

        TextView brandName = new TextView(this);
        brandName.setText("  好物盯盘");
        brandName.setTextSize(15f);
        brandName.setTextColor(INK);
        brandName.setTypeface(Typeface.DEFAULT_BOLD);
        brandRow.addView(brandName);
        brandRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView ver = new TextView(this);
        ver.setText("v" + versionName());
        ver.setTextSize(11f);
        ver.setTextColor(Color.parseColor("#B4B9C8"));
        brandRow.addView(ver);
        root.addView(brandRow);

        // 品类胶囊
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(chips);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(14);
        root.addView(hs, hlp);

        chips.addView(chip("✓  9800X3D", true), chipLp());
        chips.addView(chip("RTX4070S", false), chipLp());

        // 标题
        TextView title = new TextView(this);
        title.setText("锐龙 7 9800X3D");
        title.setTextSize(25f);
        title.setTextColor(INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(22);
        root.addView(title, tlp);

        TextView sub = new TextView(this);
        sub.setText("每 12 秒抓一次 · 23:09 更新");
        sub.setTextSize(12f);
        sub.setTextColor(SUB);
        sub.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(8);
        root.addView(sub, slp);

        // ── 大盘形势 ──
        LinearLayout market = mintCard("大盘形势");
        market.addView(label("今日最低价"));

        TextView price = new TextView(this);
        price.setText("¥2,879");
        price.setTextSize(30f);
        price.setTextColor(INK);
        price.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(4);
        market.addView(price, plp);

        CurveView spark = new CurveView(this);
        LinearLayout.LayoutParams sklp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64));
        sklp.topMargin = dp(2);
        market.addView(spark, sklp);

        market.addView(kv("较昨日", "−¥20 · −0.7%", GREEN));
        market.addView(kv("昨日均价", "¥2,899", INK));
        market.addView(divider());
        market.addView(kv("本周低点", "¥2,879", GREEN));
        market.addView(kv("区间振幅", "2.1%", INK));
        market.addView(divider());
        market.addView(kv("历史底价", "¥2,760", INK));
        market.addView(kv("底价差价", "+¥119", INK));
        root.addView(market);

        // ── 价格曲线 ──
        LinearLayout curve = plainCard("价格曲线");
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setGravity(Gravity.CENTER_HORIZONTAL);
        tabs.addView(tab("年度", false), tabLp());
        tabs.addView(tab("月度", false), tabLp());
        tabs.addView(tab("✓ 周度", true), tabLp());
        curve.addView(tabs);

        curve.addView(label2("单位：元"));

        CurveView chart = new CurveView(this);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(210));
        clp.topMargin = dp(6);
        curve.addView(chart, clp);

        TextView range = new TextView(this);
        range.setText("本周最低价 · ¥2,879–¥2,940");
        range.setTextSize(12.5f);
        range.setTextColor(SUB);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(6);
        curve.addView(range, rlp);

        curve.addView(kv("区间涨跌", "−2.1%", GREEN));
        curve.addView(kv("起点", "¥2,940", INK));
        curve.addView(kv("最新", "¥2,879", INK));
        curve.addView(divider());

        curve.addView(label("下周形势"));
        TextView trend = new TextView(this);
        trend.setText("跌");
        trend.setTextSize(26f);
        trend.setTextColor(GREEN);
        trend.setTypeface(Typeface.DEFAULT_BOLD);
        curve.addView(trend);

        TextView trendNote = new TextView(this);
        trendNote.setText("看跌 64% · 弱势延续，尚未见止跌");
        trendNote.setTextSize(12.5f);
        trendNote.setTextColor(SUB);
        LinearLayout.LayoutParams tnlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tnlp.topMargin = dp(2);
        curve.addView(trendNote, tnlp);
        root.addView(curve);

        // ── 最低价商品 ──
        LinearLayout lowest = outlineCard();
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        TextView lt = new TextView(this);
        lt.setText("最低价商品");
        lt.setTextSize(19f);
        lt.setTextColor(INK);
        lt.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(lt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView live = new TextView(this);
        live.setText("实时抓取");
        live.setTextSize(11.5f);
        live.setTextColor(SUB);
        head.addView(live);
        lowest.addView(head);

        TextView brand = new TextView(this);
        brand.setText("AMD");
        brand.setTextSize(17f);
        brand.setTextColor(INK);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(14);
        lowest.addView(brand, blp);

        TextView model = new TextView(this);
        model.setText("Ryzen 7 9800X3D 盒装");
        model.setTextSize(15.5f);
        model.setTextColor(INK);
        model.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(10);
        lowest.addView(model, mlp);

        LinearLayout spec = new LinearLayout(this);
        spec.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        splp.topMargin = dp(10);
        TextView specKey = new TextView(this);
        specKey.setText("容量 / 尺寸");
        specKey.setTextSize(13f);
        specKey.setTextColor(SUB);
        spec.addView(specKey, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView specVal = new TextView(this);
        specVal.setText("8 核 16 线程 · 104MB 3D V-Cache · AM5 · 盒装正式版");
        specVal.setTextSize(13f);
        specVal.setTextColor(INK);
        specVal.setGravity(Gravity.END);
        spec.addView(specVal, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f));
        lowest.addView(spec, splp);

        lowest.addView(divider());

        TextView hint = new TextView(this);
        hint.setText("点一行直达该型号 · 京东 / 淘宝 / 拼多多");
        hint.setTextSize(12.5f);
        hint.setTextColor(SUB);
        LinearLayout.LayoutParams htlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        htlp.topMargin = dp(10);
        lowest.addView(hint, htlp);

        lowest.addView(platformRow("京东 · 最低", "AMD 京东自营旗舰店 ……", "¥2,879"));
        lowest.addView(outlineBtn("↗  直达商品页"));
        lowest.addView(outlineBtn("⧉  复制链接"));

        TextView note = new TextView(this);
        note.setText("有该型号详情页就直达；没有则落到「型号 + 规格」的精确搜索");
        note.setTextSize(11.5f);
        note.setTextColor(SUB);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(12);
        lowest.addView(note, nlp);

        TextView foot = new TextView(this);
        foot.setText("1/1 家有货已核验 · 23:41 · 抓取未成功：返回里没有可用的平台报价");
        foot.setTextSize(11.5f);
        foot.setTextColor(SUB);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = dp(10);
        lowest.addView(foot, flp);
        root.addView(lowest);

        // ── 刷新 ──
        Button refresh = new Button(this);
        refresh.setAllCaps(false);
        refresh.setText("↻  刷新");
        refresh.setTextSize(15f);
        refresh.setTextColor(TEAL);
        GradientDrawable rb = new GradientDrawable();
        rb.setColor(Color.WHITE);
        rb.setCornerRadius(dp(22));
        rb.setStroke(dp(1), TEAL);
        refresh.setBackground(rb);
        LinearLayout.LayoutParams rflp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        rflp.topMargin = dp(16);
        root.addView(refresh, rflp);

        setContentView(scroll);
    }

    // ── 视觉零件 ──
    private TextView chip(String text, boolean selected) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14f);
        t.setTextColor(selected ? TEAL : INK);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(9), dp(16), dp(9));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12));
        g.setColor(selected ? MINT : Color.WHITE);
        g.setStroke(dp(1), selected ? TEAL : LINE);
        t.setBackground(g);
        return t;
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(10);
        return lp;
    }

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
        lp.topMargin = dp(20);
        box.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(17f);
        t.setTextColor(INK);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = dp(10);
        box.addView(t, tlp);
        return box;
    }

    private LinearLayout plainCard(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#FAFBFC"));
        g.setCornerRadius(dp(18));
        box.setBackground(g);
        box.setPadding(dp(16), dp(18), dp(16), dp(18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        box.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(19f);
        t.setTextColor(INK);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = dp(14);
        box.addView(t, tlp);
        return box;
    }

    private LinearLayout outlineCard() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.WHITE);
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), Color.parseColor("#BFD5CE"));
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

    private TextView label2(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(12f);
        t.setTextColor(SUB);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        t.setLayoutParams(lp);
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

    private TextView tab(String text, boolean selected) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14f);
        t.setTextColor(selected ? TEAL : INK);
        t.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(18), dp(8), dp(18), dp(8));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12));
        g.setColor(selected ? MINT : Color.WHITE);
        g.setStroke(dp(1), selected ? TEAL : LINE);
        t.setBackground(g);
        return t;
    }

    private LinearLayout.LayoutParams tabLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        return lp;
    }

    private LinearLayout platformRow(String name, String shop, String price) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView n = new TextView(this);
        n.setText(name);
        n.setTextSize(14.5f);
        n.setTextColor(INK);
        n.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(n);
        TextView s = new TextView(this);
        s.setText(shop);
        s.setTextSize(11.5f);
        s.setTextColor(SUB);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(2);
        col.addView(s, slp);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView p = new TextView(this);
        p.setText(price);
        p.setTextSize(15.5f);
        p.setTextColor(INK);
        row.addView(p);

        TextView arrow = new TextView(this);
        arrow.setText("  ›");
        arrow.setTextSize(16f);
        arrow.setTextColor(SUB);
        row.addView(arrow);
        return row;
    }

    private Button outlineBtn(String text) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextSize(14f);
        b.setTextColor(TEAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.WHITE);
        g.setCornerRadius(dp(14));
        g.setStroke(dp(1), TEAL);
        b.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Throwable t) { return "?"; }
    }
}
