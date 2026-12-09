package com.pcwatch.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Random;

/** 后台定时：按商品清单逐个抓三平台最低价，存本地，价格下跌时本地通知。 */
public class PriceService extends Service {

    private static final String CHANNEL = "pcwatch";
    private static final int NOTIFY_ID = 1001;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private Store store;
    private PriceFetcher fetcher;
    private boolean foreground = true;

    private final Runnable tick = new Runnable() { @Override public void run() { runOnce(); } };

    @Override public void onCreate() {
        super.onCreate();
        store = new Store(this);
        fetcher = new PriceFetcher(this);
        createChannel();
        try { startForeground(NOTIFY_ID, build("盯盘中…", false)); }
        catch (Throwable t) { foreground = false; }
        long jitter = (long) (random.nextDouble() * 10 * 60 * 1000);
        handler.postDelayed(tick, jitter);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getBooleanExtra("now", false)) {
            handler.removeCallbacks(tick);
            handler.post(tick);
        }
        return START_STICKY;
    }

    @Override public void onDestroy() { handler.removeCallbacksAndMessages(null); super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }

    private boolean wifiOnlyOk() {
        if (!store.wifiOnly()) return true;
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected() && ni.getType() == ConnectivityManager.TYPE_WIFI;
        } catch (Throwable t) { return true; }
    }

    private void runOnce() {
        if (!disclaimerOk()) { schedule(); return; }
        if (!wifiOnlyOk()) { notifyUser(build("仅 WiFi 模式：当前非 WiFi，跳过本次", true)); schedule(); return; }
        final List<String> products = store.products();
        notifyUser(build("正在抓取 " + products.size() + " 个商品…", false));
        fetchSequential(products, 0);
    }

    private boolean disclaimerOk() { return true; }   // 未登录也照抓，失败只在结果里记原因

    private void fetchSequential(final List<String> products, final int i) {
        if (i >= products.size()) {
            notifyUser(build("已更新 " + products.size() + " 个商品 · " + store.lastTime(), true));
            schedule();
            return;
        }
        final String kw = products.get(i);
        fetcher.fetchProduct(kw, platforms -> {
            store.saveResult(kw, platforms);
            int lowest = Integer.MAX_VALUE;
            try {
                for (int k = 0; k < platforms.length(); k++) {
                    JSONObject o = platforms.optJSONObject(k);
                    if (o != null && o.optBoolean("buyable")) lowest = Math.min(lowest, o.optInt("price"));
                }
            } catch (Exception ignore) { }
            if (lowest != Integer.MAX_VALUE) store.appendHistory(kw, lowest);
            SourceStatus st = new SourceStatus(this);
            int okCount = 0;
            try {
                for (int j = 0; j < platforms.length(); j++) {
                    JSONObject o2 = platforms.optJSONObject(j);
                    if (o2 != null && o2.optBoolean("buyable")) okCount++;
                }
            } catch (Exception ignore) { }
            if (okCount > 0) st.ok(SourceStatus.SRC_WEB);
            else st.fail(SourceStatus.SRC_WEB, "三平台都没取到价");

            alertIfCheaper(kw, platforms);
            fetchSequential(products, i + 1);
        });
    }

    /** 比上次便宜就发本地通知（不经任何服务器） */
    private void alertIfCheaper(String kw, JSONArray platforms) {
        try {
            for (int i = 0; i < platforms.length(); i++) {
                JSONObject o = platforms.getJSONObject(i);
                if (!o.optBoolean("buyable")) continue;
                String p = o.optString("platform");
                int price = o.optInt("price");
                int last = store.lastPrice(kw, p);
                if (last > 0 && price < last) {
                    notifyUser(build("↓ " + kw + " · " + o.optString("name") + " ¥" + price + "（降 " + (last - price) + "）", true));
                }
                store.setPrice(kw, p, price);
            }
        } catch (Exception ignore) { }
    }

    private void schedule() {
        long min = Math.max(15, store.intervalMinutes()) * 60 * 1000L;
        long offset = (long) ((random.nextDouble() * 20 - 10) * 60 * 1000);
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, min + offset);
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
        return b.setContentTitle("好物盯盘").setContentText(text)
                .setSmallIcon(android.R.drawable.stat_notify_more)
                .setContentIntent(pi).setOngoing(!alert).build();
    }

    private void notifyUser(Notification n) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.notify(foreground ? NOTIFY_ID : NOTIFY_ID + 1, n);
        } catch (Throwable ignore) { }
    }
}
