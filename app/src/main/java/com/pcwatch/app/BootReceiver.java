package com.pcwatch.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 开机后自动恢复后台盯价 */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        try {
            ctx.startService(new Intent(ctx, PriceService.class));
        } catch (Throwable ignore) { }
    }
}
