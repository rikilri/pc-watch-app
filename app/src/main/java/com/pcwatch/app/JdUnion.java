package com.pcwatch.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import com.pcwatch.app.engine.SearchResult;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 京东联盟 API adapter（jd.union.open.goods.query 关键词搜索）。
 * Key 内置 App（构建时注入），用户无感知、不落公开仓库。
 */
public class JdUnion {

    public interface Callback { void onResult(List<SearchResult> items, String error); }

    // ── Key 内置：从 BuildConfig 读，构建时注入，用户无感知 ──
    public static boolean configured(Context c) {
        return BuildConfig.JD_APPKEY != null && !BuildConfig.JD_APPKEY.isEmpty()
                && BuildConfig.JD_SECRET != null && !BuildConfig.JD_SECRET.isEmpty();
    }

    // ── 签名 ──
    static String sign(String secret, TreeMap<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            sb.append(e.getKey()).append(e.getValue());
        }
        String raw = secret + sb + secret;
        return md5(raw).toUpperCase();
    }
    static String md5(String s) {
        try {
            MessageDigest d = MessageDigest.getInstance("MD5");
            byte[] b = d.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }
    static String timestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(new Date());
    }

    // ── 搜索 ──
    public static void search(final Context ctx, final String keyword, final Callback cb) {
        new Thread(() -> {
            List<SearchResult> out = new ArrayList<>();
            String err = null;
            try {
                String appKey = BuildConfig.JD_APPKEY;
                String secret = BuildConfig.JD_SECRET;

                JSONObject req = new JSONObject();
                JSONObject dto = new JSONObject();
                dto.put("keyword", keyword);
                dto.put("pageIndex", 1);
                dto.put("pageSize", 20);
                req.put("goodsReqDTO", dto);

                TreeMap<String, String> params = new TreeMap<>();
                params.put("360buy_param_json", req.toString());
                params.put("app_key", appKey);
                params.put("format", "json");
                params.put("method", "jd.union.open.goods.query");
                params.put("sign_method", "md5");
                params.put("timestamp", timestamp());
                params.put("v", "1.0");
                params.put("sign", sign(secret, params));

                StringBuilder q = new StringBuilder();
                for (Map.Entry<String, String> e : params.entrySet()) {
                    if (q.length() > 0) q.append("&");
                    q.append(e.getKey()).append("=").append(URLEncoder.encode(e.getValue(), "UTF-8"));
                }

                String body = httpGet("https://api.jd.com/routerjson?" + q);

                JSONObject root = new JSONObject(body);

                // 外层容器
                JSONObject resp = null;
                for (String k : new String[]{"jd_union_open_goods_query_responce",
                        "jd_union_open_goods_query_response"}) {
                    if (root.has(k)) { resp = root.optJSONObject(k); break; }
                }
                if (resp == null) resp = root;

                String outerCode = resp.optString("code", "0");

                // 业务结果在 queryResult（JSON 字符串），旧版叫 goodsResp
                String payload = resp.optString("queryResult", "");
                if (payload.isEmpty()) payload = resp.optString("goodsResp", "");

                JSONObject inner = null;
                if (!payload.isEmpty()) {
                    try { inner = new JSONObject(payload); } catch (Exception ignore) { }
                }
                // 兼容：goodsResp 直接是对象
                if (inner == null) inner = resp.optJSONObject("goodsResp");

                if (inner != null) {
                    int innerCode = inner.optInt("code", 0);
                    String innerMsg = inner.optString("message", inner.optString("msg", ""));
                    if (innerCode != 0 && innerCode != 200) {
                        // 业务失败：如 431 未实名
                        if (innerCode == 431) {
                            err = "京东联盟账号未实名，请到 union.jd.com/user 完成实名";
                        } else if (innerCode == 403) {
                            err = "接口权限未开通（你的联盟账号可能还在审核中，通过后自动可用）";
                        } else {
                            err = "京东返回 code=" + innerCode + (innerMsg.isEmpty() ? "" : "：" + innerMsg);
                        }
                    } else {
                        JSONArray data = inner.optJSONArray("data");
                        if (data == null) data = findArray(inner, "data", 0);
                        if (data == null) {
                            err = "返回里没有商品数组 | " + cut(payload, 180);
                        } else {
                            for (int i = 0; i < data.length(); i++) {
                                JSONObject o = data.optJSONObject(i);
                                if (o == null) continue;
                                String title = o.optString("skuName");
                                if (title.isEmpty()) title = o.optString("sku_name");
                                if (title.isEmpty()) continue;
                                int price = priceOf(o);
                                String shop = shopOf(o);
                                long skuId = o.optLong("skuId");
                                if (skuId == 0) skuId = o.optLong("sku_id");
                                String link = o.optString("materialUrl");
                                if (link.isEmpty()) link = o.optString("material_url");
                                if (link.isEmpty() && skuId > 0) link = "https://item.jd.com/" + skuId + ".html";
                                int sales = o.optInt("goodsSales", o.optInt("inOrderCount30Days", 0));
                                out.add(new SearchResult(title, price, "jd", shop, link, sales));
                            }
                            if (out.isEmpty()) err = "搜到 0 条商品（可能该关键词无推广商品）";
                        }
                    }
                } else if (!"0".equals(outerCode) && !"200".equals(outerCode)) {
                    err = "京东返回 code=" + outerCode + " " + resp.optString("msg", "");
                } else {
                    err = "返回结构无法识别 | " + cut(body, 200);
                }
            } catch (Exception e) {
                err = e.getMessage();
            }
            final List<SearchResult> r = out;
            final String fe = err;
            new Handler(Looper.getMainLooper()).post(() -> cb.onResult(r, fe));
        }).start();
    }

    /** 价格：兼容 priceInfo 为对象/字符串，兼容 price / lowestPrice / lowestCouponPrice */
    static int priceOf(JSONObject o) {
        JSONObject pi = o.optJSONObject("priceInfo");
        if (pi == null) {
            Object raw = o.opt("priceInfo");
            if (raw instanceof String) {
                try { pi = new JSONObject((String) raw); } catch (Exception ignore) { }
            }
        }
        double p = 0;
        if (pi != null) {
            p = pi.optDouble("lowestPrice", 0);
            if (p <= 0) p = pi.optDouble("price", 0);
            if (p <= 0) p = pi.optDouble("lowestCouponPrice", 0);
        }
        if (p <= 0) p = o.optDouble("price", 0);
        if (p <= 0) p = o.optDouble("wlPrice", 0);
        return (int) Math.round(p);
    }

    static String shopOf(JSONObject o) {
        JSONObject si = o.optJSONObject("shopInfo");
        if (si == null) {
            Object raw = o.opt("shopInfo");
            if (raw instanceof String) {
                try { si = new JSONObject((String) raw); } catch (Exception ignore) { }
            }
        }
        if (si == null) return "";
        String n = si.optString("shopName");
        return n.isEmpty() ? si.optString("shop_name") : n;
    }

    /** 递归找第一个名为 name 的数组（深度上限 4） */
    static JSONArray findArray(Object node, String name, int depth) {
        if (node == null || depth > 4) return null;
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            JSONArray direct = o.optJSONArray(name);
            if (direct != null) return direct;
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) {
                JSONArray r = findArray(o.opt(it.next()), name, depth + 1);
                if (r != null) return r;
            }
        } else if (node instanceof String) {
            try { return findArray(new JSONObject((String) node), name, depth + 1); }
            catch (Exception ignore) { return null; }
        }
        return null;
    }

    static String cut(String s, int n) {
        if (s == null) return "";
        s = s.replace("\n", " ");
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }

    static String httpGet(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 12)");
        int code = c.getResponseCode();
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        c.disconnect();
        return bo.toString("UTF-8");
    }
}
