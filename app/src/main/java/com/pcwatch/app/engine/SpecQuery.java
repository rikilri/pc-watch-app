package com.pcwatch.app.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 用户选定的一条规格：型号 + 必含规格 + 排除规格 + 品牌范围(null=不限) */
public class SpecQuery {
    public final String keyword;            // 用户输入，如 "5060 Ti"
    public final String modelToken;         // normalize 后的型号串，如 "5060ti"
    public final List<String> requireSpecs; // 必含，如 "16g"（空=不限）
    public final List<String> excludeSpecs; // 排除，如 "8g"
    public final List<String> brands;       // 限定品牌，null=不限

    public SpecQuery(String keyword, String modelToken,
                     List<String> requireSpecs, List<String> excludeSpecs, List<String> brands) {
        this.keyword = keyword;
        this.modelToken = modelToken;
        this.requireSpecs = requireSpecs == null ? new ArrayList<String>() : requireSpecs;
        this.excludeSpecs = excludeSpecs == null ? new ArrayList<String>() : excludeSpecs;
        this.brands = brands;
    }

    public static SpecQuery of(String keyword) {
        String t = SpecEngine.norm(keyword);
        return new SpecQuery(keyword, t, null, null, null);
    }

    public SpecQuery require(String... specs) { return new SpecQuery(keyword, modelToken, Arrays.asList(specs), excludeSpecs, brands); }
    public SpecQuery exclude(String... specs) { return new SpecQuery(keyword, modelToken, requireSpecs, Arrays.asList(specs), brands); }
}
