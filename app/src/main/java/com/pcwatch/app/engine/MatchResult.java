package com.pcwatch.app.engine;

import java.util.ArrayList;
import java.util.List;

/** 单条商品的匹配结果：是否命中 + 各维度置信度 */
public class MatchResult {
    public final boolean matched;
    public final String rejectReason;      // 未命中时的原因
    public final List<String> confirmed;   // 已确认维度，如 ["16G 显存", "6000 频率"]
    public final List<String> unverified;  // 需核实维度，如 ["C32 时序"]

    private MatchResult(boolean matched, String rejectReason,
                        List<String> confirmed, List<String> unverified) {
        this.matched = matched; this.rejectReason = rejectReason;
        this.confirmed = confirmed; this.unverified = unverified;
    }

    public static MatchResult accept(List<String> c, List<String> u) {
        return new MatchResult(true, null, c, u);
    }
    public static MatchResult reject(String reason) {
        return new MatchResult(false, reason, new ArrayList<String>(), new ArrayList<String>());
    }

    /** 置信度文字：全确认 / 部分需核实 */
    public String confidence() {
        if (unverified.isEmpty()) return "规格已确认";
        StringBuilder b = new StringBuilder("需核实：");
        for (int i = 0; i < unverified.size(); i++) {
            if (i > 0) b.append("、");
            b.append(unverified.get(i));
        }
        return b.toString();
    }

    public boolean fullyConfirmed() { return unverified.isEmpty(); }
}
