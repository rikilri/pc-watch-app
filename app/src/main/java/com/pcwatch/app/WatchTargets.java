package com.pcwatch.app;

import java.net.URLEncoder;

/** 盯盘目标：按关键词搜各平台，取最低价。 */
public class WatchTargets {

    public static final String DEFAULT_KEYWORD = "AMD 9800X3D 盒装";
    public static final String JD_SKU = "100147630258";

    private static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }

    public static String jdSearch(String kw) {
        return "https://so.m.jd.com/ware/search.action?keyword=" + enc(kw) + "&sort=price_asc";
    }
    public static String taobaoSearch(String kw) {
        return "https://s.m.taobao.com/h5?q=" + enc(kw) + "&sort=price_asc";
    }
    public static String pddSearch(String kw) {
        return "https://mobile.yangkeduo.com/search_result.html?search_key=" + enc(kw) + "&sort=price_asc";
    }
    public static String jdDetail() {
        return "https://item.m.jd.com/product/" + JD_SKU + ".html";
    }

    public static final String[][] LOGIN = {
            {"jd", "https://plogin.m.jd.com/login/login"},
            {"taobao", "https://login.taobao.com/member/login.jhtml"},
            {"pdd", "https://mobile.yangkeduo.com/login.html"}
    };

    /** 拉起本地 App 查看该商品（仅用于核对，不用于授权） */
    public static String nativeJd() {
        return "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22productDetail%22%2C%22skuId%22%3A%22" + JD_SKU + "%22%7D";
    }
    public static String nativeTaobao(String kw) {
        return "taobao://s.taobao.com/search?q=" + enc(kw);
    }
    public static String nativePdd(String kw) {
        return "pinduoduo://com.xunmeng.pinduoduo/search_result.html?search_key=" + enc(kw);
    }
}
