package com.pcwatch.app.engine;

/** 一个商品品类：核心匹配词 + 一组规格维度 */
public class Category {
    public final String id;        // "gpu", "ram"
    public final String name;      // "显卡", "内存条"
    public final String primaryKey;// 核心维度 key（如 gpuModel / freq）
    public final Dimension[] dims;

    public Category(String id, String name, String primaryKey, Dimension... dims) {
        this.id = id; this.name = name; this.primaryKey = primaryKey; this.dims = dims;
    }

    public Dimension dim(String key) {
        for (Dimension d : dims) if (d.key.equals(key)) return d;
        return null;
    }
}
