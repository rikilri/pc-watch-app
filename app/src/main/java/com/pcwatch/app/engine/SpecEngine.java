package com.pcwatch.app.engine;

import java.util.ArrayList;
import java.util.List;

/** 规格匹配核心：跨品类，返回带置信度的 MatchResult */
public class SpecEngine {

    /** normalize：去空格/横杠/加号/括号/斜杠，转小写 */
    public static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toLowerCase().toCharArray()) {
            if (c == ' ' || c == '-' || c == '+' || c == '(' || c == ')' || c == '（' || c == '）' || c == '/' || c == '_' || c == '·') continue;
            b.append(c);
        }
        return b.toString();
    }

    // 跨品类通用噪声词
    private static final String[] NOISE = {
        "水冷头", "水冷", "散热", "支架", "背板", "挡板", "风扇", "电源",
        "主板", "套装", "整机", "主机", "二手", "矿卡", "矿", "翻新", "笔记本", "游戏本",
        "cpu", "处理器", "内存", "固态", "硬盘", "显示器", "机箱", "键鼠", "耳机", "手柄",
        "数据线", "转接线", "保护套", "贴纸", "手办"
    };

    /** 是否命中任一别名 */
    private static boolean containsAny(String s, String[] aliases) {
        for (String a : aliases) if (s.contains(norm(a))) return true;
        return false;
    }

    public static boolean isNoise(String title) {
        String s = norm(title);
        for (String n : NOISE) if (s.contains(norm(n))) return true;
        return false;
    }

    /** 单条商品匹配：按品类维度逐项判定，返回置信度结果 */
    public static MatchResult match(Product p, SpecQuery q) {
        if (p == null || p.title == null || q == null || q.category == null) {
            return MatchResult.reject("数据不完整");
        }
        String s = norm(p.title);
        if (isNoise(p.title)) return MatchResult.reject("噪声条目（散热/套装/二手等）");

        List<String> confirmed = new ArrayList<>();
        List<String> unverified = new ArrayList<>();

        for (Dimension d : q.category.dims) {
            String selId = q.selected(d.key);
            if (selId == null) continue;           // 该维度未选，不限
            Term sel = d.byId(selId);
            if (sel == null) continue;

            // 命中选中术语 → 已确认
            if (containsAny(s, sel.aliases)) {
                confirmed.add(d.label + " " + sel.label);
            } else if (d.hard) {
                return MatchResult.reject("缺 " + d.label + " " + sel.label + "（标题未写）");
            } else {
                unverified.add(d.label + " " + sel.label);  // 软维度缺失 → 需核实
            }

            // 同维度其它术语 = 排除项
            for (Term other : d.terms) {
                if (other == sel) continue;
                if (containsAny(s, other.aliases)) {
                    return MatchResult.reject("是 " + other.label + " 而非 " + sel.label);
                }
            }
        }

        return MatchResult.accept(confirmed, unverified);
    }
}
