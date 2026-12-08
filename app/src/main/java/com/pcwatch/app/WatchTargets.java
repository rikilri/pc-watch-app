package com.pcwatch.app;

/**
 * 盯盘目标：三平台的商品地址。
 * 用户只需各平台登录一次，之后后台用同一份 Cookie 抓取。
 */
public class WatchTargets {

    public static final String JD_SKU = "100147630258";
    public static final String TAOBAO_ID = "";   // 填了才会抓淘宝
    public static final String PDD_ID = "";      // 填了才会抓拼多多

    public static final String JD_URL = "https://item.m.jd.com/product/" + JD_SKU + ".html";
    public static String taobaoUrl() { return "https://item.taobao.com/item.htm?id=" + TAOBAO_ID; }
    public static String pddUrl() { return "https://mobile.yangkeduo.com/goods.html?goods_id=" + PDD_ID; }

    /** 各平台登录入口（WebView 打开，Cookie 自动保存在本机） */
    public static final String[] LOGIN = {
            "jd|https://plogin.m.jd.com/login/login|https://m.jd.com",
            "taobao|https://login.taobao.com/member/login.jhtml|https://m.taobao.com",
            "pdd|https://mobile.yangkeduo.com/login.html|https://mobile.yangkeduo.com"
    };
}
