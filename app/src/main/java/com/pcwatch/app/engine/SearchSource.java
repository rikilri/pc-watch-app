package com.pcwatch.app.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * 检索源。当前为假数据（模拟三平台搜索返回），接真实检索只改 query() 一处。
 * 真实接入点：京东/淘宝/拼多多 的联盟搜索 API 或 搜索页抓取。
 */
public class SearchSource {

    /** 关键词 → 候选商品列表 */
    public static List<SearchResult> query(String keyword) {
        List<SearchResult> out = new ArrayList<>();
        String k = SpecEngine.norm(keyword);

        if (k.contains("5060") || k.contains("显卡") || k.contains("rtx")) {
            return gpu();
        }
        if (k.contains("ddr") || k.contains("内存") || k.contains("6000") || k.contains("6400") || k.contains("c32") || k.contains("c30")) {
            return ram();
        }
        if (k.contains("9800x3d") || k.contains("cpu") || k.contains("锐龙")) {
            return cpu();
        }
        return new ArrayList<>(); // 未知品类，返回空
    }

    private static List<SearchResult> gpu() {
        List<SearchResult> l = new ArrayList<>();
        l.add(new SearchResult("七彩虹 iGame RTX 5060 Ti Ultra W OC 16GB 电竞显卡", 2899, "jd", "七彩虹京东自营旗舰店", "https://item.jd.com/1001.html", 1200));
        l.add(new SearchResult("微星 RTX 5060 Ti 万图师 16G 三风扇 电竞游戏显卡", 2999, "jd", "微星京东自营旗舰店", "https://item.jd.com/1002.html", 860));
        l.add(new SearchResult("华硕 TUF RTX 5060 Ti O16G 电竞特工 显卡", 3099, "jd", "华硕京东自营旗舰店", "https://item.jd.com/1003.html", 640));
        l.add(new SearchResult("微星 RTX 5060 Ti 万图师 8G 版 显卡", 2499, "jd", "微星京东自营旗舰店", "https://item.jd.com/1004.html", 310));
        l.add(new SearchResult("影驰 RTX 5060 Ti 金属大师 16GB OC 显卡", 2949, "jd", "影驰京东自营旗舰店", "https://item.jd.com/1005.html", 720));
        l.add(new SearchResult("七彩虹 iGame RTX 5060 Ti Ultra W OC 16G 全新盒装", 2850, "taobao", "七彩虹官方旗舰店", "https://item.taobao.com/2001.html", 1500));
        l.add(new SearchResult("索泰 RTX 5060 Ti 16GB 天启 OC 游戏显卡", 2979, "taobao", "索泰旗舰店", "https://item.taobao.com/2002.html", 430));
        l.add(new SearchResult("耕升 RTX 5060 Ti 追风 16G 电竞显卡", 2899, "taobao", "耕升官方旗舰店", "https://item.taobao.com/2003.html", 380));
        l.add(new SearchResult("七彩虹 RTX 5060 Ti 战斧 16G 显卡 百亿补贴", 2799, "pdd", "拼多多百亿补贴", "https://mobile.yangkeduo.com/3001.html", 9800));
        l.add(new SearchResult("影驰 RTX 5060 Ti 星曜 16GB 显卡 百亿补贴", 2849, "pdd", "拼多多百亿补贴", "https://mobile.yangkeduo.com/3002.html", 6400));
        l.add(new SearchResult("铭瑄 RTX 5060 Ti 终结者 16G 电竞显卡", 2799, "pdd", "铭瑄旗舰店", "https://mobile.yangkeduo.com/3003.html", 2200));
        l.add(new SearchResult("映众 RTX 5060 Ti 冰龙 16GB 显卡", 2899, "pdd", "映众旗舰店", "https://mobile.yangkeduo.com/3004.html", 1100));
        return l;
    }

    private static List<SearchResult> ram() {
        List<SearchResult> l = new ArrayList<>();
        l.add(new SearchResult("金百达 银爵 DDR5 6000 32GB(16G×2) C32 台式内存条", 649, "jd", "金百达京东自营旗舰店", "https://item.jd.com/5001.html", 20000));
        l.add(new SearchResult("芝奇 幻锋戟 DDR5 6000 32GB(16G×2) CL32 灯条", 719, "jd", "芝奇京东自营旗舰店", "https://item.jd.com/5002.html", 15000));
        l.add(new SearchResult("威刚 XPG 龙耀 DDR5 6000 32GB CL30 电竞内存", 699, "jd", "威刚京东自营旗舰店", "https://item.jd.com/5003.html", 12000));
        l.add(new SearchResult("光威 天策 DDR5 6000 32GB(16G×2) 海力士A-Die", 599, "pdd", "拼多多百亿补贴", "https://mobile.yangkeduo.com/5004.html", 30000));
        l.add(new SearchResult("英睿达 Crucial DDR5 6000 32GB 32-38-38 C32", 679, "taobao", "英睿达旗舰店", "https://item.taobao.com/5005.html", 8000));
        l.add(new SearchResult("金士顿 FURY DDR5 6000 32GB(16G×2) C32 电竞内存", 689, "taobao", "金士顿官方旗舰店", "https://item.taobao.com/5006.html", 25000));
        l.add(new SearchResult("海盗船 复仇者 DDR5 6400 32GB C32 内存条", 729, "jd", "海盗船京东自营旗舰店", "https://item.jd.com/5007.html", 9000));
        l.add(new SearchResult("十铨 火神 DDR5 6000 16G×2 C30 内存", 659, "pdd", "十铨旗舰店", "https://mobile.yangkeduo.com/5008.html", 5000));
        return l;
    }

    private static List<SearchResult> cpu() {
        List<SearchResult> l = new ArrayList<>();
        l.add(new SearchResult("AMD 锐龙7 9800X3D 盒装 CPU 8核16线程", 3189, "jd", "AMD京东自营旗舰店", "https://item.jd.com/6001.html", 30000));
        l.add(new SearchResult("AMD 锐龙7 9800X3D 散片 CPU", 2980, "taobao", "AMD旗舰店", "https://item.taobao.com/6002.html", 18000));
        l.add(new SearchResult("AMD 锐龙7 9800X3D 盒装 百亿补贴", 2879, "pdd", "拼多多百亿补贴", "https://mobile.yangkeduo.com/6003.html", 52000));
        return l;
    }
}
