package com.pcwatch.app;

import org.json.JSONObject;

import java.util.List;

/**
 * 抓取结果校验：只接受「标题真的匹配该型号」的条目，再取最低价。
 * 这是防止「搜 4070 出 4060 / 水冷头 / 二手」的核心。
 * 规则表统一用扁平数组：{型号, 干扰项1, 干扰项2, ...}
 */
public class Matcher {

    private static final String[] EXCLUDE = {
            "二手", "拆机", "矿卡", "维修", "配件", "水冷头", "水冷块", "散热器", "散热片",
            "支架", "转接", "延长线", "主板", "套装", "整机", "笔记本", "显卡坞", "模型", "手办", "贴纸"
    };

    /** 每行：{型号关键词, 该型号的近似干扰型号...} */
    private static final String[][] CONFUSABLE = {
            {"4070", "4060", "4070ti", "4080", "4090", "5070", "5060", "3070", "3080", "移动版"},
            {"4060", "4070", "4050", "3060", "4060ti", "5060"},
            {"5070", "5080", "5090", "4070", "5060", "5070ti"},
            {"9800x3d", "7800x3d", "9700x", "9600x", "9950x", "9900x"},
            {"7800x3d", "9800x3d", "7700x", "7600", "5800x3d"}
    };

    /** 每行：{型号关键词, 最低价, 最高价} */
    private static final String[][] RANGE = {
            {"9800x3d", "2000", "5000"},
            {"7800x3d", "1500", "4000"},
            {"4070 super", "2500", "7000"},
            {"4070", "2000", "6500"},
            {"4060", "1200", "3500"},
            {"5060", "1500", "4000"},
            {"5070", "3000", "8000"},
            {"5080", "6000", "15000"},
            {"5090", "12000", "30000"},
            {"ddr5", "200", "3000"},
            {"tiplus7100", "300", "2000"},
            {"990 pro", "400", "2500"}
    };

    /** 各平台"可信渠道"特征（命中即算可信店铺） */
    private static final String[][] TRUST = {
            // 京东
            {"自营", "京东", "官方旗舰店", "旗舰店", "京东发货"},
            // 淘宝/天猫
            {"旗舰店", "天猫", "官方", "品牌"},
            // 拼多多
            {"百亿补贴", "补贴", "官方旗舰店", "旗舰店", "品牌", "官方"}
    };

    /** 平台内是否为可信渠道 */
    public static boolean trust(String platform, String blob) {
        if (blob == null || blob.isEmpty()) return false;
        int idx = "jd".equals(platform) ? 0 : "taobao".equals(platform) ? 1 : 2;
        for (String k : TRUST[idx]) if (blob.contains(k)) return true;
        return false;
    }

    public static boolean accept(String keyword, String title, int price) {
        if (title == null || title.trim().isEmpty()) return false;
        final String k = keyword.toLowerCase();
        final String kc = k.replace(" ", "");
        final String tl = title.toLowerCase();
        final String tc = tl.replace(" ", "");

        for (String bad : EXCLUDE) if (title.contains(bad)) return false;

        for (String[] row : CONFUSABLE) {
            if (!kc.contains(row[0])) continue;
            for (int i = 1; i < row.length; i++) {
                String bad = row[i];
                if (kc.contains(bad)) continue;          // 关键词本身就含这个型号，跳过
                if (tc.contains(bad)) return false;      // 标题里出现了别的型号
            }
        }

        // 关键词里的主要数字必须出现在标题里
        String num = firstNumber(kc);
        if (num != null && !tc.contains(num)) return false;

        // 系列后缀必须一致
        String[] suffixes = {"super", "x3d", "pro", "ti", "plus"};
        for (String s : suffixes) {
            if (kc.contains(s) && !tc.contains(s)) return false;
        }

        for (String[] row : RANGE) {
            if (!kc.contains(row[0])) continue;
            int lo = Integer.parseInt(row[1]);
            int hi = Integer.parseInt(row[2]);
            if (price < lo || price > hi) return false;
        }
        return true;
    }

    private static String firstNumber(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) sb.append(c);
            else if (sb.length() >= 4) break;
            else sb.setLength(0);
        }
        return sb.length() >= 4 ? sb.toString() : null;
    }

    /** 从候选里挑出「型号匹配 + 可信渠道」的最低报价 */
    public static JSONObject pickLowest(String keyword, List<JSONObject> candidates, String platform) {
        JSONObject best = null;
        int bestPrice = Integer.MAX_VALUE;
        int modelOk = 0, trustOk = 0;
        for (JSONObject c : candidates) {
            int price = c.optInt("price");
            if (price <= 0) continue;
            String title = c.optString("title");
            String blob = c.optString("blob");     // 含店铺名/标签的上下文
            if (!accept(keyword, title, price)) continue;
            modelOk++;
            if (!trust(platform, blob)) continue;
            trustOk++;
            if (price < bestPrice) { bestPrice = price; best = c; }
        }
        boolean fallback = false;
        if (best == null && trustOk == 0) {
            // 页面上根本没有店铺信息 → 退化为"型号匹配最低价"，并标注未核实渠道
            for (JSONObject c : candidates) {
                int price = c.optInt("price");
                if (price <= 0) continue;
                if (!accept(keyword, c.optString("title"), price)) continue;
                if (price < bestPrice) { bestPrice = price; best = c; }
            }
            fallback = best != null;
        }
        if (best != null) {
            try {
                best.put("modelOk", modelOk);
                best.put("trustOk", trustOk);
                best.put("total", candidates.size());
                best.put("fallback", fallback);
            } catch (Exception ignore) { }
        }
        return best;
    }
}
