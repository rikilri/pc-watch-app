package com.pcwatch.app;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.pcwatch.app.engine.SearchResult;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * 三平台搜索页抓取器：带登录态（CookieManager 共享）的隐藏 WebView，
 * 加载平台搜索页 → 等 JS 渲染 → 注入解析脚本 → 返回商品列表。
 *
 * 不依赖联盟 API，不需要审核；代价是页面改版要维护解析脚本。
 */
public class WebScraper {

    public interface Callback { void onResult(List<SearchResult> items, String error); }

    /** 三平台搜索 URL */
    public static String searchUrl(String platform, String keyword) {
        String kw;
        try { kw = URLEncoder.encode(keyword, "UTF-8"); } catch (Exception e) { kw = keyword; }
        switch (platform) {
            case "jd":
                return "https://so.m.jd.com/ware/search.action?keyword=" + kw;
            case "taobao":
                return "https://s.m.taobao.com/h5?q=" + kw;
            case "pdd":
                return "https://mobile.yangkeduo.com/search_result.html?search_key=" + kw;
            default:
                return "";
        }
    }

    /**
     * 通用解析脚本：不依赖具体 class 名，靠"价格节点 + 向上找卡片"启发式。
     * 三平台页面结构不同，但都符合"卡片里有标题 + ¥价格 + 链接"的共性。
     */
    private static final String EXTRACT_JS =
            "(function(){"
            + "function txt(e){return (e&&e.innerText?e.innerText:'').replace(/\\s+/g,' ').trim();}"
            + "function abs(u){try{return new URL(u,location.href).href}catch(e){return u}}"
            + "var out=[],seen={};"
            // 1) 收集价格节点：文本形如 ¥2,879 / 2,879.00 / ￥2879
            + "var nodes=document.querySelectorAll('span,div,em,i,b,strong,p');"
            + "var priceEls=[];"
            + "for(var i=0;i<nodes.length;i++){"
            + "  var el=nodes[i];"
            + "  if(el.children&&el.children.length>2)continue;"
            + "  var t=(el.textContent||'').replace(/\\s/g,'');"
            + "  if(!t||t.length>14)continue;"
            + "  var m=t.match(/^[¥￥]?([\\d,]{2,9}(?:\\.\\d{1,2})?)$/);"
            + "  if(!m)continue;"
            + "  var v=parseFloat(m[1].replace(/,/g,''));"
            + "  if(!(v>=1&&v<=1000000))continue;"
            + "  priceEls.push({el:el,price:v,sym:/[¥￥]/.test(t)});"
            + "}"
            // 2) 每个价格向上找"合理卡片"：文本 10~300 字 + 含链接
            + "for(var k=0;k<priceEls.length&&out.length<30;k++){"
            + "  var pe=priceEls[k],card=pe.el.parentElement;"
            + "  for(var d=0;d<6&&card;d++){"
            + "    var ct=txt(card);"
            + "    if(ct.length>350)break;"
            + "    if(ct.length>=12){"
            + "      var a=card.querySelector('a[href]');"
            + "      var key=ct.slice(0,50);"
            + "      if(!seen[key]){"
            + "        seen[key]=1;"
            + "        var title=ct.replace(/[¥￥]\\s*[\\d,.]+/g,'').trim().slice(0,110);"
            + "        out.push({title:title,price:pe.price,"
            + "          shop:(ct.match(/(?:旗舰店|专营店|专卖店|自营|小店|店铺)[^\\s]{0,12}/)||[''])[0],"
            + "          link:a?abs(a.getAttribute('href')):location.href});"
            + "      }"
            + "      break;"
            + "    }"
            + "    card=card.parentElement;"
            + "  }"
            + "}"
            + "var body=txt(document.body);"
            + "var throttled=/当前人数过多|请前往京东APP|访问受限|稍后再试|系统繁忙/.test(body)&&out.length===0;"
            + "var needLogin=/请登录|登录后查看|立即登录|账号登录/.test(body)&&out.length===0;"
            + "return JSON.stringify({n:out.length,needLogin:needLogin,throttled:throttled,items:out});"
            + "})()";

