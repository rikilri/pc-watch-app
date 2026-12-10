package com.pcwatch.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 本地价格历史：每个关键词存 [{t:时间戳, p:价格}]，最多 500 条 */
public class PriceHistory {

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("pcwatch", Context.MODE_PRIVATE);
    }

    public static void append(Context c, String kw, int price) {
        if (price <= 0 || kw == null || kw.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(sp(c).getString("ph|" + kw, "[]"));
            JSONArray out = new JSONArray();
            long now = System.currentTimeMillis();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                // 同一分钟内重复覆盖最后一条
                if (i == arr.length() - 1 && now - o.optLong("t") < 60_000L) continue;
                out.put(o);
            }
            JSONObject item = new JSONObject();
            item.put("t", now);
            item.put("p", price);
            out.put(item);
            while (out.length() > 500) {
                JSONArray t = new JSONArray();
                for (int i = 1; i < out.length(); i++) t.put(out.getJSONObject(i));
                out = t;
            }
            sp(c).edit().putString("ph|" + kw, out.toString()).apply();
        } catch (Exception ignore) { }
    }

    public static List<long[]> get(Context c, String kw, long sinceMs) {
        List<long[]> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp(c).getString("ph|" + kw, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                long t = o.optLong("t");
                int p = o.optInt("p");
                if (p <= 0) continue;
                if (sinceMs > 0 && t < sinceMs) continue;
                list.add(new long[]{t, p});
            }
        } catch (Exception ignore) { }
        return list;
    }

    public static List<long[]> all(Context c, String kw) { return get(c, kw, 0); }

    /** 上一条记录的价格（用于算"较昨日/较上次"） */
    public static int prev(Context c, String kw) {
        List<long[]> all = all(c, kw);
        return all.size() >= 2 ? (int) all.get(all.size() - 2)[1] : 0;
    }
}
