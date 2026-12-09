package com.pcwatch.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 短信广播接收器（薄壳）。
 * 登录前置层会注册它，但**不做任何验证码自动填充**——验证码一律由用户手填。
 * 保留它是为了让受保护的登录层不需要改动。
 */
public class SmsCode extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        // 故意留空：不解析、不填充、不上报
    }
}
