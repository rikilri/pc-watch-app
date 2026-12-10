package com.pcwatch.app;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** 搜索建议（联想词）。淘宝 suggest 公开可调，京东/拼多多留待接入 */
public class SuggestFetcher {

    public interface Callback { void onResult(List<String> suggestions); }

    /** 淘宝联想：suggest.taobao.com/sug?code=utf-8&q=xxx */
    public static void taobao(String q, Callback cb) {
        new Thread(() -> {
            List<String> out = new ArrayList<>();
            try {
                String url = "https://suggest.taobao.com/sug?code=utf-8&q=" + URLEncoder.encode(q, "UTF-8");
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(4000);
                c.setReadTimeout(4000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36");
                InputStream in = c.getInputStream();
                String body = read(in);
                JSONObject o = new JSONObject(body);
                JSONArray arr = o.optJSONArray("result");
                for (int i = 0; arr != null && i < arr.length() && i < 10; i++) {
                    // 淘宝返回 [["关键词","权重"], ...]，每个元素是二维数组
                    JSONArray pair = arr.optJSONArray(i);
                    String s;
                    if (pair != null) {
                        s = pair.optString(0);
                        // 有些返回 ["词","词","词"] 或嵌套，兜底取第一个非空文字
                        if (s == null || s.isEmpty()) {
                            for (int j = 0; j < pair.length(); j++) {
                                String t = pair.optString(j);
                                if (t != null && !t.isEmpty() && !t.matches("\\d+")) { s = t; break; }
                            }
                        }
                    } else {
                        s = arr.optString(i);
                    }
                    if (s != null && !s.isEmpty() && !s.startsWith("[") && !s.startsWith("{")) {
                        if (!out.contains(s)) out.add(s);
                    }
                }
                c.disconnect();
            } catch (Exception ignore) { }
            List<String> finalOut = out;
            new Handler(Looper.getMainLooper()).post(() -> cb.onResult(finalOut));
        }).start();
    }

    private static String read(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return bo.toString("UTF-8");
    }
}
