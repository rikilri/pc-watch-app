package com.pcwatch.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.pcwatch.app.engine.SearchResult;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** 拼多多 adapter：pdd.ddk.goods.search（多多进宝关键词搜索）。价格单位是分 */
public class PddUnion {

    public interface Callback { void onResult(List<SearchResult> items, String error); }

    public static boolean configured() {
        return BuildConfig.PDD_CLIENT_ID != null && !BuildConfig.PDD_CLIENT_ID.isEmpty()
                && BuildConfig.PDD_SECRET != null && !BuildConfig.PDD_SECRET.isEmpty();
    }

    public static void search(final Context ctx, final String keyword, final Callback cb) {
        new Thread(() -> {
            List<SearchResult> out = new ArrayList<>();
            String err = null;
            try {
                TreeMap<String, String> p = new TreeMap<>();
                p.put("type", "pdd.ddk.goods.search");
                p.put("client_id", BuildConfig.PDD_CLIENT_ID);
                p.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
                p.put("keyword", keyword);
                p.put("page", "1");
                p.put("page_size", "20");
                p.put("sort_type", "2");  // 价格升序：实测最稳，sort_type=0 对部分关键词返回空
                String pddSign = JdUnion.md5(BuildConfig.PDD_SECRET
                        + joinSorted(p) + BuildConfig.PDD_SECRET).toUpperCase();
                p.put("sign", pddSign);

                StringBuilder q = new StringBuilder();
                for (Map.Entry<String, String> e : p.entrySet()) {
                    if (q.length() > 0) q.append("&");
                    q.append(e.getKey()).append("=").append(URLEncoder.encode(e.getValue(), "UTF-8"));
                }
                String body = JdUnion.httpGet("https://gw-api.pinduoduo.com/api/router?" + q);
                JSONObject root = new JSONObject(body);

                if (root.has("error_response")) {
                    JSONObject e = root.optJSONObject("error_response");
                    err = "拼多多 code=" + e.optInt("error_code")
                            + "：" + e.optString("error_msg", e.optString("sub_msg", ""));
                } else {
                    JSONObject resp = root.optJSONObject("goods_search_response");
                    if (resp == null) err = "返回结构无法识别 | " + JdUnion.cut(body, 200);
                    else {
                        JSONArray arr = resp.optJSONArray("goods_list");
                        if (arr == null) err = "没有商品数据 | " + JdUnion.cut(body, 180);
                        else {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject o = arr.optJSONObject(i);
                                if (o == null) continue;
                                String title = o.optString("goods_name");
                                if (title.isEmpty()) continue;
                                int price = o.optInt("min_group_price", o.optInt("min_normal_price", 0)) / 100;
                                String shop = o.optString("mall_name", "");
                                String sign = o.optString("goods_sign", "");
                                long gid = o.optLong("goods_id");
                                String link = sign.isEmpty()
                                        ? (gid > 0 ? "https://mobile.yangkeduo.com/goods.html?goods_id=" + gid : "")
                                        : "https://mobile.yangkeduo.com/goods.html?goods_sign=" + sign;
                                int sales = o.optInt("sales_tip", 0);
                                out.add(new SearchResult(title, price, "pdd", shop, link, sales));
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

    private static String joinSorted(TreeMap<String, String> p) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : p.entrySet()) sb.append(e.getKey()).append(e.getValue());
        return sb.toString();
    }
}
