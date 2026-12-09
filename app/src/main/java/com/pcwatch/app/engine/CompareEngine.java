package com.pcwatch.app.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 聚合比价：过滤 → 按品牌分组 → 每品牌取最低 → 排序 → 标全网最低 */
public class CompareEngine {

    /** 一个品牌的一份最低报价 */
    public static class Quote {
        public final String brand;
        public final int price;
        public final String platform;
        public final String shop;
        public final String link;
        public final String title;
        public final int count;        // 该品牌命中的条数
        public boolean lowest;         // 是否全网最低

        Quote(String brand, int price, String platform, String shop, String link, String title, int count) {
            this.brand = brand; this.price = price;
            this.platform = platform; this.shop = shop; this.link = link;
            this.title = title; this.count = count;
        }
    }

    public static class Result {
        public final List<Quote> quotes;
        public final int matched;      // 型号+规格命中的总数
        public final int brands;       // 识别出的品牌数
        public Result(List<Quote> quotes, int matched, int brands) {
            this.quotes = quotes; this.matched = matched; this.brands = brands;
        }
    }

    public static Result rank(List<Product> candidates, SpecQuery q) {
        // 1) 过滤
        List<Product> keep = new ArrayList<>();
        for (Product p : candidates) {
            if (SpecEngine.accept(p.title, q)) keep.add(p);
        }

        // 2) 按品牌分组，取最低
        Map<String, Quote> map = new LinkedHashMap<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Product p : keep) {
            String b = Brands.of(p.title);
            if (b == null) b = "其他"; // 识别不到品牌的归入「其他」
            counts.put(b, counts.containsKey(b) ? counts.get(b) + 1 : 1);
            Quote old = map.get(b);
            if (old == null || p.price < old.price) {
                map.put(b, new Quote(b, p.price, p.platform, p.shop, p.link, p.title, 0));
            }
        }
        List<Quote> quotes = new ArrayList<>();
        for (Quote q2 : map.values()) {
            quotes.add(new Quote(q2.brand, q2.price, q2.platform, q2.shop, q2.link, q2.title, counts.get(q2.brand)));
        }

        // 3) 按价格升序
        Collections.sort(quotes, new Comparator<Quote>() {
            public int compare(Quote a, Quote b) { return a.price - b.price; }
        });

        // 4) 标全网最低（首个）
        if (!quotes.isEmpty()) quotes.get(0).lowest = true;

        return new Result(quotes, keep.size(), map.size());
    }
}
