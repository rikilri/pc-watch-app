package com.pcwatch.app;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 商品链接解析：从分享文本/URL 里提取平台 + 商品ID + 可抓取的详情页地址 */
public class Link {

    public final String platform;   // jd / taobao / pdd
    public final String itemId;     // skuId / itemId / goods_id
    public final String url;        // 归一化后的详情页（能被 WebView 打开）
    public final String key;        // platform:itemId，唯一键

    private Link(String platform, String itemId, String url) {
        this.platform = platform;
        this.itemId = itemId;
        this.url = url;
        this.key = platform + ":" + itemId;
    }

    private static final Pattern JD1 = Pattern.compile("item\\.jd\\.com/(\\d{6,})");
    private static final Pattern JD2 = Pattern.compile("item\\.m\\.jd\\.com/product/(\\d{6,})");
    private static final Pattern JD3 = Pattern.compile("3\\.cn/(\\d{6,})");
    private static final Pattern JD4 = Pattern.compile("jd\\.com/product/(\\d{6,})");
    private static final Pattern TB1 = Pattern.compile("[?&]id=(\\d{6,})");
    private static final Pattern TBHOST = Pattern.compile("(taobao\\.com|tmall\\.com|tb\\.cn)");
    private static final Pattern PDD1 = Pattern.compile("[?&]goods_id=(\\d{6,})");
    private static final Pattern PDDHOST = Pattern.compile("(yangkeduo\\.com|pinduoduo\\.com)");

    /** 从任意文本里找第一条可识别的商品链接 */
    public static Link parse(String text) {
        if (text == null) return null;
        String s = text.trim();
        String host = s.toLowerCase();

        Matcher m;
        if ((m = JD1.matcher(s)).find() || (m = JD2.matcher(s)).find()
                || (m = JD3.matcher(s)).find() || (m = JD4.matcher(s)).find()) {
            String id = m.group(1);
            return new Link("jd", id, "https://item.m.jd.com/product/" + id + ".html");
        }
        if (TBHOST.matcher(host).find() && (m = TB1.matcher(s)).find()) {
            String id = m.group(1);
            return new Link("taobao", id, "https://item.taobao.com/item.htm?id=" + id);
        }
        if (PDDHOST.matcher(host).find() && (m = PDD1.matcher(s)).find()) {
            String id = m.group(1);
            return new Link("pdd", id, "https://mobile.yangkeduo.com/goods.html?goods_id=" + id);
        }
        return null;
    }

    public String platformName() {
        switch (platform) {
            case "jd": return "京东";
            case "taobao": return "淘宝";
            default: return "拼多多";
        }
    }
}
