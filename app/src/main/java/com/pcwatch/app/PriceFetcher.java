package com.pcwatch.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 后台抓价：隐藏 WebView 打开「按价格升序」的搜索结果页，注入 JS 提取该页最低价。
 * 全程不弹界面；用户只需各平台登录一次（Cookie 由系统 CookieManager 持久化）。
 */
public class PriceFetcher {

    public interface Callback { void onDone(JSONArray platforms); }
    public interface OneCallback { void onResult(JSONObject row); }

    /** 搜索页提取：取页面上所有像价格的数字，过滤后取最小值 */
    private static final String JS_SEARCH =
            "(function(){"
            + "var t=(document.body&&document.body.innerText)||'';"
            + "var masked=/登录查看价格|请先登录|登录看更多/.test(t);"
            + "var nums=(t.match(/[¥￥]\\s*[\\d,]{3,9}(?:\\.\\d{1,2})?/g)||[])"
            + "  .map(function(s){return Number(s.replace(/[^\\d.]/g,''))})"
            + "  .filter(function(n){return n>=50&&n<=200000});"
            + "var min=nums.length?Math.min.apply(null,nums):0;"
            + "var box={masked:masked,min:min,count:nums.length,len:t.length,head:t.slice(0,150)};"
            + "return JSON.stringify(box);"
            + "})()";

    /** 详情页提取：单商品价格 + 购买按钮 */
    private static final String JS_DETAIL =
            "(function(){"
            + "var t=(document.body&&document.body.innerText)||'';"
            + "var masked=/登录查看价格|请先登录|登录看更多/.test(t);"
            + "var down=/已下架|已售完|已售罄|无货|到货通知|该商品已下架/.test(t);"
            + "var m=t.match(/[¥￥]\\s*([\\d,]{3,9}(?:\\.\\d{1,2})?)/);"
            + "var buy=/加入购物车|立即购买|立即抢购|立即拼单|单独购买|发起拼单/.test(t);"
            + "return JSON.stringify({masked:masked,down:down,price:m?Number(String(m[1]).replace(/,/g,'')):0,buy:buy,len:t.length});"
            + "})()";

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());

    public PriceFetcher(Context ctx) { this.ctx = ctx.getApplicationContext(); }

    public void fetchAll(final String keyword, final Callback cb) {
        final JSONArray out = new JSONArray();
        final int[] pending = {3};
        final Object lock = new Object();

        Runnable done = () -> {
            boolean all;
            synchronized (lock) { all = --pending[0] == 0; }
            if (all) cb.onDone(out);
        };

        ui.post(() -> fetchSearch("jd", "京东", WatchTargets.jdSearch(keyword), WatchTargets.jdDetail(), r -> { out.put(r); done.run(); }));
        ui.post(() -> fetchSearch("taobao", "淘宝", WatchTargets.taobaoSearch(keyword), null, r -> { out.put(r); done.run(); }));
        ui.post(() -> fetchSearch("pdd", "拼多多", WatchTargets.pddSearch(keyword), null, r -> { out.put(r); done.run(); }));
    }

    /** 先抓搜索页取最低价；失败则回退详情页 */
    private void fetchSearch(final String platform, final String name, final String searchUrl, final String detailUrl, final OneCallback cb) {
        loadAndEval(platform, name, searchUrl, JS_SEARCH, res -> {
            try {
                JSONObject o = new JSONObject(res);
                boolean masked = o.optBoolean("masked");
                int min = o.optInt("min");
                int count = o.optInt("count");
                if (!masked && min > 0) {
                    cb.onResult(row(platform, name, min, true, "搜索结果最低价（共 " + count + " 个报价）", searchUrl));
                    return;
                }
            } catch (Exception ignore) { }
            if (detailUrl == null) {
                cb.onResult(error(platform, name, "搜索页拿不到价格（可能需要登录）"));
                return;
            }
            loadAndEval(platform, name, detailUrl, JS_DETAIL, res2 -> {
                try {
                    JSONObject o = new JSONObject(res2);
                    if (o.optBoolean("masked")) { cb.onResult(error(platform, name, "需要登录（价格已打码）")); return; }
                    if (o.optBoolean("down")) { cb.onResult(error(platform, name, "页面显示下架/无货")); return; }
                    int price = o.optInt("price");
                    boolean buy = o.optBoolean("buy");
                    if (price <= 0) { cb.onResult(error(platform, name, "页面没有可读价格")); return; }
                    cb.onResult(row(platform, name, price, buy, buy ? "详情页价格（有购买按钮）" : "详情页价格（未确认可买）", detailUrl));
                } catch (Exception e) {
                    cb.onResult(error(platform, name, "解析失败：" + e.getMessage()));
                }
            });
        });
    }

    private void loadAndEval(final String platform, final String name, final String url, final String js,
                             final java.util.function.Consumer<String> cb) {
        final WebView web;
        try { web = new WebView(ctx); }
        catch (Throwable t) { cb.accept("{\"masked\":true,\"err\":\"" + t.getMessage() + "\"}"); return; }

        try {
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setLoadsImagesAutomatically(false);
            CookieManager.getInstance().setAcceptCookie(true);
            CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        } catch (Throwable ignore) { }

        final boolean[] finished = {false};
        final Runnable timeout = () -> {
            if (finished[0]) return;
            finished[0] = true;
            cb.accept("{\"masked\":true}");
            try { web.destroy(); } catch (Throwable ignore) { }
        };
        ui.postDelayed(timeout, 22000);

        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String u) {
                ui.postDelayed(() -> {
                    if (finished[0]) return;
                    try {
                        view.evaluateJavascript(js, value -> {
                            if (finished[0]) return;
                            finished[0] = true;
                            ui.removeCallbacks(timeout);
                            cb.accept(unquote(value));
                            try { view.destroy(); } catch (Throwable ignore) { }
                        });
                    } catch (Throwable t) {
                        finished[0] = true;
                        ui.removeCallbacks(timeout);
                        cb.accept("{\"masked\":true}");
                    }
                }, 3000);
            }
        });
        web.loadUrl(url);
    }

    private static String unquote(String raw) {
        if (raw == null) return "{}";
        String s = raw.trim();
        if (s.startsWith("\"") && s.endsWith("\"") && s.length() > 1) {
            s = s.substring(1, s.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return s;
    }

    private JSONObject row(String platform, String name, int price, boolean buyable, String reason, String url) {
        JSONObject o = new JSONObject();
        try {
            o.put("platform", platform);
            o.put("name", name);
            o.put("price", price);
            o.put("buyable", buyable);
            o.put("reason", reason);
            o.put("url", url);
            o.put("source", "webview-search");
            o.put("observedAt", System.currentTimeMillis());
        } catch (Exception ignore) { }
        return o;
    }

    private JSONObject error(String platform, String name, String reason) {
        JSONObject o = new JSONObject();
        try {
            o.put("platform", platform);
            o.put("name", name);
            o.put("price", JSONObject.NULL);
            o.put("buyable", false);
            o.put("reason", reason);
            o.put("source", "webview-search");
            o.put("observedAt", System.currentTimeMillis());
        } catch (Exception ignore) { }
        return o;
    }
}
