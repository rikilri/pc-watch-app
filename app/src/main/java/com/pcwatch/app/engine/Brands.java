package com.pcwatch.app.engine;

/** 品牌识别：从标题里认出厂商名（别名映射） */
public class Brands {

    // {标准名, 别名1, 别名2, ...}，命中任一名即归入标准名
    private static final String[][] TABLE = {
        {"七彩虹", "七彩虹", "colorful", "igame", "战斧", "将星"},
        {"华硕", "华硕", "asus", "rog", "tuf", "strix", "猛禽", "巨齿鲨"},
        {"微星", "微星", "msi", "魔龙", "万图师", "ventus", "gamingx", "超龙"},
        {"技嘉", "技嘉", "gigabyte", "aorus", "猎鹰", "魔鹰", "雪鹰", "gaming oc"},
        {"影驰", "影驰", "galax", "hof", "金属大师", "星曜", "大将", "黑将"},
        {"索泰", "索泰", "zotac", "amp", "天启", "毁灭者"},
        {"耕升", "耕升", "gainward", "追风", "炫光", "星极"},
        {"铭瑄", "铭瑄", "maxsun", "终结者", "电竞之心", "turbo"},
        {"映众", "映众", "inno3d", "冰龙", "超级冰龙", "黑金"},
        {"盈通", "盈通", "yeston", "樱瞳", "游戏高手", "大地之神"},
        {"昂达", "昂达", "onda", "神盾"},
        {"翔升", "翔升", "翔升"},
        {"PNY", "pny", "必恩威"},
        {"Intel", "intel", "酷睿", "core"},
        {"AMD", "amd", "锐龙", "ryzen", "radeon", "rx"},
    };

    /** 从标题识别品牌，识别不到返回 null */
    public static String of(String title) {
        if (title == null) return null;
        String s = SpecEngine.norm(title);
        for (String[] row : TABLE) {
            for (int i = 0; i < row.length; i++) {
                if (i == 0) continue; // 跳过标准名本身
                if (s.contains(SpecEngine.norm(row[i]))) return row[0];
            }
            // 标准名中文也在标题里出现
            if (s.contains(SpecEngine.norm(row[0]))) return row[0];
        }
        return null;
    }

    public static String platformName(String platform) {
        if ("jd".equals(platform)) return "京东";
        if ("taobao".equals(platform)) return "淘宝";
        return "拼多多";
    }
}
