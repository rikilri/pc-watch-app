package com.pcwatch.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 本地存储：商品清单、最近价格、历史涨跌、设置。全部只存在本机。 */
public class Store {

    private final SharedPreferences sp;

    public Store(Context c) { sp = c.getSharedPreferences("pcwatch", Context.MODE_PRIVATE); }

    // ── 商品清单 ────────────────────────────────
    public List<String> products() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString("products", "[]"));
            for (int i = 0; i < arr.length(); i++) out.add(arr.getString(i));
        } catch (Exception ignore) { }
        if (out.isEmpty()) { out.add(WatchTargets.DEFAULT_KEYWORD); saveProducts(out); }
        return out;
    }

    public void saveProducts(List<String> list) {
        JSONArray arr = new JSONArray();
        for (String s : list) arr.put(s);
        sp.edit().putString("products", arr.toString()).apply();
    }

    public void addProduct(String kw) {
        List<String> list = products();
        if (!list.contains(kw)) { list.add(kw); saveProducts(list); }
    }

    public void removeProduct(String kw) {
        List<String> list = products();
        list.remove(kw);
        if (list.isEmpty()) list.add(WatchTargets.DEFAULT_KEYWORD);
        saveProducts(list);
    }

    // ── 抓取结果（按商品+平台） ───────────────────
    public void saveResult(String kw, JSONArray platforms) {
        try {
            JSONObject all = new JSONObject(sp.getString("results", "{}"));
            all.put(kw, platforms);
            sp.edit().putString("results", all.toString())
              .putString("lastTime", now())
              .putLong("lastAt", System.currentTimeMillis()).apply();
        } catch (Exception ignore) { }
    }

    public JSONArray resultOf(String kw) {
        try {
            JSONObject all = new JSONObject(sp.getString("results", "{}"));
            return all.optJSONArray(kw);
        } catch (Exception e) { return null; }
    }

    public String lastTime() { return sp.getString("lastTime", ""); }

    /** 上次抓取完成的时间戳（ms），0 表示从未抓过 */
    public long lastFetchAt() { return sp.getLong("lastAt", 0L); }

    // ── 上次价格（算涨跌） ────────────────────────
    public int lastPrice(String kw, String platform) {
        try {
            JSONObject m = new JSONObject(sp.getString("prices", "{}"));
            return m.optInt(kw + "|" + platform, 0);
        } catch (Exception e) { return 0; }
    }

    public void setPrice(String kw, String platform, int price) {
        try {
            JSONObject m = new JSONObject(sp.getString("prices", "{}"));
            m.put(kw + "|" + platform, price);
            sp.edit().putString("prices", m.toString()).apply();
        } catch (Exception ignore) { }
    }

    /** 追加一次历史价格：{t:时间戳ms, p:价格}，最多保留 200 条 */
    public void appendHistory(String kw, int price) {
        if (price <= 0) return;
        try {
            JSONArray a = new JSONArray(sp.getString("hist2|" + kw, "[]"));
            JSONArray out = new JSONArray();
            long now = System.currentTimeMillis();
            // 同一分钟内重复抓取则覆盖最后一条，避免曲线锯齿
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                if (i == a.length() - 1 && now - o.optLong("t") < 60_000L) continue;
                out.put(o);
            }
            JSONObject item = new JSONObject();
            item.put("t", now);
            item.put("p", price);
            out.put(item);
            while (out.length() > 200) {
                JSONArray t = new JSONArray();
                for (int i = 1; i < out.length(); i++) t.put(out.getJSONObject(i));
                out = t;
            }
            sp.edit().putString("hist2|" + kw, out.toString()).apply();
        } catch (Exception ignore) { }
    }

    /** 读取历史：返回 [时间戳, 价格] 数组，可按天数过滤 */
    public java.util.List<long[]> history(String kw, long sinceMs) {
        java.util.List<long[]> out = new java.util.ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("hist2|" + kw, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                long t = o.optLong("t");
                int p = o.optInt("p");
                if (p <= 0) continue;
                if (sinceMs > 0 && t < sinceMs) continue;
                out.add(new long[]{t, p});
            }
        } catch (Exception ignore) { }
        return out;
    }

    // ── 设置 ────────────────────────────────────
    public int intervalMinutes() { return sp.getInt("intervalMin", 60); }
    public void setIntervalMinutes(int m) { sp.edit().putInt("intervalMin", m).apply(); }
    public boolean wifiOnly() { return sp.getBoolean("wifiOnly", false); }
    public void setWifiOnly(boolean v) { sp.edit().putBoolean("wifiOnly", v).apply(); }
    public boolean disclaimerAccepted() { return sp.getBoolean("disclaimer", false); }
    public void acceptDisclaimer() { sp.edit().putBoolean("disclaimer", true).apply(); }

    private String now() {
        return new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date());
    }
}
