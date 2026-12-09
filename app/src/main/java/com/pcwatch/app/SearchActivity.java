package com.pcwatch.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.net.Uri;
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
import com.pcwatch.app.engine.SearchResult;
import com.pcwatch.app.engine.SearchSource;

import java.util.List;

/**
 * 检索页：输入关键词 → 三平台候选列表 → 点选。
 * 这是比价流程的第一步（召回候选），后续接规格匹配/比价。
 */
public class SearchActivity extends Activity {

    private static final int BG = Color.WHITE;
    private static final int INK = Color.parseColor("#152A25");
    private static final int SUB = Color.parseColor("#7C8B87");
    private static final int TEAL = Color.parseColor("#2E6B5E");
    private static final int MINT = Color.parseColor("#EDF4F1");
    private static final int LINE = Color.parseColor("#E6EAEF");
    private static final int GOLD = Color.parseColor("#C77A1A");

    private EditText input;
    private LinearLayout resultBox, suggestBox;
    private TextView countText;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(18), dp(16), dp(28));
        setContentView(root);

        // 顶部：返回 + 标题
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("‹ 返回");
        back.setTextSize(16f);
        back.setTextColor(TEAL);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setPadding(0, dp(6), dp(16), dp(6));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = new TextView(this);
        title.setText("检索商品");
        title.setTextSize(18f);
        title.setTextColor(INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(title);
        root.addView(head);

        // 搜索框
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(MINT);
        bg.setCornerRadius(dp(24));
        bar.setBackground(bg);
        bar.setPadding(dp(16), dp(4), dp(8), dp(4));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        blp.topMargin = dp(14);
        bar.setLayoutParams(blp);

        input = new EditText(this);
        input.setText("5060 Ti");
        input.setTextSize(16f);
        input.setTextColor(INK);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("输入关键词，如 5060 Ti / DDR5 6000");
        input.setBackgroundColor(Color.TRANSPARENT);
        bar.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView search = new TextView(this);
        search.setText("搜索");
        search.setTextSize(15f);
        search.setTextColor(Color.WHITE);
        search.setTypeface(Typeface.DEFAULT_BOLD);
        search.setGravity(Gravity.CENTER);
        search.setPadding(dp(18), dp(8), dp(18), dp(8));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(TEAL);
        sbg.setCornerRadius(dp(20));
        search.setBackground(sbg);
        search.setOnClickListener(v -> doSearch());
        bar.addView(search);
        root.addView(bar);

        // 联想词区（搜索建议）
        suggestBox = new LinearLayout(this);
        suggestBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams sglp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sglp.topMargin = dp(4);
        root.addView(suggestBox, sglp);

        // 结果计数
        countText = new TextView(this);
        countText.setTextSize(12f);
        countText.setTextColor(SUB);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(12);
        root.addView(countText, clp);

        // 结果列表（放 ScrollView 里）
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0);
        slp.weight = 1;
        slp.topMargin = dp(4);
        scroll.setLayoutParams(slp);
        resultBox = new LinearLayout(this);
        resultBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(resultBox);
        root.addView(scroll);

        input.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { onKeyword(); }
            public void afterTextChanged(android.text.Editable e) { }
        });

        doSearch();
        refreshSuggest();
    }

    private void onKeyword() { doSearch(); refreshSuggest(); }

    private void refreshSuggest() {
        suggestBox.removeAllViews();
        final String kw = input.getText().toString().trim();
        if (kw.isEmpty()) return;
        SuggestFetcher.taobao(kw, list -> {
            if (list.isEmpty()) return;
            TextView cap = new TextView(SearchActivity.this);
            cap.setText("搜索建议");
            cap.setTextSize(11f);
            cap.setTextColor(SUB);
            suggestBox.addView(cap);
            LinearLayout row = new LinearLayout(SearchActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            for (final String s2 : list) {
                TextView chip = new TextView(SearchActivity.this);
                chip.setText(s2);
                chip.setTextSize(13f);
                chip.setTextColor(TEAL);
                chip.setPadding(dp(6), dp(8), dp(6), dp(8));
                chip.setOnClickListener(v -> { input.setText(s2); input.setSelection(s2.length()); });
                row.addView(chip);
            }
            suggestBox.addView(row);
        });
    }

    private void doSearch() {
        resultBox.removeAllViews();
        String kw = input.getText().toString().trim();
        if (kw.isEmpty()) { countText.setText("输入关键词开始检索"); return; }

        List<SearchResult> list = SearchSource.query(kw);
        countText.setText("找到 " + list.size() + " 条结果 · " + kw);

        if (list.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("没有匹配「" + kw + "」的结果\n（示例数据支持：5060 Ti / DDR5 6000 / 9800X3D）");
            empty.setTextSize(13f);
            empty.setTextColor(SUB);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(40), 0, dp(40));
            resultBox.addView(empty);
            return;
        }

        for (final SearchResult r : list) {
            resultBox.addView(itemCard(r));
        }
    }

    private LinearLayout itemCard(final SearchResult r) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.WHITE);
        g.setCornerRadius(dp(14));
        g.setStroke(dp(1), LINE);
        card.setBackground(g);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        card.setLayoutParams(lp);
        card.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(r.link)));
            } catch (Throwable t) {
                toast("跳转失败：" + t.getMessage());
            }
        });

        // 平台标签 + 店铺
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView plat = new TextView(this);
        plat.setText(Brands.platformName(r.platform));
        plat.setTextSize(11f);
        plat.setTextColor(TEAL);
        plat.setTypeface(Typeface.DEFAULT_BOLD);
        plat.setPadding(dp(8), dp(3), dp(8), dp(3));
        GradientDrawable pbg = new GradientDrawable();
        pbg.setColor(MINT);
        pbg.setCornerRadius(dp(6));
        plat.setBackground(pbg);
        top.addView(plat);
        TextView shop = new TextView(this);
        shop.setText("  " + r.shop);
        shop.setTextSize(11f);
        shop.setTextColor(SUB);
        top.addView(shop, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sales = new TextView(this);
        sales.setText(r.sales >= 10000 ? (r.sales / 10000) + "万+" : r.sales + "件");
        sales.setTextSize(11f);
        sales.setTextColor(SUB);
        top.addView(sales);
        card.addView(top);

        // 标题
        TextView title = new TextView(this);
        title.setText(r.title);
        title.setTextSize(14.5f);
        title.setTextColor(INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(8);
        card.addView(title, tlp);

        // 价格 + 选定
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp2.topMargin = dp(8);
        card.addView(bottom, blp2);
        TextView price = new TextView(this);
        price.setText("¥" + r.price);
        price.setTextSize(17f);
        price.setTextColor(GOLD);
        price.setTypeface(Typeface.DEFAULT_BOLD);
        bottom.addView(price, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sel = new TextView(this);
        sel.setText("选定 ›");
        sel.setTextSize(13f);
        sel.setTextColor(TEAL);
        sel.setTypeface(Typeface.DEFAULT_BOLD);
        bottom.addView(sel);

        return card;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
