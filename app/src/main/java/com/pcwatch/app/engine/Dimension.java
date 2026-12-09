package com.pcwatch.app.engine;

/** 一个规格维度，如「显存」「频率」「时序」 */
public class Dimension {
    public final String key;      // 机器键，如 "vram", "freq", "timing"
    public final String label;    // 展示名，如 "显存", "频率", "时序"
    public final boolean hard;    // true=标题必须命中否则拒；false=标题缺了则"需核实"
    public final Term[] terms;    // 该维度所有可选值

    public Dimension(String key, String label, boolean hard, Term... terms) {
        this.key = key; this.label = label; this.hard = hard; this.terms = terms;
    }

    public Term byId(String id) {
        for (Term t : terms) if (t.id.equals(id)) return t;
        return null;
    }
}
