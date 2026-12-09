package com.pcwatch.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.util.function.Consumer;

/**
 * 详情页抓价：只打开"这一个商品"的详情页，读标题 + 价格 + 可买状态。
 * 比搜索页稳定：详情页只有一个价格，不存在型号误匹配。
 */
public class DetailFetcher {

    public static class Result {
        public String title = "";
        public int price = 0;
        public boolean buyable = false;
        public String reason = "";
    }

    /** 价格提取：覆盖京东/淘宝/拼多多常见的价格节点，兜底正则 */
    private static final String JS =
            "(function(){"
            + "function txt(e){return (e&&e.innerText?e.innerText:'').replace(/\\\\s+/g,' ').trim();}"
            + "var title=(document.title||'').replace(/[-|（(].*$/,'').trim();"
            + "var cands=[];"
            + "var sels=['.price','.p-price','.price-num','[class*=price]','[class*=Price]',"
            + "  '.tm-price','.tb-rmb-num','.J_Price','[data-price]'];"
            + "sels.forEach(function(s){try{document.querySelectorAll(s).forEach(function(e){"
            + "  var t=txt(e);var m=t.match(/([\\\\d,]{2,9}(?:\\\\.\\\\d{1,2})?)/);"
            + "  if(m){var v=Number(m[1].replace(/,/g,''));if(v>=20&&v<=300000)cands.push(v);}"
            + "});}catch(e){}});"
            + "if(!cands.length){"
            + "  var b=txt(document.body);"
            + "  var mm=b.match(/[¥￥]\\\\s*([\\\\d,]{3,9}(?:\\\\.\\\\d{1,2})?)/);"
            + "  if(mm){var v2=Number(mm[1].replace(/,/g,''));if(v2>=20&&v2<=300000)cands.push(v2);}"
            + "}"
            + "var body=txt(document.body);"
            + "var buy=/加入购物车|立即购买|立即抢购|立即拼单|单独购买|发起拼单|去结算/.test(body);"
            + "var down=/已下架|已售完|已售罄|无货|到货通知|该商品已下架|商品不存在/.test(body);"
            + "var login=/登录查看价格|请先登录|登录后查看/.test(body);"
            + "var min=cands.length?Math.min.apply(null,cands):0;"
            + "return JSON.stringify({title:title,price:min,buy:buy,down:down,login:login,len:body.length});"
            + "})()";

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());

    public DetailFetcher(Context c) { this.ctx = c.getApplicationContext(); }

    public void fetch(final String url, final Consumer<Result> cb) {
        final WebView web;
        try { web = new WebView(ctx); }
        catch (Throwable t) { Result r = new Result(); r.reason = "无法创建 WebView"; cb.accept(r); return; }

        try {
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setDatabaseEnabled(true);
            s.setLoadsImagesAutomatically(false);
            s.setBlockNetworkImage(true);
            CookieManager.getInstance().setAcceptCookie(true);
            CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        } catch (Throwable ignore) { }

        final boolean[] done = {false};
        final Runnable timeout = () -> {
            if (done[0]) return;
            done[0] = true;
            Result r = new Result();
            r.reason = "加载超时";
            cb.accept(r);
            try { web.destroy(); } catch (Throwable ignore) { }
        };
        ui.postDelayed(timeout, 25000);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                String u = req.getUrl().toString();
                return !(u.startsWith("http") || u.startsWith("about:"));
            }
            @Override public void onPageFinished(WebView v, String u) {
                ui.postDelayed(() -> {
                    if (done[0]) return;
                    try {
                        v.evaluateJavascript(JS, value -> {
                            if (done[0]) return;
                            done[0] = true;
                            ui.removeCallbacks(timeout);
                            cb.accept(parse(value));
                            try { v.destroy(); } catch (Throwable ignore) { }
                        });
                    } catch (Throwable t) {
                        done[0] = true;
                        ui.removeCallbacks(timeout);
                        Result r = new Result(); r.reason = "解析失败";
                        cb.accept(r);
                    }
                }, 3000);
            }
        });
        try { web.loadUrl(url); }
        catch (Throwable t) {
            Result r = new Result(); r.reason = "打开失败"; cb.accept(r);
        }
    }

    private Result parse(String raw) {
        Result r = new Result();
        try {
            String s = raw == null ? "{}" : raw.trim();
            if (s.startsWith("\"") && s.endsWith("\"")) {
                s = s.substring(1, s.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
            }
            JSONObject o = new JSONObject(s);
            r.title = o.optString("title");
            r.price = o.optInt("price");
            boolean login = o.optBoolean("login");
            boolean down = o.optBoolean("down");
            boolean buy = o.optBoolean("buy");
            if (login) { r.reason = "需要登录"; }
            else if (down) { r.reason = "已下架 / 无货"; }
            else if (r.price <= 0) { r.reason = "页面没有可读价格"; }
            else if (!buy) { r.reason = "没有购买按钮（按不可买处理）"; }
            else { r.buyable = true; r.reason = "详情页价格"; }
        } catch (Exception e) {
            r.reason = "解析异常";
        }
        return r;
    }
}
