package com.pcwatch.app.engine;

import java.util.ArrayList;
import java.util.List;

/** 示例数据：显卡 + 内存条，模拟三平台搜索返回 */
public class DemoData {

    public static List<Product> gpu5060ti() {
        List<Product> l = new ArrayList<>();
        l.add(new Product("七彩虹 iGame RTX 5060 Ti Ultra W OC 16GB 电竞显卡", 2899, "jd", "七彩虹京东自营旗舰店", "https://item.jd.com/1001.html"));
        l.add(new Product("微星 RTX 5060 Ti 万图师 16G 三风扇 电竞游戏显卡", 2999, "jd", "微星京东自营旗舰店", "https://item.jd.com/1002.html"));
        l.add(new Product("华硕 TUF RTX 5060 Ti O16G 电竞特工 显卡", 3099, "jd", "华硕京东自营旗舰店", "https://item.jd.com/1003.html"));
        l.add(new Product("微星 RTX 5060 Ti 万图师 8G 版 显卡", 2499, "jd", "微星京东自营旗舰店", "https://item.jd.com/1004.html"));
        l.add(new Product("影驰 RTX 5060 Ti 金属大师 16GB OC 显卡", 2949, "jd", "影驰京东自营旗舰店", "https://item.jd.com/1005.html"));
        l.add(new Product("七彩虹 iGame RTX 5060 Ti Ultra W OC 16G 全新盒装", 2850, "taobao", "七彩虹官方旗舰店", "https://item.taobao.com/2001.html"));
        l.add(new Product("索泰 RTX 5060 Ti 16GB 天启 OC 游戏显卡", 2979, "taobao", "索泰旗舰店", "https://item.taobao.com/2002.html"));
        l.add(new Product("耕升 RTX 5060 Ti 追风 16G 电竞显卡", 2899, "taobao", "耕升官方旗舰店", "https://item.taobao.com/2003.html"));
        l.add(new Product("七彩虹 RTX 5060 Ti 战斧 16G 显卡 百亿补贴", 2799, "pdd", "拼多多百亿补贴", "https://mobile.yangkeduo.com/3001.html"));
        l.add(new Product("影驰 RTX 5060 Ti 星曜 16GB 显卡 百亿补贴", 2849, "pdd", "拼多多百亿补贴", "https://mobile.yangkeduo.com/3002.html"));
        l.add(new Product("铭瑄 RTX 5060 Ti 终结者 16G 电竞显卡", 2799, "pdd", "铭瑄旗舰店", "https://mobile.yangkeduo.com/3003.html"));
        l.add(new Product("映众 RTX 5060 Ti 冰龙 16GB 显卡", 2899, "pdd", "映众旗舰店", "https://mobile.yangkeduo.com/3004.html"));
        l.add(new Product("RTX 5060 Ti 显卡散热风扇支架 套装", 39, "pdd", "杂货铺", "https://mobile.yangkeduo.com/3999.html"));
        l.add(new Product("微星 RTX 5060 Ti 二手拆机 8G 矿卡", 1999, "pdd", "二手店", "https://mobile.yangkeduo.com/3998.html"));
        return l;
    }

    public static List<Product> ram6000c32() {
        List<Product> l = new ArrayList<>();
        l.add(new Product("金百达 银爵 DDR5 6000 32GB(16G×2) C32 台式内存条", 649, "jd", "金百达京东自营旗舰店", "https://item.jd.com/5001.html"));
        l.add(new Product("芝奇 幻锋戟 DDR5 6000 32GB(16G×2) CL32 灯条", 719, "jd", "芝奇京东自营旗舰店", "https://item.jd.com/5002.html"));
        l.add(new Product("威刚 XPG 龙耀 DDR5 6000 32GB CL30 电竞内存", 699, "jd", "威刚京东自营旗舰店", "https://item.jd.com/5003.html"));  // CL30，应排除
        l.add(new Product("光威 天策 DDR5 6000 32GB(16G×2) 海力士A-Die", 599, "pdd", "拼多多百亿补贴", "https://mobile.yangkeduo.com/5004.html")); // 没写时序 → 需核实
        l.add(new Product("英睿达 Crucial DDR5 6000 32GB 32-38-38 C32", 679, "taobao", "英睿达旗舰店", "https://item.taobao.com/5005.html"));
        l.add(new Product("金士顿 FURY DDR5 6000 32GB(16G×2) C32 电竞内存", 689, "taobao", "金士顿官方旗舰店", "https://item.taobao.com/5006.html"));
        l.add(new Product("海盗船 复仇者 DDR5 6400 32GB C32 内存条", 729, "jd", "海盗船京东自营旗舰店", "https://item.jd.com/5007.html")); // 6400，应排除
        l.add(new Product("十铨 火神 DDR5 6000 16G×2 C30 内存", 659, "pdd", "十铨旗舰店", "https://mobile.yangkeduo.com/5008.html")); // C30，应排除
        return l;
    }
}
