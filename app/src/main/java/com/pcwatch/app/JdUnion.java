package com.pcwatch.app;

import android.content.Context;
import android.content.SharedPreferences;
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
 * Key 存手机本地 SharedPreferences，不上云、不进仓库。
 */
public class JdUnion {

    public interface Callback { void onResult(List<SearchResult> items, String error); }

    // ── Key 存取 ──
    public static boolean configured(Context c) {
        SharedPreferences sp = c.getSharedPreferences("pcwatch", Context.MODE_PRIVATE);
        return !sp.getString("jd_appkey", "").isEmpty() && !sp.getString("jd_secret", "").isEmpty();
    }
    public static void saveKeys(Context c, String appKey, String secret) {
        c.getSharedPreferences("pcwatch", Context.MODE_PRIVATE).edit()
                .putString("jd_appkey", appKey).putString("jd_secret", secret).apply();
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
                SharedPreferences sp = ctx.getSharedPreferences("pcwatch", Context.MODE_PRIVATE);
                String appKey = sp.getString("jd_appkey", "");
                String secret = sp.getString("jd_secret", "");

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
                JSONObject resp = root.optJSONObject("jd_union_open_goods_query_responce");
                if (resp == null) resp = root.optJSONObject("jd_union_open_goods_query_response");
                String code = resp == null ? "" : resp.optString("code");
                if (!"0".equals(code) && !"200".equals(code)) {
                    err = resp == null ? body : resp.optString("msg", "code=" + code);
                } else {
                    JSONArray data = resp.optJSONObject("goodsResp").optJSONArray("data");
                    for (int i = 0; data != null && i < data.length(); i++) {
                        JSONObject o = data.optJSONObject(i);
                        String title = o.optString("skuName");
                        int price = (int) Math.round(o.optJSONObject("priceInfo").optDouble("price", 0));
                        String shop = o.optJSONObject("shopInfo").optString("shopName");
                        long skuId = o.optLong("skuId");
                        String link = o.has("materialUrl") && !o.optString("materialUrl").isEmpty()
                                ? o.optString("materialUrl") : "https://item.jd.com/" + skuId + ".html";
                        int sales = o.optInt("goodsSales", 0);
                        out.add(new SearchResult(title, price, "jd", shop, link, sales));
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
