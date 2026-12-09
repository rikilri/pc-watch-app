package com.pcwatch.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 绑定商品存储：{key, platform, itemId, url, title, price, at} + 每个商品的价格历史 */
public class ProductStore {

    public static class Product {
        public String key, platform, itemId, url, title;
        public int price;
        public long at;
    }

    private final SharedPreferences sp;

    public ProductStore(Context c) { sp = c.getSharedPreferences("pcwatch", Context.MODE_PRIVATE); }

    public List<Product> all() {
        List<Product> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("products2", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                Product p = new Product();
                p.key = o.optString("key");
                p.platform = o.optString("platform");
                p.itemId = o.optString("itemId");
                p.url = o.optString("url");
                p.title = o.optString("title");
                p.price = o.optInt("price");
                p.at = o.optLong("at");
                if (p.key != null && !p.key.isEmpty()) out.add(p);
            }
        } catch (Exception ignore) { }
        return out;
    }

    private void saveAll(List<Product> list) {
        JSONArray a = new JSONArray();
        for (Product p : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("key", p.key); o.put("platform", p.platform);
                o.put("itemId", p.itemId); o.put("url", p.url);
                o.put("title", p.title); o.put("price", p.price); o.put("at", p.at);
                a.put(o);
            } catch (Exception ignore) { }
        }
        sp.edit().putString("products2", a.toString()).apply();
    }

    public boolean add(Link link) {
        List<Product> list = all();
        for (Product p : list) if (p.key.equals(link.key)) return false;
        Product p = new Product();
        p.key = link.key; p.platform = link.platform; p.itemId = link.itemId;
        p.url = link.url; p.title = ""; p.price = 0; p.at = 0;
        list.add(p);
        saveAll(list);
        return true;
    }

    public void remove(String key) {
        List<Product> list = all();
        List<Product> keep = new ArrayList<>();
        for (Product p : list) if (!p.key.equals(key)) keep.add(p);
        saveAll(keep);
        sp.edit().remove("hist3|" + key).apply();
    }

    public void update(String key, String title, int price) {
        List<Product> list = all();
        for (Product p : list) {
            if (!p.key.equals(key)) continue;
            if (title != null && !title.isEmpty()) p.title = title;
            p.price = price;
            p.at = System.currentTimeMillis();
            if (price > 0) appendHistory(key, price);
        }
        saveAll(list);
    }

    public void appendHistory(String key, int price) {
        try {
            JSONArray a = new JSONArray(sp.getString("hist3|" + key, "[]"));
            JSONArray out = new JSONArray();
            long now = System.currentTimeMillis();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                if (i == a.length() - 1 && now - o.optLong("t") < 30 * 60 * 1000L) continue;
                out.put(o);
            }
            JSONObject item = new JSONObject();
            item.put("t", now); item.put("p", price);
            out.put(item);
            while (out.length() > 500) {
                JSONArray t = new JSONArray();
                for (int i = 1; i < out.length(); i++) t.put(out.getJSONObject(i));
                out = t;
            }
            sp.edit().putString("hist3|" + key, out.toString()).apply();
        } catch (Exception ignore) { }
    }

    public List<long[]> history(String key, long sinceMs) {
        List<long[]> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString("hist3|" + key, "[]"));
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
}
