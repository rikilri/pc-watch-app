package com.pcwatch.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** 本地知识库（assets/kb.json）：离线联想，不联网、不依赖任何库 */
public class Kb {

    public static class Item {
        public final String key;    // 用于平台搜索的关键词（vendor + model）
        public final String name;   // 展示名
        public final String cat;
        Item(String key, String name, String cat) { this.key = key; this.name = name; this.cat = cat; }
    }

    private static List<Item> cache;

    public static synchronized List<Item> all(Context ctx) {
        if (cache != null) return cache;
        List<Item> out = new ArrayList<>();
        try {
            String json = read(ctx, "kb.json");
            JSONArray arr = new JSONObject(json).optJSONArray("items");
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                out.add(new Item(o.optString("k"), o.optString("n"), o.optString("c")));
            }
        } catch (Throwable ignore) { }
        cache = out;
        return out;
    }

    /** 关键词联想：命中 key 或 name 的任一部分 */
    public static List<Item> search(Context ctx, String q, int limit) {
        List<Item> all = all(ctx);
        List<Item> hit = new ArrayList<>();
        if (q == null || q.trim().isEmpty()) {
            for (int i = 0; i < Math.min(limit, all.size()); i++) hit.add(all.get(i));
            return hit;
        }
        String s = q.trim().toLowerCase();
        for (Item it : all) {
            if (it.name.toLowerCase().contains(s) || it.key.toLowerCase().contains(s)) {
                hit.add(it);
                if (hit.size() >= limit) break;
            }
        }
        return hit;
    }

    private static String read(Context ctx, String name) throws Exception {
        InputStream in = ctx.getAssets().open(name);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return bo.toString("UTF-8");
    }
}
