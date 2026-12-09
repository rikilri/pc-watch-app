package com.pcwatch.app.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 聚合比价：匹配 → 按品牌分组取最低 → 排序 → 标全网最低 + 置信度 */
public class CompareEngine {

    public static class Quote {
        public final String brand;
        public final int price;
        public final String platform;
        public final String shop;
        public final String link;
        public final String title;
        public final int count;           // 该品牌命中条数
        public final MatchResult match;   // 最低价那条的匹配置信度
        public boolean lowest;            // 是否全网最低

        Quote(String brand, int price, String platform, String shop, String link, String title, int count, MatchResult m) {
            this.brand = brand; this.price = price; this.platform = platform;
            this.shop = shop; this.link = link; this.title = title;
            this.count = count; this.match = m;
        }
    }

    public static class Result {
        public final List<Quote> quotes;
        public final int matched;         // 匹配命中总数
        public final int brands;          // 识别品牌数
        public final int unverifiedCount; // 含"需核实"的条数
        public Result(List<Quote> quotes, int matched, int brands, int unverifiedCount) {
            this.quotes = quotes; this.matched = matched; this.brands = brands; this.unverifiedCount = unverifiedCount;
        }
    }

    public static Result rank(List<Product> candidates, SpecQuery q) {
        // 1) 匹配 + 收集
        Map<String, List<Object[]>> grouped = new LinkedHashMap<>(); // 品牌 -> [{product, match}]
        List<Product> matchedAll = new ArrayList<>();
        int unverifiedCount = 0;
        for (Product p : candidates) {
            MatchResult m = SpecEngine.match(p, q);
            if (!m.matched) continue;
            matchedAll.add(p);
            if (!m.fullyConfirmed()) unverifiedCount++;
            String b = Brands.of(p.title);
            if (b == null) b = "其他";
            if (!grouped.containsKey(b)) grouped.put(b, new ArrayList<Object[]>());
            grouped.get(b).add(new Object[]{p, m});
        }

        // 2) 每品牌取最低
        List<Quote> quotes = new ArrayList<>();
        for (Map.Entry<String, List<Object[]>> e : grouped.entrySet()) {
            Product best = null; MatchResult bestM = null;
            for (Object[] pair : e.getValue()) {
                Product p = (Product) pair[0]; MatchResult m = (MatchResult) pair[1];
                if (best == null || p.price < best.price) { best = p; bestM = m; }
            }
            quotes.add(new Quote(e.getKey(), best.price, best.platform, best.shop,
                    best.link, best.title, e.getValue().size(), bestM));
        }

        // 3) 按价格升序
        Collections.sort(quotes, new Comparator<Quote>() {
            public int compare(Quote a, Quote b) { return a.price - b.price; }
        });
        if (!quotes.isEmpty()) quotes.get(0).lowest = true;

        return new Result(quotes, matchedAll.size(), grouped.size(), unverifiedCount);
    }
}
