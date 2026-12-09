package com.pcwatch.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.pcwatch.app.engine.Brands;
import com.pcwatch.app.engine.CompareEngine;
import com.pcwatch.app.engine.DemoData;
import com.pcwatch.app.engine.Product;
import com.pcwatch.app.engine.SpecEngine;
import com.pcwatch.app.engine.SpecQuery;

import java.util.List;

/**
 * 比价引擎（壳子 + 假数据）。
 * 输入关键词 → 选规格 → 三平台品牌比价榜 → 全网最低 + 购买链接。
 * 当前数据来自 DemoData，接真实数据源时替换 source() 一处即可。
 */
public class MainActivity extends Activity {

    private static final int BG = Color.WHITE;
    private static final int INK = Color.parseColor("#152A25");
    private static final int SUB = Color.parseColor("#7C8B87");
    private static final int TEAL = Color.parseColor("#2E6B5E");
    private static final int MINT = Color.parseColor("#EDF4F1");
    private static final int LINE = Color.parseColor("#E6EAEF");
    private static final int GOLD = Color.parseColor("#C77A1A");
    private static final int GOLDBG = Color.parseColor("#FFF4E2");

    private EditText input;
    private LinearLayout resultBox;
    private String specChoice = "16g";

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

        // 标题
        TextView title = new TextView(this);
        title.setText("比价引擎");
        title.setTextSize(23f);
        title.setTextColor(INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(18);
        root.addView(title, tlp);

        TextView sub = new TextView(this);
        sub.setText("输入型号 → 选规格 → 三平台品牌比价");
        sub.setTextSize(12f);
        sub.setTextColor(SUB);
        sub.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(6);
        root.addView(sub, slp);

        // 搜索框
        LinearLayout searchCard = new LinearLayout(this);
        searchCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable sg = new GradientDrawable();
        sg.setColor(MINT);
        sg.setCornerRadius(dp(16));
        searchCard.setBackground(sg);
        searchCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams scp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scp.topMargin = dp(18);
        searchCard.setLayoutParams(scp);

        input = new EditText(this);
        input.setText("5060 Ti");
        input.setTextSize(18f);
        input.setTextColor(INK);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("输入型号，如 5060 Ti / 9800X3D");
        searchCard.addView(input);

        // 规格选择
        LinearLayout specRow = new LinearLayout(this);
        specRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srp.topMargin = dp(12);
        specRow.setLayoutParams(srp);
        specRow.addView(specChip("16G", "16g"), chipLp());
        specRow.addView(specChip("8G", "8g"), chipLp());
        specRow.addView(specChip("不限显存", ""), chipLp());
        searchCard.addView(specRow);

        // 比价按钮
        TextView go = new TextView(this);
        go.setText("开始比价");
        go.setTextSize(16f);
        go.setTextColor(Color.WHITE);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        go.setGravity(Gravity.CENTER);
        go.setPadding(0, dp(14), 0, dp(14));
        GradientDrawable gbg = new GradientDrawable();
        gbg.setColor(TEAL);
        gbg.setCornerRadius(dp(14));
        go.setBackground(gbg);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = dp(14);
        go.setLayoutParams(glp);
        go.setOnClickListener(v -> runCompare());
        searchCard.addView(go);
        root.addView(searchCard);

        // 结果区
        resultBox = new LinearLayout(this);
        resultBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(20);
        root.addView(resultBox, rlp);

        setContentView(scroll);
        runCompare();
    }

    // ── 规格 chip ──
    private TextView specChip(String label, final String val) {
        final TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(13.5f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(18), dp(9), dp(18), dp(9));
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setOnClickListener(v -> {
            specChoice = val;
            // 简单起见：刷新整个结果，不单独维护 chip 状态
            runCompare();
        });
        refreshChipStyle(t, val);
        return t;
    }

