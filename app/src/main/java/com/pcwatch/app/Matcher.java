package com.pcwatch.app;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 抓取结果校验：搜索结果里取"标题真的匹配该型号"的条目再取最低价。
 * 这一步是防止"4070 搜出 4060 / 水冷头 / 二手"这类错误报价的核心。
 */
public class Matcher {

    /** 通用排除词：二手、配件、非同代型号 */
    private static final String[] EXCLUDE = {
            "二手", "拆机", "矿卡", "维修", "配件", "水冷头", "水冷块", "散热器", "散热片",
            "支架", "转接", "延长线", "主板", "套装", "整机", "笔记本", "显卡坞", "坞站",
            "模型", "手办", "贴纸", "海报", "发票"
    };

    /** 型号相近但不同代：搜 4070 时不能要 4060/4070Ti/4080 */
    private static final String[][] CONFUSABLE = {
            {"4070", new String[]{"4060", "4070ti", "4070ti super", "4080", "4090", "5070", "5060", "3070", "3080", "4070 laptop", "移动版"}},
            {"4060", new String[]{"4070", "4050", "3060", "4060ti", "5060"}},
            {"5070", new String[]{"5080", "5090", "4070", "5060", "5070ti"}},
            {"9800x3d", new String[]{"7800x3d", "9700x", "9600x", "9950x", "9900x"}},
            {"7800x3d", new String[]{"9800x3d", "7700x", "7600", "5800x3d"}}
    };

    /** 价格合理区间（元）：超出即判为异常报价，直接丢弃 */
    private static final Object[][] RANGE = {
            {"9800x3d", 2000, 5000},
            {"7800x3d", 1500, 4000},
            {"4070 super", 2500, 7000},
            {"4070", 2000, 6500},
            {"4060", 1200, 3500},
            {"5060", 1500, 4000},
            {"5070", 3000, 8000},
            {"5080", 6000, 15000},
            {"5090", 12000, 30000},
            {"ddr5", 200, 3000},
            {"tiplus7100", 300, 2000},
            {"990 pro", 400, 2500}
    };

    /** 判断一条搜索结果是否真的匹配该商品关键词 */
    public static boolean accept(String keyword, String title, int price) {
        if (title == null || title.trim().isEmpty()) return false;
        String t = title.toLowerCase().replace(" ", "");
        String k = keyword.toLowerCase();

        for (String bad : EXCLUDE) if (title.contains(bad)) return false;
        if (title.contains("二手") || title.contains("拆机")) return false;

        for (String[] pair : CONFUSABLE) {
            if (k.contains(pair[0]) && k.indexOf(pair[0]) >= 0) {
                for (String bad : pair[1]) {
                    if (t.contains(bad.replace(" ", "")) && !k.replace(" ", "").contains(bad.replace(" ", ""))) {
                        return false;
                    }
                }
            }
        }

        // 关键词里的型号数字必须出现在标题里
        String num = firstNumber(k);
        if (num != null && !t.contains(num)) return false;

        // 关键词里的字母系列号（如 super / x3d / pro）
        for (String token : new String[]{"super", "x3d", "pro", "ti", "plus", "oc"}) {
            if (k.contains(token) && !t.contains(token)) return false;
        }

        // 价格区间校验
        for (Object[] r : RANGE) {
            if (k.contains((String) r[0])) {
                int lo = (Integer) r[1];
                int hi = (Integer) r[2];
                if (price < lo || price > hi) return false;
            }
        }
        return true;
    }

    private static String firstNumber(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (Character.isDigit(c)) sb.append(c);
            else if (sb.length() >= 4) break;
            else sb.setLength(0);
        }
        return sb.length() >= 4 ? sb.toString() : null;
    }

    /** 从候选列表里挑出合格的最低报价 */
    public static JSONObject pickLowest(String keyword, List<JSONObject> candidates) {
        JSONObject best = null;
        int bestPrice = Integer.MAX_VALUE;
        int accepted = 0;
        for (JSONObject c : candidates) {
            int price = c.optInt("price");
            String title = c.optString("title");
            if (price <= 0) continue;
            if (!accept(keyword, title, price)) continue;
            accepted++;
            if (price < bestPrice) { bestPrice = price; best = c; }
        }
        if (best != null) {
            try {
                best.put("accepted", accepted);
                best.put("total", candidates.size());
            } catch (Exception ignore) { }
        }
        return best;
    }

    public static List<JSONObject> emptyList() { return new ArrayList<>(); }
}
