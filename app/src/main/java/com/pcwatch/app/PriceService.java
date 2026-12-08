package com.pcwatch.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 后台常驻：每 15 分钟拉一次价格，把结果写进通知栏；登录过期时提示重新登录。
 * 服务端负责真正的抓取与缓存，这里只是定时取数与展示。
 */
public class PriceService extends Service {

    private static final String CHANNEL = "pcwatch";
    private static final int NOTIFY_ID = 1001;
    private static final long INTERVAL_MS = 15 * 60 * 1000L;
    private static final String SKU = "100147630258";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            poll();
            handler.postDelayed(this, INTERVAL_MS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        startForeground(NOTIFY_ID, build("正在获取价格…", false));
        handler.post(tick);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private String base() {
        String b = getSharedPreferences("pcwatch", MODE_PRIVATE)
                .getString("base", "https://cdn.jsdelivr.net/gh/rikilri/pc-watch-app@main/data/prices.json");
        return b.endsWith("/") ? b.substring(0, b.length() - 1) : b;
    }

    private void poll() {
        new Thread(() -> {
            try {
                URL url = new URL(base());
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(20000);
                c.setReadTimeout(25000);
                if (c.getResponseCode() != 200) {
                    notify(build("数据源无响应", true));
                    return;
                }
                JSONObject root = new JSONObject(readAll(c.getInputStream()));
                JSONArray arr = root.optJSONArray("items");
                JSONObject item = null;
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    if (SKU.equals(o.optString("sku"))) { item = o; break; }
                }
                if (item == null) {
                    notify(build("还没有数据", true));
                } else if (item.optBoolean("buyable")) {
                    notify(build(item.optString("short") + " ¥" + item.optInt("price") + " · 有货", false));
                } else {
                    String tail = item.isNull("lastGoodPrice") ? "" : "（上次 ¥" + item.optInt("lastGoodPrice") + "）";
                    notify(build("暂不可买" + tail + "：" + item.optString("reason"), true));
                }
            } catch (Exception e) {
                notify(build("拉取失败：" + e.getMessage(), true));
            }
        }).start();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL, "价格盯盘", NotificationManager.IMPORTANCE_LOW));
            }
        }
    }

    private Notification build(String text, boolean alert) {
        PendingIntent pi = PendingIntent.getActivity(
                this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
        }
        return b.setContentTitle("配件盯盘")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_notify_more)
                .setContentIntent(pi)
                .setOngoing(!alert)
                .build();
    }

    private void notify(Notification n) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIFY_ID, n);
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
