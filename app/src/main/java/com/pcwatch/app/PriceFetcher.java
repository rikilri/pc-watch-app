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

    /** 搜索页：抓「标题 + 价格 + 店铺/标签上下文」候选，供型号与渠道双重过滤 */
    private static final String JS =
            "(function(){"
            + "var out=[];var seen={};"
            + "function vis(e){if(!e)return false;if(e.offsetParent!==null)return true;var r=e.getBoundingClientRect();return r.width>2&&r.height>2;}"
            + "var nodes=document.querySelectorAll('li,div,article,a,section');"
            + "for(var i=0;i<nodes.length&&out.length<160;i++){"
            + "  var el=nodes[i];if(!vis(el))continue;"
            + "  var tx=(el.innerText||'').replace(/\\s+/g,' ').trim();"
            + "  if(tx.length<6||tx.length>400)continue;"
            + "  var m=tx.match(/[¥￥]\\s*([\\d,]{3,9}(?:\\.\\d{1,2})?)/);"
            + "  if(!m)continue;"
            + "  var p=Number(m[1].replace(/,/g,''));"
            + "  if(!(p>=30&&p<=200000))continue;"
            + "  var key=tx.slice(0,50);if(seen[key])continue;seen[key]=1;"
            + "  var title=tx.split(/[¥￥]/)[0].slice(0,90);"
            + "  out.push({title:title,blob:tx.slice(0,240),price:p});"
            + "}"
            + "var t=(document.body&&document.body.innerText)||'';"
            + "if(out.length===0&&t){"
            + "  var chunks=t.split(/\\n+/);"
            + "  for(var k=0;k<chunks.length&&out.length<80;k++){"
            + "    var c=(chunks[k]||'').trim();if(c.length<6||c.length>400)continue;"
            + "    var mm=c.match(/[¥￥]\\s*([\\d,]{3,9}(?:\\.\\d{1,2})?)/);"
            + "    if(!mm)continue;var pp=Number(mm[1].replace(/,/g,''));"
            + "    if(!(pp>=30&&pp<=200000))continue;"
            + "    out.push({title:c.slice(0,90),blob:c.slice(0,240),price:pp});"
            + "  }"
            + "}"
            + "var masked=/登录查看价格|请先登录|登录看更多/.test(t);"
            + "return JSON.stringify({masked:masked,len:t.length,items:out});"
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
            out.put(parse(t[0], t[1], res, keyword));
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

    private static String shortTitle(String t) {
        if (t == null) return "";
        return t.length() > 18 ? t.substring(0, 18) + "…" : t;
    }

    private JSONObject parse(String platform, String name, String raw, String keyword) {
        JSONObject o = new JSONObject();
        try {
            JSONObject r = new JSONObject(unquote(raw) == null ? "{}" : unquote(raw));
            boolean masked = r.optBoolean("masked");
            o.put("platform", platform);
            o.put("name", name);
            int pageLen = r.optInt("len");
            if (masked) {
                o.put("price", JSONObject.NULL); o.put("buyable", false);
                o.put("reason", "需要登录（页面提示登录查看价格）");
            } else {
                JSONArray items = r.optJSONArray("items");
                java.util.List<JSONObject> cands = new java.util.ArrayList<>();
                for (int i = 0; items != null && i < items.length(); i++) {
                    JSONObject it = items.optJSONObject(i);
                    if (it != null) cands.add(it);
                }
                JSONObject best = Matcher.pickLowest(keyword, cands, platform);
                if (best == null) {
                    o.put("price", JSONObject.NULL); o.put("buyable", false);
                    if (cands.isEmpty()) {
                        o.put("reason", pageLen > 0
                                ? "页面未解析到商品（正文 " + pageLen + " 字，可能被拦或结构变了）"
                                : "页面打不开（网络或风控拦截）");
                    } else {
                        o.put("reason", "有 " + cands.size() + " 条候选，但没有匹配该型号的");
                    }
                } else {
                    o.put("price", best.optInt("price")); o.put("buyable", true);
                    String shop = best.optString("blob");
                    boolean fb = best.optBoolean("fallback");
                    o.put("reason", fb
                            ? ("未识别店铺 · 型号命中 " + best.optInt("modelOk") + " 条（共 " + best.optInt("total") + "）")
                            : ("可信 " + best.optInt("trustOk") + " 条（型号命中 " + best.optInt("modelOk")
                               + " / 共 " + best.optInt("total") + "）"));
                    o.put("trusted", !fb);
                    o.put("shop", shop.length() > 40 ? shop.substring(0, 40) : shop);
                    o.put("title", best.optString("title"));
                }
            }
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
