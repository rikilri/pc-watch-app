package com.pcwatch.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 登录页（浅色清新风）：
 * - 本机号码一键登录
 * - 三平台各带状态灯（红=未登录 / 绿=已登录）
 * - 点登录从底部弹出登录面板（带滑入动画）
 */
public class LoginActivity extends Activity {

    private static final int INK = Color.parseColor("#1A1C30");
    private static final int SUB = Color.parseColor("#8A90A8");
    private static final int PINK = Color.parseColor("#F76A96");
    private static final int BLUE = Color.parseColor("#3A5CC8");
    private static final int CARD = Color.WHITE;

    private LinearLayout rowsBox;
    private String number;
    private LoginDialog current;
    private TextView phoneLabel;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#FBFDFF"));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(48), dp(24), dp(32));
        scroll.addView(root);

        // 品牌
        LogoView mark = new LogoView(this);
        mark.setShowBackground(false);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(84), dp(84));
        mlp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(mark, mlp);

        TextView name = new TextView(this);
        name.setText("好物盯盘");
        name.setTextSize(26f);
        name.setTextColor(INK);
        name.setGravity(Gravity.CENTER);
        name.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(14);
        root.addView(name, nlp);

        TextView slogan = new TextView(this);
        slogan.setText("盯好物 · 买好价");
        slogan.setTextSize(13f);
        slogan.setTextColor(SUB);
        slogan.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(6);
        root.addView(slogan, slp);

        // 本机号码一键登录
        number = Auth.ownNumber(this);
        Button oneTap = new Button(this);
        oneTap.setAllCaps(false);
        oneTap.setText(number == null ? "本机号码一键登录" : Auth.mask(number) + " 一键登录");
        oneTap.setTextSize(16f);
        oneTap.setTextColor(Color.WHITE);
        GradientDrawable ob = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{BLUE, PINK});
        ob.setCornerRadius(dp(26));
        oneTap.setBackground(ob);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        olp.topMargin = dp(28);
        root.addView(oneTap, olp);
        oneTap.setOnClickListener(v -> {
            if (Auth.ownNumber(this) == null) {
                toast("正在尝试读取本机号码…");
                askPhone();     // 仅在系统完全读不到时，问一次
            } else {
                toast("一键登录已就绪，选下面任一平台");
            }
        });

        phoneLabel = new TextView(this);
        phoneLabel.setText(number == null ? "未能读取本机号码（多数机型需运营商支持）" : "本机号码 " + Auth.mask(number));
        phoneLabel.setTextSize(11f);
        phoneLabel.setTextColor(SUB);
        phoneLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(8);
        root.addView(phoneLabel, plp);

        // 三平台
        rowsBox = new LinearLayout(this);
        rowsBox.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cb = new GradientDrawable();
        cb.setColor(CARD);
        cb.setCornerRadius(dp(22));
        rowsBox.setBackground(cb);
        rowsBox.setPadding(dp(18), dp(6), dp(18), dp(6));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(24);
        root.addView(rowsBox, rlp);

        // 进入
        Button enter = new Button(this);
        enter.setText("进入盯盘");
        enter.setAllCaps(false);
        enter.setTextSize(16f);
        enter.setTextColor(Color.WHITE);
        GradientDrawable eb = new GradientDrawable();
        eb.setColor(PINK);
        eb.setCornerRadius(dp(26));
        enter.setBackground(eb);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        elp.topMargin = dp(28);
        root.addView(enter, elp);
        enter.setOnClickListener(v -> goMain());

        TextView skip = new TextView(this);
        skip.setText("稍后再说");
        skip.setTextSize(13f);
        skip.setTextColor(SUB);
        skip.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        klp.topMargin = dp(16);
        root.addView(skip, klp);
        skip.setOnClickListener(v -> goMain());

        setContentView(scroll);
        renderRows();
        requestPhonePermission();
    }

    /** 录入本机号码（SIM 读不到时的兜底，存本机） */
    private void askPhone() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setHint("输入本机手机号（只保存在本机）");
        et.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        et.setTextColor(INK);
        new android.app.AlertDialog.Builder(this)
                .setTitle("本机号码一键登录")
                .setMessage("系统未开放读取号码，请输入一次，之后用它一键填充登录页")
                .setView(et)
                .setPositiveButton("保存并使用", (d, w) -> {
                    String n = Auth.clean(et.getText().toString());
                    if (n == null) { toast("号码格式不对（11 位，1 开头）"); return; }
                    Auth.setPhone(this, n);
                    number = n;
                    phoneLabel.setText("本机号码 " + Auth.mask(n));
                    toast("已保存，去京东登录页试试");
                    openLogin("jd", "京东");
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void renderRows() {
        rowsBox.removeAllViews();
        for (int i = 0; i < Auth.PLATFORMS.length; i++) {
            final String key = Auth.PLATFORMS[i];
            final String name = Auth.NAMES[i];
            boolean in = Auth.loggedIn(key);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(14), 0, dp(14));

            // 状态灯
            View dot = new View(this);
            GradientDrawable db = new GradientDrawable();
            db.setShape(GradientDrawable.OVAL);
            db.setColor(in ? Color.parseColor("#22C55E") : Color.parseColor("#EF4444"));
            dot.setBackground(db);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(9), dp(9));
            dlp.rightMargin = dp(10);
            row.addView(dot, dlp);

            TextView t = new TextView(this);
            t.setText(name);
            t.setTextSize(16f);
            t.setTextColor(INK);
            row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView st = new TextView(this);
            st.setText(in ? "已登录" : "未登录");
            st.setTextSize(12f);
            st.setTextColor(in ? Color.parseColor("#16A34A") : Color.parseColor("#DC2626"));
            LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            stlp.rightMargin = dp(12);
            row.addView(st, stlp);

            Button b = new Button(this);
            b.setAllCaps(false);
            b.setText(in ? "重新登录" : "登录");
            b.setTextSize(13f);
            b.setTextColor(PINK);
            GradientDrawable bb = new GradientDrawable();
            bb.setColor(Color.TRANSPARENT);
            bb.setStroke(dp(1), PINK);
            bb.setCornerRadius(dp(18));
            b.setBackground(bb);
            b.setOnClickListener(v -> openLogin(key, name));
            row.addView(b, new LinearLayout.LayoutParams(dp(92), dp(36)));

            rowsBox.addView(row);
            if (i < Auth.PLATFORMS.length - 1) {
                View line = new View(this);
                line.setBackgroundColor(Color.parseColor("#EEF1F6"));
                rowsBox.addView(line, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
        }
    }

    private void openLogin(String key, String name) {
        String url;
        switch (key) {
            case "jd": url = "https://plogin.m.jd.com/login/login"; break;
            case "taobao": url = "https://login.taobao.com/member/login.jhtml"; break;
            default: url = "https://mobile.yangkeduo.com/login.html"; break;
        }
        LoginDialog d = new LoginDialog(this, name, url, () -> {
            CookieManager.getInstance().flush();
            renderRows();
        });
        current = d;
        SmsCode.setListener(code -> {
            if (current != null) current.fillCode(code);
        });
        d.show();
    }

    private void goMain() {
        CookieManager.getInstance().flush();
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        finish();
    }

    private android.content.BroadcastReceiver smsReceiver;

    private void registerSms() {
        try {
            if (checkSelfPermission("android.permission.READ_SMS")
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
            smsReceiver = new SmsCode();
            android.content.IntentFilter f = new android.content.IntentFilter("android.provider.Telephony.SMS_RECEIVED");
            registerReceiver(smsReceiver, f);
        } catch (Throwable ignore) { }
    }

    private void unregisterSms() {
        try { if (smsReceiver != null) unregisterReceiver(smsReceiver); } catch (Throwable ignore) { }
        smsReceiver = null;
    }

    @Override protected void onResume() {
        super.onResume();
        if (rowsBox != null) renderRows();
        registerSms();
    }

    @Override protected void onPause() {
        super.onPause();
        unregisterSms();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private void requestPhonePermission() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 23
                    && checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        android.Manifest.permission.READ_PHONE_STATE,
                        android.Manifest.permission.READ_SMS}, 1002);
            }
        } catch (Throwable ignore) { }
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == 1002) {
            String n = Auth.ownNumber(this);
            if (n != null) {
                number = n;
                phoneLabel.setText("本机号码 " + Auth.mask(n));
            }
        }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
