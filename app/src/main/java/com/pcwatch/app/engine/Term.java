package com.pcwatch.app.engine;

/** 规格维度里的一个可选值（术语 + 别名归一化） */
public class Term {
    public final String id;       // 规范值，如 "16g", "6000", "c32"
    public final String label;    // 展示名，如 "16G", "6000", "C32"
    public final String[] aliases; // 标题里可能出现的写法

    public Term(String id, String label, String... aliases) {
        this.id = id; this.label = label; this.aliases = aliases;
    }
}
