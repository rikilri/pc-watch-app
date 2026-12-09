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

import java.util.function.Consumer;

/**
 * 隐藏 WebView 抓价：用用户自己的登录态打开「价格升序」搜索结果页，取最低价。
 * 全程后台，不起任何前台界面。
 */
public class PriceFetcher {

    public interface Callback { void onDone(JSONArray platforms); }

    private static final String JS =
            "(function(){"
            + "var t=(document.body&&document.body.innerText)||'';"
            + "var masked=/登录查看价格|请先登录|登录看更多/.test(t);"
            + "var nums=(t.match(/[¥￥]\\s*[\\d,]{3,9}(?:\\.\\d{1,2})?/g)||[])"
            + "  .map(function(s){return Number(s.replace(/[^\\d.]/g,''))})"
            + "  .filter(function(n){return n>=50&&n<=200000});"
            + "var min=nums.length?Math.min.apply(null,nums):0;"
            + "return JSON.stringify({masked:masked,min:min,count:nums.length});"
            + "})()";

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());

    public PriceFetcher(Context ctx) { this.ctx = ctx.getApplicationContext(); }

    /** 抓一个商品的三平台价格，串行执行后回调 */
    public void fetchProduct(final String keyword, final Callback cb) {
        final JSONArray out = new JSONArray();
        final String[][] targets = {
                {"jd", "京东", WatchTargets.jdSearch(keyword)},
                {"taobao", "淘宝", WatchTargets.taobaoSearch(keyword)},
                {"pdd", "拼多多", WatchTargets.pddSearch(keyword)}
        };
        final int[] idx = {0};
        fetchNext(targets, idx, out, keyword, cb);
    }

    private void fetchNext(final String[][] targets, final int[] idx, final JSONArray out,
                           final String keyword, final Callback cb) {
        if (idx[0] >= targets.length) { cb.onDone(out); return; }
        final String[] t = targets[idx[0]];
        ui.post(() -> load(t[2], JS, res -> {
            out.put(parse(t[0], t[1], res));
            idx[0]++;
            fetchNext(targets, idx, out, keyword, cb);
        }));
    }

    private void load(final String url, final String js, final Consumer<String> cb) {
        final WebView web;
        try { web = new WebView(ctx); }
        catch (Throwable e) { cb.accept("{\"masked\":true,\"err\":1}"); return; }

        try {
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setLoadsImagesAutomatically(false);
            s.setBlockNetworkImage(true);
            CookieManager.getInstance().setAcceptCookie(true);
            CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        } catch (Throwable ignore) { }

        final boolean[] done = {false};
        final Runnable timeout = () -> {
            if (done[0]) return;
            done[0] = true;
            cb.accept("{\"masked\":true,\"timeout\":1}");
            try { web.destroy(); } catch (Throwable ignore) { }
        };
        ui.postDelayed(timeout, 20000);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, android.webkit.WebResourceRequest r) {
                String u = r.getUrl().toString();
                return !(u.startsWith("http") || u.startsWith("about:"));
            }
            @Override public void onPageFinished(WebView v, String u) {
                ui.postDelayed(() -> {
                    if (done[0]) return;
                    try {
                        v.evaluateJavascript(js, value -> {
                            if (done[0]) return;
                            done[0] = true;
                            ui.removeCallbacks(timeout);
                            cb.accept(unquote(value));
                            try { v.destroy(); } catch (Throwable ignore) { }
                        });
                    } catch (Throwable t) {
                        done[0] = true;
                        ui.removeCallbacks(timeout);
                        cb.accept("{\"masked\":true}");
                    }
                }, 2600);
            }
        });
        try { web.loadUrl(url); } catch (Throwable t) { cb.accept("{\"masked\":true}"); }
    }

    private JSONObject parse(String platform, String name, String raw) {
        JSONObject o = new JSONObject();
        try {
            JSONObject r = new JSONObject(unquote(raw) == null ? "{}" : unquote(raw));
            boolean masked = r.optBoolean("masked");
            int min = r.optInt("min");
            int count = r.optInt("count");
            o.put("platform", platform);
            o.put("name", name);
            if (masked) { o.put("price", JSONObject.NULL); o.put("buyable", false); o.put("reason", "需要登录"); }
            else if (min <= 0) { o.put("price", JSONObject.NULL); o.put("buyable", false); o.put("reason", "未读到价格"); }
            else { o.put("price", min); o.put("buyable", true); o.put("reason", "最低价（" + count + " 个报价）"); }
            o.put("observedAt", System.currentTimeMillis());
        } catch (Exception e) {
            try { o.put("platform", platform); o.put("name", name); o.put("buyable", false); o.put("reason", "解析失败"); } catch (Exception ignore) { }
        }
        return o;
    }

    private static String unquote(String raw) {
        if (raw == null) return "{}";
        String s = raw.trim();
        if (s.length() > 1 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        return s;
    }
}
