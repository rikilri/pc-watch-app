package com.pcwatch.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.pcwatch.app.engine.SearchResult;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * 淘宝客 adapter：taobao.tbk.dg.material.optional（关键词搜商品）。
 * Key 内置（构建时注入），用户无感知。
 */
public class TaobaoUnion {

    public interface Callback { void onResult(List<SearchResult> items, String error); }

    public static boolean configured() {
        return BuildConfig.TB_APPKEY != null && !BuildConfig.TB_APPKEY.isEmpty()
                && BuildConfig.TB_SECRET != null && !BuildConfig.TB_SECRET.isEmpty()
                && BuildConfig.TB_ADZONE != null && !BuildConfig.TB_ADZONE.isEmpty();
    }

    static String sign(String secret, TreeMap<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) sb.append(e.getKey()).append(e.getValue());
        return JdUnion.md5(secret + sb + secret).toUpperCase();
    }

    public static void search(final Context ctx, final String keyword, final Callback cb) {
        new Thread(() -> {
            List<SearchResult> out = new ArrayList<>();
            String err = null;
            try {
                TreeMap<String, String> p = new TreeMap<>();
                p.put("app_key", BuildConfig.TB_APPKEY);
                p.put("method", "taobao.tbk.dg.material.optional");
                p.put("format", "json");
                p.put("v", "2.0");
                p.put("sign_method", "md5");
                p.put("timestamp", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()));
                p.put("q", keyword);
                p.put("adzone_id", BuildConfig.TB_ADZONE);
                p.put("page_no", "1");
                p.put("page_size", "20");
                p.put("sign", sign(BuildConfig.TB_SECRET, p));

                StringBuilder q = new StringBuilder();
                for (Map.Entry<String, String> e : p.entrySet()) {
                    if (q.length() > 0) q.append("&");
                    q.append(e.getKey()).append("=").append(URLEncoder.encode(e.getValue(), "UTF-8"));
                }
                String body = JdUnion.httpGet("https://eco.taobao.com/router/rest?" + q);
                JSONObject root = new JSONObject(body);

                if (root.has("error_response")) {
                    JSONObject e = root.optJSONObject("error_response");
                    err = "淘宝客 code=" + e.optInt("code") + "：" + e.optString("msg", e.optString("sub_msg", ""));
                } else {
                    JSONObject resp = root.optJSONObject("tbk_dg_material_optional_response");
                    if (resp == null) err = "返回结构无法识别 | " + JdUnion.cut(body, 200);
                    else {
                        JSONObject rl = resp.optJSONObject("result_list");
                        JSONArray arr = rl == null ? null : rl.optJSONArray("map_data");
                        if (arr == null) arr = JdUnion.findArray(resp, "map_data", 0);
                        if (arr == null) err = "没有商品数据 | " + JdUnion.cut(body, 180);
                        else {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject o = arr.optJSONObject(i);
                                if (o == null) continue;
                                String title = o.optString("title");
                                if (title.isEmpty()) title = o.optString("short_title");
                                if (title.isEmpty()) continue;
                                int price = parsePrice(o.optString("zk_final_price", o.optString("reserve_price", "0")));
                                String shop = o.optString("shop_title", o.optString("nick", ""));
                                long iid = o.optLong("num_iid");
                                String link = o.optString("item_url");
                                if (link.isEmpty() && iid > 0) link = "https://item.taobao.com/item.htm?id=" + iid;
                                int sales = o.optInt("volume", 0);
                                out.add(new SearchResult(title, price, "taobao", shop, link, sales));
                            }
                            if (out.isEmpty()) err = "搜到 0 条（关键词无推广商品或权限不足）";
                        }
                    }
                }
            } catch (Exception e) {
                err = e.getClass().getSimpleName() + ": " + e.getMessage();
            }
            final List<SearchResult> r = out;
            final String fe = err;
            new Handler(Looper.getMainLooper()).post(() -> cb.onResult(r, fe));
        }).start();
    }

    private static int parsePrice(String s) {
        try { return (int) Math.round(Double.parseDouble(s)); } catch (Exception e) { return 0; }
    }
}
