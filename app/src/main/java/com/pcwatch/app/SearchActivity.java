package com.pcwatch.app;

import android.app.Activity;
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
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.pcwatch.app.engine.Brands;
import com.pcwatch.app.engine.SearchResult;
import com.pcwatch.app.engine.SearchSource;

import java.util.ArrayList;
import java.util.List;

/**
 * 检索页（聚焦：关键词 → 真实价格 → 点选跳转）。
 * Key 已内置 App（BuildConfig），用户无感知。
 */
public class SearchActivity extends Activity {

    private static final int BG = Color.WHITE;
    private static final int INK = Color.parseColor("#152A25");
    private static final int SUB = Color.parseColor("#8A96A3");
    private static final int TEAL = Color.parseColor("#2E6B5E");
    private static final int MINT = Color.parseColor("#EDF4F1");
    private static final int LINE = Color.parseColor("#E6EAEF");
    private static final int GOLD = Color.parseColor("#D9791A");

    private EditText input;
    private LinearLayout resultBox, suggestBox;
    private TextView countText;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(18), dp(16), dp(18), 0);
        setContentView(root);

        // 顶部
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(24f);
        back.setTextColor(TEAL);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setPadding(0, dp(4), dp(14), dp(4));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = new TextView(this);
        title.setText("检索");
        title.setTextSize(19f);
        title.setTextColor(INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(head);

        // 搜索框
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(MINT);
        bg.setCornerRadius(dp(24));
        bar.setBackground(bg);
        bar.setPadding(dp(18), dp(4), dp(8), dp(4));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        blp.topMargin = dp(12);
        bar.setLayoutParams(blp);

        input = new EditText(this);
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
        search.setPadding(dp(18), dp(9), dp(18), dp(9));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(TEAL);
        sbg.setCornerRadius(dp(20));
        search.setBackground(sbg);
        search.setOnClickListener(v -> doSearch());
        bar.addView(search);
        root.addView(bar);

        // 联想
        suggestBox = new LinearLayout(this);
        suggestBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(suggestBox);

        // 结果计数
        countText = new TextView(this);
        countText.setTextSize(12f);
        countText.setTextColor(SUB);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(12);
        root.addView(countText, clp);

        // 结果列表
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0);
        slp.weight = 1;
        slp.topMargin = dp(2);
        scroll.setLayoutParams(slp);
        resultBox = new LinearLayout(this);
        resultBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(resultBox);
        root.addView(scroll);

        scrapeHost = new LinearLayout(this);
        scrapeHost.setLayoutParams(new LinearLayout.LayoutParams(1, 1));
        root.addView(scrapeHost);

        input.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                // 只取联想词，不触发搜索（每敲一个字就搜会同时起 3 个 WebView，必卡）
                refreshSuggest();
            }
            public void afterTextChanged(android.text.Editable e) { }
        });

        doSearch();
        refreshSuggest();
    }

    private void refreshSuggest() {
        suggestBox.removeAllViews();
        final String kw = input.getText().toString().trim();
        if (kw.isEmpty()) return;
        SuggestFetcher.taobao(kw, list -> {
            if (list.isEmpty()) return;
            LinearLayout row = new LinearLayout(SearchActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(6), 0, 0);
            for (final String s : list) {
                TextView chip = new TextView(SearchActivity.this);
                chip.setText(s);
                chip.setTextSize(12f);
                chip.setTextColor(TEAL);
                chip.setPadding(dp(10), dp(5), dp(10), dp(5));
                GradientDrawable g = new GradientDrawable();
                g.setColor(MINT);
                g.setCornerRadius(dp(12));
                chip.setBackground(g);
                chip.setOnClickListener(v -> {
                    input.setText(s);
                    input.setSelection(s.length());
                    doSearch();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = dp(8);
                row.addView(chip, lp);
            }
            suggestBox.addView(row);
        });
    }

    /** 抓取宿主：1×1 透明容器，承载隐藏 WebView（必须 attach 才会渲染 JS） */
    private LinearLayout scrapeHost;

    /** 兼容 minSdk 24：String.join 是 API 26 */
    private static String joinNotes(java.util.List<String> notes) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < notes.size(); i++) {
            if (i > 0) b.append(" · ");
            b.append(notes.get(i));
        }
        return b.toString();
    }

    private void doSearch() {
        resultBox.removeAllViews();
        final String kw = input.getText().toString().trim();
        if (kw.isEmpty()) { countText.setText("输入关键词开始检索"); return; }

        final boolean jdApi = JdUnion.configured(this);
        final boolean tbApi = TaobaoUnion.configured();
        final boolean pddApi = PddUnion.configured();
        // 三家都用 WebView 抓取兜底（需要登录态）
        final boolean jdWeb = true, tbWeb = true, pddWeb = true;
        final int total = 3;

        countText.setText("正在搜索「" + kw + "」（三平台并行）…");
        final List<SearchResult> merged = new ArrayList<>();
        final List<String> notes = new ArrayList<>();
        final int[] done = {0};

        final Runnable finish = () -> {
            if (done[0] < total) return;
            java.util.Collections.sort(merged, (a, b) -> {
                int pa = a.price <= 0 ? Integer.MAX_VALUE : a.price;
                int pb = b.price <= 0 ? Integer.MAX_VALUE : b.price;
                return Integer.compare(pa, pb);
            });
            StringBuilder head = new StringBuilder();
            head.append("找到 ").append(merged.size()).append(" 条 · ").append(kw);
            if (!notes.isEmpty()) head.append("\n").append(joinNotes(notes));
            countText.setText(head.toString());
            if (merged.isEmpty()) {
                countText.setText("没搜到 · " + kw + (notes.isEmpty() ? "" : "\n" + joinNotes(notes)));
            }
            renderList(merged, kw, false);
        };

        final Runnable one = () -> { done[0]++; finish.run(); };

        // ── 京东：API 优先，失败/未配 → WebView ──
        if (jdApi) {
            JdUnion.search(this, kw, (items, err) -> {
                if (err == null && !items.isEmpty()) { merged.addAll(items); one.run(); }
                else scrape("jd", "京东", kw, merged, notes, one, err);
            });
        } else scrape("jd", "京东", kw, merged, notes, one, null);

        // ── 淘宝：API 优先，失败/未配 → WebView ──
        if (tbApi) {
            TaobaoUnion.search(this, kw, (items, err) -> {
                if (err == null && !items.isEmpty()) { merged.addAll(items); one.run(); }
                else scrape("taobao", "淘宝", kw, merged, notes, one, err);
            });
        } else scrape("taobao", "淘宝", kw, merged, notes, one, null);

        // ── 拼多多：API 优先，失败/未配 → WebView ──
        if (pddApi) {
            PddUnion.search(this, kw, (items, err) -> {
                if (err == null && !items.isEmpty()) { merged.addAll(items); one.run(); }
                else scrape("pdd", "拼多多", kw, merged, notes, one, err);
            });
        } else scrape("pdd", "拼多多", kw, merged, notes, one, null);
    }

    /** WebView 抓取，结果并入 merged；失败写 notes */
    private void scrape(String platform, String label, String kw,
                        List<SearchResult> merged, List<String> notes,
                        Runnable done, String apiErr) {
        if (!WebScraper.likelyLoggedIn(platform)) {
            notes.add(label + "：未登录（先登录）");
            done.run();
            return;
        }
        WebScraper.search(this, scrapeHost, platform, kw, (items, err) -> {
            if (err != null || items.isEmpty()) {
                notes.add(label + "：" + (err == null ? "无结果" : err));
            } else {
                merged.addAll(items);
                notes.add(label + "：抓取 " + items.size() + " 条");
            }
            done.run();
        });
    }

    private void renderList(List<SearchResult> list, String kw, boolean showError) {
        if (showError) {
            TextView warn = new TextView(this);
            warn.setText("接口调用失败，以下为示例数据");
            warn.setTextSize(11f);
            warn.setTextColor(Color.parseColor("#E08A00"));
            warn.setPadding(0, dp(6), 0, dp(6));
            resultBox.addView(warn);
        }
        if (list == null || list.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("没有匹配「" + kw + "」的结果");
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
        card.setOnClickListener(v -> open(r));

        // 平台 + 店铺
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

        // 价格 + 销量
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp2.topMargin = dp(8);
        card.addView(bottom, blp2);
        TextView price = new TextView(this);
        price.setText(r.price > 0 ? "¥" + r.price : "—");
        price.setTextSize(18f);
        price.setTextColor(GOLD);
        price.setTypeface(Typeface.DEFAULT_BOLD);
        bottom.addView(price, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (r.sales > 0) {
            TextView sales = new TextView(this);
            sales.setText("已售 " + (r.sales >= 10000 ? (r.sales / 10000) + "万+" : r.sales + "件"));
            sales.setTextSize(11f);
            sales.setTextColor(SUB);
            bottom.addView(sales);
        }
        TextView go = new TextView(this);
        go.setText("  去购买 ›");
        go.setTextSize(13f);
        go.setTextColor(TEAL);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        bottom.addView(go);

        return card;
    }

    private void open(SearchResult r) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(r.link))); }
        catch (Throwable t) { toast("跳转失败：" + t.getMessage()); }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
