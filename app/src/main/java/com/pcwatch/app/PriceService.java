package com.pcwatch.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/**
 * 前台服务：每小时抓一次（带随机偏移），打开 App 也会立刻抓一次。
 * 抓取全部在后台 WebView 完成，不弹界面、不切前台。
 */
public class PriceService extends Service {

    private static final String CHANNEL = "pcwatch";
    private static final int NOTIFY_ID = 1001;
    private static final long HOUR = 60 * 60 * 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private PriceFetcher fetcher;
    private long nextAt = 0;
    private boolean foreground = true;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh();
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        fetcher = new PriceFetcher(this);
        createChannel();
        try {
            startForeground(NOTIFY_ID, build("准备抓取…", false));
        } catch (Throwable t) {
            // 少数机型/系统版本不允许前台服务：退化成普通定时，不崩
            foreground = false;
        }
        // 首次延迟 0~15 分钟，避免所有人整点同时请求
        long jitter = (long) (random.nextDouble() * 15 * 60 * 1000);
        handler.postDelayed(tick, jitter);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getBooleanExtra("now", false)) {
            handler.removeCallbacks(tick);
            handler.post(tick);
        }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private void refresh() {
        notifyUser(build("正在后台抓取价格…", false));
        String kw = getSharedPreferences("pcwatch", MODE_PRIVATE)
                .getString("keyword", WatchTargets.DEFAULT_KEYWORD);
        fetcher.fetchAll(kw, platforms -> {
            save(platforms);
            notifyUser(build(summary(platforms), true));
            // 下一次：1 小时 ± 10 分钟
            long offset = (long) ((random.nextDouble() * 20 - 10) * 60 * 1000);
            nextAt = System.currentTimeMillis() + HOUR + offset;
            handler.removeCallbacks(tick);
            handler.postDelayed(tick, HOUR + offset);
        });
    }

    private String summary(JSONArray arr) {
        StringBuilder sb = new StringBuilder();
        try {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (sb.length() > 0) sb.append(" · ");
                sb.append(o.optString("name")).append(" ");
                sb.append(o.optBoolean("buyable") ? "¥" + o.optInt("price") : "无数据");
            }
        } catch (Exception e) {
            return "抓取结果解析失败";
        }
        return sb.length() > 60 ? sb.substring(0, 60) : sb.toString();
    }

    private void save(JSONArray platforms) {
        SharedPreferences p = getSharedPreferences("pcwatch", MODE_PRIVATE);
        String time = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
        p.edit().putString("lastResult", platforms.toString()).putString("lastTime", time).apply();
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
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return b.setContentTitle("配件盯盘").setContentText(text)
                .setSmallIcon(android.R.drawable.stat_notify_more)
                .setContentIntent(pi).setOngoing(!alert).build();
    }

    private void notifyUser(Notification n) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (!foreground) nm.notify(NOTIFY_ID + 1, n);
            else nm.notify(NOTIFY_ID, n);
        } catch (Throwable ignore) { }
    }
}
