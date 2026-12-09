package com.pcwatch.app.engine;

/** 检索返回的一条候选商品 */
public class SearchResult {
    public final String title;    // 标题（含规格信息，供引擎解析）
    public final int price;       // 价格（元）
    public final String platform; // jd / taobao / pdd
    public final String shop;     // 店铺名
    public final String link;     // 商品链接
    public final int sales;       // 销量（条），仅作参考

    public SearchResult(String title, int price, String platform, String shop, String link, int sales) {
        this.title = title; this.price = price; this.platform = platform;
        this.shop = shop; this.link = link; this.sales = sales;
    }
}
