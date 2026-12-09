package com.pcwatch.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.webkit.CookieManager;

/**
 * 平台登录态检测 + 本机号码。
 *
 * 关键：匿名访客也会拿到 cookie（淘宝的 cookie2/_tb_token_、京东的 __jda 等），
 * 所以只能用"登录后才写入"的身份型 cookie 判定。
 */
public class Auth {

    public static final String[] PLATFORMS = {"jd", "taobao", "pdd"};
    public static final String[] NAMES = {"京东", "淘宝", "拼多多"};

    /** 各平台登录后才出现的身份 cookie（任一命中即视为已登录） */
    private static final String[][] LOGIN_KEYS = {
            {"pt_key", "pt_pin", "thor", "pin"},                       // 京东
            {"tracknick", "lgc", "_nk_", "cookie17", "unb", "_l_g_"},   // 淘宝
            {"PDDAccessToken", "pdd_user_id", "pdd_user_uin"}           // 拼多多
    };

    /** 判定时要查的域名（登录 cookie 可能写在不同的 host 上） */
    private static final String[][] HOSTS = {
            {"https://m.jd.com", "https://www.jd.com", "https://plogin.m.jd.com"},
            {"https://m.taobao.com", "https://www.taobao.com", "https://login.taobao.com", "https://i.taobao.com"},
            {"https://mobile.yangkeduo.com", "https://www.pinduoduo.com"}
    };

    public static void markLogin(Context ctx, String platform) {
        prefs(ctx).edit().putBoolean("logged_" + platform, true).apply();
    }

    public static void clearLogin(Context ctx, String platform) {
        prefs(ctx).edit().remove("logged_" + platform).apply();
    }

    public static boolean markedLogin(Context ctx, String platform) {
        return prefs(ctx).getBoolean("logged_" + platform, false);
    }

    public static boolean loggedIn(String platform) {
        int i = indexOf(platform);
        if (i < 0) return false;
        StringBuilder all = new StringBuilder();
        for (String host : HOSTS[i]) {
            String c = CookieManager.getInstance().getCookie(host);
            if (c != null) all.append(c).append("; ");
        }
        String cookie = all.toString();
        if (cookie.isEmpty()) return false;
        for (String k : LOGIN_KEYS[i]) {
            // 必须是 "k=值" 且值非空
            int at = cookie.indexOf(k + "=");
            while (at >= 0) {
                int end = cookie.indexOf(';', at);
                String v = cookie.substring(at + k.length() + 1, end < 0 ? cookie.length() : end).trim();
                if (!v.isEmpty() && !"deleted".equalsIgnoreCase(v)) return true;
                at = cookie.indexOf(k + "=", at + 1);
            }
        }
        return false;
    }

    private static int indexOf(String p) {
        for (int i = 0; i < PLATFORMS.length; i++) if (PLATFORMS[i].equals(p)) return i;
        return -1;
    }

    // ── 本机号码：先读 SIM，读不到就用用户自己保存的号码 ──
    /** 号码来源：sim / manual / none */
    public static String phoneSource(Context ctx) {
        return prefs(ctx).getString("own_phone_src", prefs(ctx).contains("own_phone") ? "manual" : "none");
    }

    public static String ownNumber(Context ctx) {
        // 用户确认过的号码优先级最高（SIM 读到的可能是空号/占位号）
        String saved = getPhone(ctx);
        if (saved != null) return saved;
        return simNumber(ctx);
    }

    /** SIM 读到的候选号（仅用于首次建议，不作为最终值） */
    public static String simCandidate(Context ctx) {
        String saved = getPhone(ctx);
        String sim = simNumber(ctx);
        if (sim != null && (saved == null || !sim.equals(saved))) return sim;
        return null;
    }

    private static String simNumber(Context ctx) {
        String saved = null;
        try {
            TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
            // 保持在 try 内读取 SIM
            String n = tm == null ? null : tm.getLine1Number();
            if (n == null || n.trim().isEmpty()) {
                SubscriptionManager sm = (SubscriptionManager) ctx.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
                if (sm != null) {
                    android.telephony.SubscriptionInfo si = sm.getActiveSubscriptionInfoForSimSlotIndex(0);
                    if (si != null) n = si.getNumber();
                }
            }
            return clean(n);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String clean(String n) {
        if (n == null) return null;
        n = n.replace(" ", "").replace("-", "").replace("+86", "");
        return n.length() == 11 && n.startsWith("1") ? n : null;
    }

    public static void setPhone(Context ctx, String number) {
        prefs(ctx).edit().putString("own_phone", clean(number)).putString("own_phone_src", "manual").apply();
    }

    public static void clearPhone(Context ctx) {
        prefs(ctx).edit().remove("own_phone").remove("own_phone_src").apply();
    }

    public static String getPhone(Context ctx) {
        return clean(prefs(ctx).getString("own_phone", null));
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("pcwatch", Context.MODE_PRIVATE);
    }

    public static String mask(String number) {
        if (number == null || number.length() < 11) return "本机号码";
        return number.substring(0, 3) + "****" + number.substring(7);
    }
}