    private void refreshChipStyle(TextView t, String val) {
        boolean on = val.equals(specChoice);
        t.setTextColor(on ? TEAL : INK);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12));
        g.setColor(on ? MINT : Color.WHITE);
        g.setStroke(dp(1), on ? TEAL : LINE);
        t.setBackground(g);
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(10);
        return lp;
    }

    // ── 比价执行 ──
    private void runCompare() {
        resultBox.removeAllViews();
        String kw = input.getText().toString().trim();
        if (kw.isEmpty()) { toast("先输入型号"); return; }

        SpecQuery q = SpecQuery.of(kw);
        if ("16g".equals(specChoice)) q = q.require("16g").exclude("8g");
        else if ("8g".equals(specChoice)) q = q.require("8g").exclude("16g");
        // 空 = 不限

        List<Product> data = source();  // ← 接真实数据源时只改这里
        CompareEngine.Result r = CompareEngine.rank(data, q);

        if (r.quotes.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("没有匹配「" + kw + "」" + ("16g".equals(specChoice) ? " · 16G" : "") + " 的商品\n（示例数据里试「5060 Ti」）");
            empty.setTextSize(14f);
            empty.setTextColor(SUB);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(30), 0, dp(30));
            resultBox.addView(empty);
            return;
        }

        // 摘要
        TextView summary = new TextView(this);
        summary.setText("匹配 " + r.matched + " 条 · 识别 " + r.brands + " 个品牌 · " + kw);
        summary.setTextSize(12f);
        summary.setTextColor(SUB);
        summary.setGravity(Gravity.CENTER_HORIZONTAL);
        resultBox.addView(summary);

        boolean first = true;
        for (final CompareEngine.Quote qt : r.quotes) {
            resultBox.addView(quoteCard(qt, first));
            first = false;
        }
    }

    private LinearLayout quoteCard(final CompareEngine.Quote qt, boolean lowest) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(lowest ? GOLDBG : MINT);
        g.setCornerRadius(dp(16));
        g.setStroke(dp(1), lowest ? GOLD : LINE);
        card.setBackground(g);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        card.setLayoutParams(lp);

        // 品牌 + 最低标记
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView b = new TextView(this);
        b.setText(qt.brand);
        b.setTextSize(17f);
        b.setTextColor(INK);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (lowest) {
            TextView tag = new TextView(this);
            tag.setText("★ 全网最低");
            tag.setTextSize(12f);
            tag.setTextColor(GOLD);
            tag.setTypeface(Typeface.DEFAULT_BOLD);
            top.addView(tag);
        }
        TextView price = new TextView(this);
        price.setText("¥" + qt.price);
        price.setTextSize(19f);
        price.setTextColor(lowest ? GOLD : INK);
        price.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(price);
        card.addView(top);

        // 平台 + 店铺
        TextView meta = new TextView(this);
        meta.setText(Brands.platformName(qt.platform) + " · " + qt.shop + " · 该品牌 " + qt.count + " 条");
        meta.setTextSize(12f);
        meta.setTextColor(SUB);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(6);
        card.addView(meta, mlp);

        // 购买按钮
        TextView buy = new TextView(this);
        buy.setText("去购买  ›");
        buy.setTextSize(13.5f);
        buy.setTextColor(Color.WHITE);
        buy.setGravity(Gravity.CENTER);
        buy.setPadding(0, dp(10), 0, dp(10));
        GradientDrawable bg2 = new GradientDrawable();
        bg2.setColor(TEAL);
        bg2.setCornerRadius(dp(12));
        buy.setBackground(bg2);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(10);
        buy.setLayoutParams(blp);
        buy.setOnClickListener(v -> toast("示例链接（接真实数据后跳转购买页）：\n" + qt.link));
        card.addView(buy);

        return card;
    }

    // ── 数据源（当前为假数据，接真实源只改这里） ──
    private List<Product> source() {
        return DemoData.gpu5060ti();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Throwable t) { return "?"; }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
