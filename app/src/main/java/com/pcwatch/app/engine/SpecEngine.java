package com.pcwatch.app.engine;

import java.util.List;

/** 规格匹配核心：型号必须命中、规格必须命中、排除噪声条目 */
public class SpecEngine {

    /** normalize：去空格/横杠/加号/括号，转小写 */
    public static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toLowerCase().toCharArray()) {
            if (c == ' ' || c == '-' || c == '+' || c == '(' || c == ')' || c == '（' || c == '）' || c == '/' || c == '_') continue;
            b.append(c);
        }
        return b.toString();
    }

    // 噪声词：不是显卡本体，或非全新
    private static final String[] NOISE = {
        "水冷头", "水冷", "散热", "支架", "背板", "挡板", "风扇", "电源",
        "主板", "套装", "整机", "主机", "二手", "矿卡", "矿", "翻新", "笔记本", "游戏本",
        "盒装cpu", "cpu", "处理器", "内存", "固态", "硬盘", "显示器", "机箱", "键鼠", "耳机", "手柄"
    };

    /** 是否匹配型号（标题 normalize 后必须包含 modelToken，且不含相近型号） */
    public static boolean matchModel(String title, String modelToken) {
        if (title == null || modelToken == null || modelToken.isEmpty()) return false;
        String s = norm(title);
        if (!s.contains(modelToken)) return false;
        // 排除同家族相近型号：如果模型串是纯数字+字母组合，检查是否混入其它型号
        String mt = modelToken;
        if (isGpu(mt)) {
            // 例如 5060ti：标题若含 5070/5080/4060ti/4070ti/5060s 则拒
            String[] cousins = gpuCousins(mt);
            for (String c : cousins) if (s.contains(c)) return false;
        }
        return true;
    }

    private static final String[] GPU_MODELS = {
        "3060", "3060ti", "3070", "3070ti", "3080", "3090",
        "4060", "4060ti", "4070", "4070super", "4070ti", "4070tisuper", "4080", "4080super", "4090",
        "5060", "5060ti", "5070", "5070ti", "5080", "5090"
    };

    private static boolean isGpu(String mt) {
        for (String m : GPU_MODELS) if (m.equals(mt)) return true;
        return false;
    }

    /** 除自身外的其它 GPU 型号（出现在标题里说明不是目标型号） */
    private static String[] gpuCousins(String mt) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (String m : GPU_MODELS) if (!m.equals(mt)) out.add(m);
        return out.toArray(new String[0]);
    }

    /** 规格匹配：require 里至少命中一个（空=不限）；exclude 命中任一则拒 */
    public static boolean matchSpec(String title, List<String> require, List<String> exclude) {
        String s = norm(title);
        if (require != null && !require.isEmpty()) {
            boolean hit = false;
            for (String r : require) if (!r.isEmpty() && s.contains(norm(r))) { hit = true; break; }
            if (!hit) return false;
        }
        if (exclude != null) {
            for (String e : exclude) if (!e.isEmpty() && s.contains(norm(e))) return false;
        }
        return true;
    }

    /** 噪声过滤：标题含噪声词则拒 */
    public static boolean isNoise(String title) {
        String s = norm(title);
        for (String n : NOISE) if (s.contains(norm(n))) return true;
        return false;
    }

    /** 总入口：型号 + 规格 + 噪声 + 品牌（可选） */
    public static boolean accept(String title, SpecQuery q) {
        if (title == null) return false;
        if (!matchModel(title, q.modelToken)) return false;
        if (!matchSpec(title, q.requireSpecs, q.excludeSpecs)) return false;
        if (isNoise(title)) return false;
        if (q.brands != null && !q.brands.isEmpty()) {
            String b = Brands.of(title);
            if (b == null || !q.brands.contains(b)) return false;
        }
        return true;
    }
}
