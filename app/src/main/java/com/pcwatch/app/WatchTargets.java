package com.pcwatch.app;

import java.net.URLEncoder;

/**
 * 盯盘目标：按「搜索关键词」抓该平台的最低报价，而不是固定某个 SKU。
 * 用户每个平台登录一次即可，之后完全后台。
 */
public class WatchTargets {

    /** 要盯的商品关键词（换商品只改这里） */
    public static final String KEYWORD = "AMD 9800X3D 盒装";

    /** 京东商品编号（作为详情页兜底） */
    public static final String JD_SKU = "100147630258";

    private static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }

    /** 各平台「按价格升序」的搜索结果页 */
    public static String jdSearch() {
        return "https://so.m.jd.com/ware/search.action?keyword=" + enc(KEYWORD) + "&sort=price_asc";
    }
    public static String taobaoSearch() {
        return "https://s.m.taobao.com/h5?q=" + enc(KEYWORD) + "&sort=price_asc";
    }
    public static String pddSearch() {
        return "https://mobile.yangkeduo.com/search_result.html?search_key=" + enc(KEYWORD) + "&sort=price_asc";
    }

    /** 详情页兜底（搜索页拿不到时用） */
    public static String jdDetail() {
        return "https://item.m.jd.com/product/" + JD_SKU + ".html";
    }

    public static final String[][] LOGIN = {
            {"jd", "https://plogin.m.jd.com/login/login"},
            {"taobao", "https://login.taobao.com/member/login.jhtml"},
            {"pdd", "https://mobile.yangkeduo.com/login.html"}
    };

    /** 登录后用于检测是否真的登录成功 */
    public static final String[][] HOME = {
            {"jd", "https://home.m.jd.com/myJd/newhome.action"},
            {"taobao", "https://i.taobao.com/my_taobao.htm"},
            {"pdd", "https://mobile.yangkeduo.com/personal.html"}
    };
}
