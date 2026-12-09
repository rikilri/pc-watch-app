package com.pcwatch.app.engine;

/** 内置品类模板：显卡 + 内存条（后期可继续扩 CPU / 主板 / 固态 / 电源…） */
public class Categories {

    // ── 显卡 ──
    private static final Dimension GPU_MODEL = new Dimension("gpuModel", "芯片型号", true,
        new Term("5060ti", "5060 Ti", "5060ti"),
        new Term("5060", "5060", "5060"),
        new Term("5070", "5070", "5070"),
        new Term("4060ti", "4060 Ti", "4060ti"),
        new Term("4070", "4070", "4070")
    );
    private static final Dimension GPU_VRAM = new Dimension("vram", "显存", false,
        new Term("16g", "16G", "16g", "16gb", "16g显存"),
        new Term("8g", "8G", "8g", "8gb", "8g显存")
    );

    // ── 内存条 ──
    private static final Dimension RAM_GEN = new Dimension("gen", "代数", true,
        new Term("ddr5", "DDR5", "ddr5"),
        new Term("ddr4", "DDR4", "ddr4")
    );
    private static final Dimension RAM_FREQ = new Dimension("freq", "频率", true,
        new Term("6000", "6000", "6000", "6000mhz"),
        new Term("6400", "6400", "6400"),
        new Term("7200", "7200", "7200"),
        new Term("5600", "5600", "5600"),
        new Term("4800", "4800", "4800")
    );
    private static final Dimension RAM_TIMING = new Dimension("timing", "时序", false,
        new Term("c32", "C32", "c32", "cl32", "32-38-38"),
        new Term("c30", "C30", "c30", "cl30", "30-38-38"),
        new Term("c34", "C34", "c34", "cl34", "34-38-38"),
        new Term("c36", "C36", "c36", "cl36")
    );
    private static final Dimension RAM_CAP = new Dimension("capacity", "容量", true,
        new Term("16g", "16G", "16g", "16gb", "8gx2", "16gx1"),
        new Term("32g", "32G", "32g", "32gb", "16gx2", "32gx1"),
        new Term("64g", "64G", "64g", "64gb", "32gx2", "64gx1")
    );

    public static final Category GPU = new Category("gpu", "显卡", "gpuModel", GPU_MODEL, GPU_VRAM);
    public static final Category RAM = new Category("ram", "内存条", "freq", RAM_GEN, RAM_FREQ, RAM_TIMING, RAM_CAP);

    public static final Category[] ALL = { GPU, RAM };

    /** 从关键词推断品类（含关键词特征则命中） */
    public static Category detect(String keyword) {
        String s = SpecEngine.norm(keyword);
        if (s.contains("rtx") || s.contains("rx") || s.contains("gtx") || s.contains("geforce")
                || s.contains("radeon") || s.contains("显卡") || s.contains("5060") || s.contains("5070")
                || s.contains("4060") || s.contains("4070") || s.contains("3060")) return GPU;
        if (s.contains("ddr") || s.contains("内存") || s.contains("mhz") || s.contains("c30")
                || s.contains("c32") || s.contains("c34") || s.contains("c36") || s.contains("c40")
                || s.matches(".*\\d{4}.*")) return RAM; // 纯数字可能是频率
        return null; // 无法自动判断，交给用户选
    }

    /** 用关键词里的数字/单位推断内存频率（如 "6000" → 6000） */
    public static String inferFreq(String keyword) {
        String s = SpecEngine.norm(keyword);
        for (String f : new String[]{"7200", "6400", "6000", "5600", "4800"}) {
            if (s.contains(f)) return f;
        }
        return null;
    }
}
