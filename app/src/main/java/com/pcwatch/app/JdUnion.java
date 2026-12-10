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

                // 1) 找响应容器（兼容两种命名）
                JSONObject resp = null;
                for (String k : new String[]{"jd_union_open_goods_query_responce",
                        "jd_union_open_goods_query_response"}) {
                    if (root.has(k)) { resp = root.optJSONObject(k); break; }
                }
                if (resp == null) resp = root;

                String code = String.valueOf(resp.opt("code"));
                boolean okCode = "0".equals(code) || "200".equals(code)
                        || "0.0".equals(code) || "null".equals(code);

                if (!okCode) {
                    String msg = resp.optString("msg", "");
                    if (msg.isEmpty()) msg = resp.optString("message", "");
                    err = "code=" + code + (msg.isEmpty() ? "" : " " + msg)
                            + " | " + cut(body, 220);
                } else {
                    // 2) goodsResp 可能是「JSON 字符串」也可能是「对象」，都可
                    JSONObject goods = null;
                    Object gr = resp.opt("goodsResp");
                    if (gr instanceof JSONObject) goods = (JSONObject) gr;
                    else if (gr instanceof String) {
                        try { goods = new JSONObject((String) gr); } catch (Exception ignore) { }
                    }
                    if (goods == null) goods = resp.optJSONObject("goodsResp");

                    // 3) 找 data 数组：goods.data → resp.data → 递归兜底
                    JSONArray data = goods == null ? null : goods.optJSONArray("data");
                    if (data == null) data = resp.optJSONArray("data");
                    if (data == null) data = findArray(root, "data", 0);

                    if (data == null) {
                        err = "返回里没找到商品数组 | " + cut(body, 220);
                    } else {
                        for (int i = 0; i < data.length(); i++) {
                            JSONObject o = data.optJSONObject(i);
                            if (o == null) continue;
                            String title = o.optString("skuName");
                            if (title.isEmpty()) title = o.optString("sku_name");
                            int price = priceOf(o);
                            String shop = shopOf(o);
                            long skuId = o.optLong("skuId");
                            if (skuId == 0) skuId = o.optLong("sku_id");
                            String link = o.optString("materialUrl");
                            if (link.isEmpty()) link = o.optString("material_url");
                            if (link.isEmpty() && skuId > 0) link = "https://item.jd.com/" + skuId + ".html";
                            int sales = o.optInt("goodsSales", o.optInt("inOrderCount30Days", 0));
                            if (title.isEmpty()) continue;
                            out.add(new SearchResult(title, price, "jd", shop, link, sales));
                        }
                        if (out.isEmpty()) err = "商品数组为空 | " + cut(body, 200);
                    }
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
