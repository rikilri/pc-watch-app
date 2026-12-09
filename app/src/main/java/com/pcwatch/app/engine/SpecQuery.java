package com.pcwatch.app.engine;

import java.util.LinkedHashMap;
import java.util.Map;

/** 用户选定的一条规格：品类 + 各维度选中值（维度key → 术语id） */
public class SpecQuery {
    public final Category category;
    public final String keyword;                 // 原始输入
    public final Map<String, String> selections; // 维度key → 术语id

    public SpecQuery(Category category, String keyword, Map<String, String> selections) {
        this.category = category; this.keyword = keyword;
        this.selections = selections == null ? new LinkedHashMap<String, String>() : selections;
    }

    public String selected(String dimKey) { return selections.get(dimKey); }

    public SpecQuery with(String dimKey, String termId) {
        Map<String, String> m = new LinkedHashMap<>(selections);
        m.put(dimKey, termId);
        return new SpecQuery(category, keyword, m);
    }
}
