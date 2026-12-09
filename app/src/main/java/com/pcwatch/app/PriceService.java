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
    private DetailFetcher detail;
    private boolean foreground = true;

    private final Runnable tick = new Runnable() { @Override public void run() { runOnce(); } };

    @Override public void onCreate() {
        super.onCreate();
        store = new Store(this);
        detail = new DetailFetcher(this);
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
        if (!wifiOnlyOk()) { notifyUser(build("仅 WiFi 模式：当前非 WiFi，跳过本次", true)); schedule(); return; }
        final java.util.List<ProductStore.Product> list = new ProductStore(this).all();
        if (list.isEmpty()) { schedule(); return; }
        notifyUser(build("正在抓取 " + list.size() + " 个商品…", false));
        fetchNext(list, 0);
    }

    private void fetchNext(final java.util.List<ProductStore.Product> list, final int i) {
        if (i >= list.size()) {
            notifyUser(build("已更新 " + list.size() + " 个商品", true));
            schedule();
            return;
        }
        final ProductStore.Product p = list.get(i);
        detail.fetch(p.url, r -> {
            ProductStore store2 = new ProductStore(this);
            if (r.price > 0) {
                int before = p.price;
                store2.update(p.key, r.title, r.price);
                if (before > 0 && r.price < before) {
                    notifyUser(build("↓ " + (r.title.isEmpty() ? nameOf(p.platform) : r.title)
                            + " ¥" + r.price + "（降 " + (before - r.price) + "）", true));
                }
            } else {
                store2.update(p.key, r.title, 0);
            }
            fetchNext(list, i + 1);
        });
    }

    private String nameOf(String platform) {
        return "jd".equals(platform) ? "京东" : "taobao".equals(platform) ? "淘宝" : "拼多多";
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
