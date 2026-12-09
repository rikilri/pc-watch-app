package com.pcwatch.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

/** 数据源健康记录：每源成功/失败次数、最近成功时间，用于降级与状态展示 */
public class SourceStatus {

    public static final String SRC_CLOUD = "cloud";     // 云端 JSON（CDN）
    public static final String SRC_WEB = "web";         // 设备端抓页面
    public static final String SRC_LINK = "link";       // 绑定链接详情页
    public static final String SRC_MANUAL = "manual";   // 用户手填

    public static final String[] ALL = {SRC_CLOUD, SRC_WEB, SRC_LINK, SRC_MANUAL};

    private final SharedPreferences sp;
    public SourceStatus(Context c) { sp = c.getSharedPreferences("pcwatch", Context.MODE_PRIVATE); }

    public void ok(String src) {
        int fail = sp.getInt("src_" + src + "_fail", 0);
        sp.edit()
          .putInt("src_" + src + "_ok", sp.getInt("src_" + src + "_ok", 0) + 1)
          .putInt("src_" + src + "_fail", 0)
          .putLong("src_" + src + "_last", System.currentTimeMillis())
          .putInt("src_" + src + "_streak", Math.max(0, fail - 1))
          .apply();
    }

    public void fail(String src, String reason) {
        int streak = sp.getInt("src_" + src + "_streak", 0) + 1;
        sp.edit()
          .putInt("src_" + src + "_fail", sp.getInt("src_" + src + "_fail", 0) + 1)
          .putInt("src_" + src + "_streak", streak)
          .putString("src_" + src + "_reason", reason == null ? "" : reason)
          .apply();
    }

    /** 0 绿（可用） 1 黄（近期失败） 2 红（连续失败 ≥3 次） */
    public int level(String src) {
        int streak = sp.getInt("src_" + src + "_streak", 0);
        if (streak >= 3) return 2;
        if (streak > 0) return 1;
        long last = sp.getLong("src_" + src + "_last", 0);
        if (last == 0) return 1;
        return 0;
    }

    public String label(String src) {
        switch (src) {
            case SRC_CLOUD: return "云端数据";
            case SRC_WEB: return "网页抓取";
            case SRC_LINK: return "绑定链接";
            default: return "手动录入";
        }
    }

    public String reason(String src) { return sp.getString("src_" + src + "_reason", ""); }
    public long lastOk(String src) { return sp.getLong("src_" + src + "_last", 0); }

    /** 是否应该跳过该源（连续失败过多 → 降级） */
    public boolean degraded(String src) { return level(src) == 2; }

    public JSONObject snapshot() {
        JSONObject o = new JSONObject();
        for (String s : ALL) {
            try {
                JSONObject i = new JSONObject();
                i.put("level", level(s));
                i.put("lastOk", lastOk(s));
                i.put("reason", reason(s));
                o.put(s, i);
            } catch (Exception ignore) { }
        }
        return o;
    }
}
