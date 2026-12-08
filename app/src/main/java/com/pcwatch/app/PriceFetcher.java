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
 * 后台抓价：用不可见的 WebView 带用户 Cookie 打开商品页，注入 JS 读价格。
 * 全程不弹界面、不切前台。每个平台一次只抓一个商品，串行执行。
 */
public class PriceFetcher {

    public interface Callback { void onDone(JSONArray platforms); }

    private static final String JS_EXTRACT = "(function(){"
            + "var t=(document.body&&document.body.innerText)||'';"
            + "var masked=/登录查看价格|登录看更多|请先登录/.test(t);"
            + "var down=/已下架|已售完|已售罄|无货|到货通知|该商品已下架/.test(t);"
            + "var m=t.match(/[¥￥]\\s*([\\d,]{3,9}(?:\\.\\d{1,2})?)/)||t.match(/\"price\"\\s*:\\s*\"?([\\d.]{3,9})/);"
            + "var buy=/加入购物车|立即购买|立即抢购|立即拼单|单独购买|发起拼单/.test(t);"
            + "return JSON.stringify({masked:masked,down:down,price:m?Number(String(m[1]).replace(/,/g,'')):0,buy:buy,len:t.length,head:t.slice(0,120)});"
            + "})()";

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());

    public PriceFetcher(Context ctx) { this.ctx = ctx.getApplicationContext(); }

    public void fetchAll(final Callback cb) {
        final JSONArray out = new JSONArray();
        final int[] pending = {2};
        final String[] done = new String[2];

        // 京东（必抓）
        ui.post(() -> fetchOne("jd", "京东", WatchTargets.JD_URL, r -> {
            out.put(r);
            if (--pending[0] == 0) cb.onDone(out);
        }));

        // 淘宝 / 拼多多（配置了才抓；没配就写占位）
        ui.post(() -> {
            if (WatchTargets.TAOBAO_ID.isEmpty()) {
                out.put(placeholder("taobao", "淘宝", "未配置商品ID"));
                if (--pending[0] == 0) cb.onDone(out);
            } else {
                fetchOne("taobao", "淘宝", WatchTargets.taobaoUrl(), r -> {
                    out.put(r);
                    if (--pending[0] == 0) cb.onDone(out);
                });
            }
        });
        ui.post(() -> {
            if (WatchTargets.PDD_ID.isEmpty()) {
                out.put(placeholder("pdd", "拼多多", "未配置商品ID"));
                if (--pending[0] == 0) cb.onDone(out);
            } else {
                fetchOne("pdd", "拼多多", WatchTargets.pddUrl(), r -> {
                    out.put(r);
                    if (--pending[0] == 0) cb.onDone(out);
                });
            }
        });
    }

    public interface OneCallback { void onResult(JSONObject row); }

    private void fetchOne(final String platform, final String name, final String url, final OneCallback cb) {
        final WebView web;
        try {
            web = new WebView(ctx);
        } catch (Throwable t) {
            cb.onResult(error(platform, name, "无法创建 WebView：" + t.getMessage()));
            return;
        }
        try {
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setUserAgentString(s.getUserAgentString());
            CookieManager.getInstance().setAcceptCookie(true);
            CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        } catch (Throwable ignore) { }

        final boolean[] finished = {false};
        final Runnable timeout = () -> {
            if (finished[0]) return;
            finished[0] = true;
            cb.onResult(error(platform, name, "加载超时"));
            web.destroy();
        };
        ui.postDelayed(timeout, 25000);

        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String u) {
                ui.postDelayed(() -> {
                    if (finished[0]) return;
                    view.evaluateJavascript(JS_EXTRACT, value -> {
                        if (finished[0]) return;
                        finished[0] = true;
                        ui.removeCallbacks(timeout);
                        cb.onResult(parse(platform, name, url, value));
                        view.destroy();
                    });
                }, 3500);
            }
        });
        web.loadUrl(url);
    }

    private JSONObject parse(String platform, String name, String url, String raw) {
        try {
            String json = raw;
            if (json != null && json.startsWith("\"") && json.endsWith("\"")) {
                json = json.substring(1, json.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
            }
            JSONObject o = new JSONObject(json == null ? "{}" : json);
            boolean masked = o.optBoolean("masked");
            boolean down = o.optBoolean("down");
            boolean buy = o.optBoolean("buy");
            int price = o.optInt("price");
            String reason;
            boolean ok;
            if (masked) { ok = false; reason = "需要登录（价格已打码）"; }
            else if (down) { ok = false; reason = "页面显示下架/无货"; }
            else if (price <= 0) { ok = false; reason = "页面没有可读价格"; }
            else if (!buy) { ok = false; reason = "没有购买按钮，按不可买处理"; }
            else { ok = true; reason = "页面价格 + 购买按钮"; }
            JSONObject row = new JSONObject();
            row.put("platform", platform);
            row.put("name", name);
            row.put("price", ok ? price : JSONObject.NULL);
            row.put("buyable", ok);
            row.put("reason", reason);
            row.put("url", url);
            row.put("source", "webview");
            row.put("observedAt", System.currentTimeMillis());
            return row;
        } catch (Exception e) {
            return error(platform, name, "解析失败：" + e.getMessage());
        }
    }

    private JSONObject placeholder(String platform, String name, String reason) {
        return error(platform, name, reason);
    }

    private JSONObject error(String platform, String name, String reason) {
        JSONObject row = new JSONObject();
        try {
            row.put("platform", platform);
            row.put("name", name);
            row.put("price", JSONObject.NULL);
            row.put("buyable", false);
            row.put("reason", reason);
            row.put("source", "webview");
            row.put("observedAt", System.currentTimeMillis());
        } catch (Exception ignore) { }
        return row;
    }

    /** 清掉某平台 Cookie（退出登录用） */
    public static void clearCookies(String platform) {
        String host = "jd".equals(platform) ? "https://m.jd.com"
                : "taobao".equals(platform) ? "https://m.taobao.com"
                : "https://mobile.yangkeduo.com";
        CookieManager.getInstance().setCookie(host, "pt_key=; Max-Age=0");
        CookieManager.getInstance().flush();
    }
}
