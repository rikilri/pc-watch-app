package com.pcwatch.app;

import android.content.Context;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.webkit.CookieManager;

/** 平台登录态检测 + 本机号码读取 */
public class Auth {

    public static final String[] PLATFORMS = {"jd", "taobao", "pdd"};
    public static final String[] NAMES = {"京东", "淘宝", "拼多多"};

    /** 各平台"已登录"的特征 cookie 名 */
    private static final String[][] KEYS = {
            {"pt_key", "pt_pin", "thor"},          // 京东
            {"cookie2", "_tb_token_", "sgcookie"}, // 淘宝
            {"PDDAccessToken", "pdd_user_id", "pdd_user_uin"} // 拼多多
    };

    public static boolean loggedIn(String platform) {
        int idx = indexOf(platform);
        if (idx < 0) return false;
        String host = hostOf(platform);
        String cookie = CookieManager.getInstance().getCookie(host);
        if (cookie == null || cookie.isEmpty()) return false;
        for (String k : KEYS[idx]) {
            if (cookie.contains(k + "=")) return true;
        }
        return false;
    }

    private static int indexOf(String p) {
        for (int i = 0; i < PLATFORMS.length; i++) if (PLATFORMS[i].equals(p)) return i;
        return -1;
    }

    private static String hostOf(String p) {
        switch (p) {
            case "jd": return "https://m.jd.com";
            case "taobao": return "https://m.taobao.com";
            default: return "https://mobile.yangkeduo.com";
        }
    }

    /** 读本机号码：多数机型拿不到（运营商不开），拿不到返回 null */
    public static String ownNumber(Context ctx) {
        try {
            TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
            String n = null;
            if (tm != null) n = tm.getLine1Number();
            if (n == null || n.trim().isEmpty()) {
                SubscriptionManager sm = (SubscriptionManager) ctx.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
                if (sm != null) {
                    android.telephony.SubscriptionInfo si = sm.getActiveSubscriptionInfoForSimSlotIndex(0);
                    if (si != null) n = si.getNumber();
                }
            }
            if (n == null) return null;
            n = n.replace(" ", "").replace("+86", "");
            return n.length() >= 11 ? n : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public static String mask(String number) {
        if (number == null || number.length() < 11) return "本机号码";
        return number.substring(0, 3) + "****" + number.substring(7);
    }
}
