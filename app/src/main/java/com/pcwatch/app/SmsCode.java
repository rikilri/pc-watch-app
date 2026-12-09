package com.pcwatch.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 监听验证码短信，解析 4~6 位数字后回调 */
public class SmsCode extends BroadcastReceiver {

    public interface OnCode { void onCode(String code); }

    private static final Pattern CODE = Pattern.compile("(\\d{4,6})");
    private static OnCode listener;

    public static void setListener(OnCode l) { listener = l; }

    public static String extract(String body) {
        if (body == null) return null;
        Matcher m = CODE.matcher(body);
        // 优先带"验证码/校验码"字样的短信
        if (body.contains("验证码") || body.contains("校验码") || body.contains("动态码")) {
            while (m.find()) {
                String c = m.group(1);
                if (c.length() >= 4 && c.length() <= 6) return c;
            }
        }
        return null;
    }

    @Override public void onReceive(Context context, Intent intent) {
        try {
            Bundle b = intent.getExtras();
            if (b == null) return;
            Object[] pdus = (Object[]) b.get("pdus");
            if (pdus == null) return;
            StringBuilder sb = new StringBuilder();
            for (Object pdu : pdus) {
                SmsMessage sm = SmsMessage.createFromPdu((byte[]) pdu);
                if (sm != null) sb.append(sm.getMessageBody());
            }
            String code = extract(sb.toString());
            if (code != null && listener != null) listener.onCode(code);
        } catch (Throwable ignore) { }
    }
}
