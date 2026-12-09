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
import com.pcwatch.app.engine.Categories;
import com.pcwatch.app.engine.Category;
import com.pcwatch.app.engine.CompareEngine;
import com.pcwatch.app.engine.DemoData;
import com.pcwatch.app.engine.Dimension;
import com.pcwatch.app.engine.Product;
import com.pcwatch.app.engine.SpecEngine;
import com.pcwatch.app.engine.SpecQuery;
import com.pcwatch.app.engine.Term;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 比价引擎（多品类 + 置信度）。
 * 输入关键词 → 自动识别品类 → 动态规格选择 → 品牌比价榜（含"需核实"标记）。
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
    private static final int GREEN = Color.parseColor("#1F9D6B");
    private static final int AMBER = Color.parseColor("#E08A00");

    private EditText input;
    private LinearLayout categoryBox, specBox, resultBox;
    private Category category = Categories.GPU;
    private final Map<String, String> selections = new LinkedHashMap<>();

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
        TextView searchTop = new TextView(this);
        searchTop.setText("检索");
        searchTop.setTextSize(13f);
        searchTop.setTextColor(TEAL);
        searchTop.setTypeface(Typeface.DEFAULT_BOLD);
        searchTop.setPadding(dp(8), dp(6), dp(8), dp(6));
        searchTop.setOnClickListener(v -> startActivity(new android.content.Intent(this, SearchActivity.class)));
        brandRow.addView(searchTop);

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
        scp.topMargin = dp(14);
        searchCard.setLayoutParams(scp);

        input = new EditText(this);
        input.setText("5060 Ti 16G");
        input.setTextSize(17f);
        input.setTextColor(INK);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("如 5060 Ti 16G / DDR5 6000 C32");
        searchCard.addView(input);

        // 品类区
        categoryBox = new LinearLayout(this);
        categoryBox.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cblp.topMargin = dp(12);
        searchCard.addView(categoryBox, cblp);

        // 规格区
        specBox = new LinearLayout(this);
        specBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        splp.topMargin = dp(6);
        searchCard.addView(specBox, splp);
        root.addView(searchCard);

        // 结果区
        resultBox = new LinearLayout(this);
        resultBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(20);
        root.addView(resultBox, rlp);

        setContentView(scroll);

        input.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { onKeywordChanged(); }
            public void afterTextChanged(android.text.Editable e) { }
        });

        onKeywordChanged();
    }

    // ── 关键词变化：识别品类 + 从关键词预填维度 ──
    private void onKeywordChanged() {
        String kw = input.getText().toString().trim();
        Category detected = Categories.detect(kw);
        if (detected != null) category = detected;

        // 从关键词预填：每个维度，若关键词命中某术语别名则选中
        selections.clear();
        String norm = SpecEngine.norm(kw);
        for (Dimension d : category.dims) {
            for (Term t : d.terms) {
                for (String a : t.aliases) {
                    if (norm.contains(SpecEngine.norm(a))) { selections.put(d.key, t.id); break; }
                }
                if (selections.containsKey(d.key)) break;
            }
        }

        renderCategory();
        renderSpecs();
        renderResults();
    }

    private void renderCategory() {
        categoryBox.removeAllViews();
        TextView cap = new TextView(this);
        cap.setText("品类：");
        cap.setTextSize(13f);
        cap.setTextColor(SUB);
        categoryBox.addView(cap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        for (final Category c : Categories.ALL) {
            categoryBox.addView(chip(c.name, c == category, v -> {
                category = c; selections.clear(); renderCategory(); renderSpecs(); renderResults();
            }), chipLp());
        }
    }

    private void renderSpecs() {
        specBox.removeAllViews();
        for (final Dimension d : category.dims) {
            // 维度标题
            TextView label = new TextView(this);
            label.setText(d.label + (d.hard ? "" : "（标题可能不写）"));
            label.setTextSize(12f);
            label.setTextColor(SUB);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            llp.topMargin = dp(10);
            specBox.addView(label, llp);

            // 该维度术语 chips + 不限
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = dp(6);
            specBox.addView(row, rlp);

            final String sel = selections.get(d.key);
            row.addView(chip("不限", sel == null, v -> {
                selections.remove(d.key); renderSpecs(); renderResults();
            }), chipLp());
            for (final Term t : d.terms) {
                row.addView(chip(t.label, t.id.equals(sel), v -> {
                    selections.put(d.key, t.id); renderSpecs(); renderResults();
                }), chipLp());
            }
        }
    }

    private void renderResults() {
        resultBox.removeAllViews();
        String kw = input.getText().toString().trim();
        if (kw.isEmpty()) return;

        SpecQuery q = new SpecQuery(category, kw, selections);
        List<Product> data = source();
        CompareEngine.Result r = CompareEngine.rank(data, q);

        TextView summary = new TextView(this);
        summary.setText("匹配 " + r.matched + " 条 · " + r.brands + " 个品牌"
                + (r.unverifiedCount > 0 ? " · " + r.unverifiedCount + " 条需核实规格" : ""));
        summary.setTextSize(12f);
        summary.setTextColor(SUB);
        summary.setGravity(Gravity.CENTER_HORIZONTAL);
        resultBox.addView(summary);

        if (r.quotes.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("没有匹配的商品\n试：5060 Ti 16G 或 DDR5 6000 C32");
            empty.setTextSize(14f);
            empty.setTextColor(SUB);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(30), 0, dp(30));
            resultBox.addView(empty);
            return;
        }

        boolean first = true;
        for (CompareEngine.Quote qt : r.quotes) {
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

        // 品牌 + 全网最低 + 价格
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

        // 置信度
        TextView conf = new TextView(this);
        boolean full = qt.match.fullyConfirmed();
        conf.setText(full ? "✓ " + qt.match.confidence() : "△ " + qt.match.confidence());
        conf.setTextSize(12f);
        conf.setTextColor(full ? GREEN : AMBER);
        conf.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(6);
        card.addView(conf, clp);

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
        buy.setOnClickListener(v -> toast("示例链接（接真实数据后跳转）：\n" + qt.link));
        card.addView(buy);

        return card;
    }

    // ── 数据源（接真实源只改这里） ──
    private List<Product> source() {
        if ("ram".equals(category.id)) return DemoData.ram6000c32();
        return DemoData.gpu5060ti();
    }

    private TextView chip(String text, boolean selected, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(13f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(8), dp(16), dp(8));
        t.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        t.setTextColor(selected ? TEAL : INK);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12));
        g.setColor(selected ? MINT : Color.WHITE);
        g.setStroke(dp(1), selected ? TEAL : LINE);
        t.setBackground(g);
        t.setOnClickListener(l);
        return t;
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        lp.topMargin = dp(4);
        return lp;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Throwable t) { return "?"; }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
