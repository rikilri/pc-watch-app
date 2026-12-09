package com.pcwatch.app.engine;

/** 候选商品（来自某平台某店铺的一条报价） */
public class Product {
    public final String title;    // 原始标题
    public final int price;       // 价格（分/元整数）
    public final String platform; // jd / taobao / pdd
    public final String shop;     // 店铺名
    public final String link;     // 购买链接

    public Product(String title, int price, String platform, String shop, String link) {
        this.title = title; this.price = price;
        this.platform = platform; this.shop = shop; this.link = link;
    }
}