    public static void search(Context ctx, ViewGroup host, final String platform,
                              final String keyword, final Callback cb) {
        final WebView web;
        try {
            web = new WebView(ctx.getApplicationContext());
        } catch (Throwable t) {
            cb.onResult(new ArrayList<SearchResult>(), "无法创建 WebView");
            return;
        }
        try {
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setDatabaseEnabled(true);
            s.setUseWideViewPort(true);
            s.setLoadWithOverviewMode(true);
            s.setUserAgentString(s.getUserAgentString().replace("; wv", ""));
            CookieManager.getInstance().setAcceptCookie(true);
            CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        } catch (Throwable ignore) { }

        web.setBackgroundColor(Color.TRANSPARENT);
        if (host != null) host.addView(web, new ViewGroup.LayoutParams(1, 1));

        final boolean[] done = {false};
        final Handler ui = new Handler(Looper.getMainLooper());

        final Runnable finish = () -> {
            if (done[0]) return;
            done[0] = true;
            try { if (host != null) host.removeView(web); } catch (Throwable ignore) { }
            try { web.destroy(); } catch (Throwable ignore) { }
        };

        final Runnable timeout = () -> {
            if (done[0]) return;
            finish.run();
            cb.onResult(new ArrayList<SearchResult>(), "加载超时");
        };
        ui.postDelayed(timeout, 12000);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                String u = req.getUrl().toString();
                return !(u.startsWith("http") || u.startsWith("about:"));
            }
            @Override public void onPageFinished(WebView v, String url) {
                // 平台是纯前端渲染，等 2.5 秒让卡片出来
                ui.postDelayed(() -> {
                    if (done[0]) return;
                    try {
                        v.evaluateJavascript(EXTRACT_JS, value -> {
                            if (done[0]) return;
                            ui.removeCallbacks(timeout);
                            List<SearchResult> list = new ArrayList<>();
                            String err = null;
                            try {
                                String raw = value == null ? "{}" : value;
                                if (raw.startsWith("\"") && raw.endsWith("\"")) {
                                    raw = raw.substring(1, raw.length() - 1)
                                            .replace("\\\"", "\"").replace("\\\\", "\\");
                                }
                                JSONObject o = new JSONObject(raw);
                                JSONArray arr = o.optJSONArray("items");
                                for (int i = 0; arr != null && i < arr.length(); i++) {
                                    JSONObject it = arr.optJSONObject(i);
                                    if (it == null) continue;
                                    String title = it.optString("title");
                                    int price = (int) Math.round(it.optDouble("price", 0));
                                    if (title.isEmpty() || price <= 0) continue;
                                    list.add(new SearchResult(title, price, platform,
                                            it.optString("shop"), it.optString("link"), 0));
                                }
                                if (list.isEmpty()) {
                                    if (o.optBoolean("throttled")) {
                                        err = "平台限流（网页版被拦，京东需用联盟 API 或 App）";
                                    } else if (o.optBoolean("needLogin")) {
                                        err = "需要登录（请先在 App 里登录该平台）";
                                    } else {
                                        err = "页面没解析到商品（可能改版）";
                                    }
                                }
                            } catch (Exception e) {
                                err = "解析异常：" + e.getMessage();
                            }
                            finish.run();
                            cb.onResult(list, err);
                        });
                    } catch (Throwable t) {
                        finish.run();
                        cb.onResult(new ArrayList<SearchResult>(), "注入失败");
                    }
                }, 2500);
            }
        });

        try {
            web.loadUrl(searchUrl(platform, keyword));
        } catch (Throwable t) {
            finish.run();
            cb.onResult(new ArrayList<SearchResult>(), "打开失败");
        }
    }

    /** 登录态是否可用（有身份 cookie 才算） */
    public static boolean likelyLoggedIn(String platform) {
        try {
            CookieManager cm = CookieManager.getInstance();
            String[][] probes;
            if ("jd".equals(platform)) {
                probes = new String[][]{{"https://so.m.jd.com/", "pt_key"}, {"https://www.jd.com/", "pt_pin"}};
            } else if ("taobao".equals(platform)) {
                probes = new String[][]{{"https://s.m.taobao.com/", "tracknick"}, {"https://www.taobao.com/", "_nk_"}};
            } else {
                probes = new String[][]{{"https://mobile.yangkeduo.com/", "PDDAccessToken"}};
            }
            for (String[] p : probes) {
                String ck = cm.getCookie(p[0]);
                if (ck != null && ck.contains(p[1])) return true;
            }
        } catch (Throwable ignore) { }
        return false;
    }
}
