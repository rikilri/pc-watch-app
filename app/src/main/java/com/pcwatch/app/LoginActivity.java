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

        // 号码状态行（可点修改）
        phoneLabel = new TextView(this);
        phoneLabel.setTextSize(11f);
        phoneLabel.setTextColor(SUB);
        phoneLabel.setGravity(Gravity.CENTER);
        phoneLabel.setPadding(0, dp(10), 0, 0);
        phoneLabel.setOnClickListener(v -> editPhone());
        root.addView(phoneLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        refreshPhoneLabel();

        // 自动发码开关（默认关：由你自己点发送验证码）
        android.widget.CheckBox autoCb = new android.widget.CheckBox(this);
        autoCb.setText("自动点击「发送验证码」（实验功能）");
        autoCb.setTextSize(12f);
        autoCb.setTextColor(SUB);
        autoCb.setChecked(autoSendOn());
        autoCb.setOnCheckedChangeListener((v, checked) -> setAutoSend(checked));
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cblp.topMargin = dp(18);
        root.addView(autoCb, cblp);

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

        TextView verLabel = new TextView(this);
        verLabel.setText("v" + versionName());
        verLabel.setTextSize(10f);
        verLabel.setTextColor(Color.parseColor("#B4B9C8"));
        verLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(14);
        root.addView(verLabel, vlp);

        setContentView(scroll);
        renderRows();
        requestPhonePermission();
        final String cand = Auth.simCandidate(this);
        if (Auth.ownNumber(this) == null) {
            new android.os.Handler(getMainLooper()).postDelayed(this::askPhoneSilently, 900);
        } else if (cand != null) {
            new android.os.Handler(getMainLooper()).postDelayed(() -> confirmSim(cand), 700);
        }
    }

    /** 统一刷新号码文案（带来源） */
    private void refreshPhoneLabel() {
        if (phoneLabel == null) return;
        String n = Auth.ownNumber(this);
        if (n == null) {
            phoneLabel.setText("未读到本机号码 · 点此录入");
        } else {
            String src = Auth.getPhone(this) != null ? "已保存" : "SIM 卡";
            phoneLabel.setText("本机号码 " + n.substring(0, 3) + "****" + n.substring(7)
                    + "（" + src + " · 点此修改）");
        }
    }

    /** 手动修改号码（显示完整号码，改完立即生效） */
    private void editPhone() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        et.setTextColor(INK);
        String cur = Auth.getPhone(this);
        if (cur != null) et.setText(cur);
        et.setHint("11 位手机号");
        new android.app.AlertDialog.Builder(this)
                .setTitle("本机号码")
                .setMessage("确认是你自己的号码，自动登录会把它填进平台登录页")
                .setView(et)
                .setPositiveButton("保存", (d, w) -> {
                    String n = Auth.clean(et.getText().toString());
                    if (n == null) { toast("格式不对（11 位，1 开头）"); return; }
                    Auth.setPhone(this, n);
                    String check = Auth.getPhone(this);
                    if (check == null || !check.equals(n)) {
                        toast("保存失败，请重试");
                        return;
                    }
                    number = n;
                    refreshPhoneLabel();
                    toast("已保存 " + n);
                })
                .setNeutralButton("清除", (d, w) -> {
                    Auth.clearPhone(this);
                    number = Auth.ownNumber(this);
                    refreshPhoneLabel();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /** 首次无号码时静默询问一次 */
    private void askPhoneSilently() { askPhone(); }

    /** SIM 读到的号与已存不一致时，让用户确认用哪个 */
    private void confirmSim(final String simNumber) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("检测到 SIM 卡号码")
                .setMessage("SIM 卡读出：" + simNumber + "\n当前使用：" + Auth.mask(Auth.ownNumber(this))
                        + "\n\n要改用 SIM 卡的号码吗？")
                .setPositiveButton("改用 " + simNumber, (d, w) -> {
                    Auth.setPhone(this, simNumber);
                    number = simNumber;
                    refreshPhoneLabel();
                })
                .setNegativeButton("保持原号码", null)
                .show();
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
                    refreshPhoneLabel();
                    toast("已保存，之后点各平台的「自动登录」即可");
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /** 拼多多把登录态放在 localStorage，cookie 查不到，用探针确认 */
    private void probePdd(final Runnable after) {
        try {
            final android.webkit.WebView probe = new android.webkit.WebView(this);
            android.webkit.WebSettings ws = probe.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setDomStorageEnabled(true);
            ws.setDatabaseEnabled(true);
            probe.setWebViewClient(new android.webkit.WebViewClient() {
                @Override public void onPageFinished(android.webkit.WebView v, String u) {
                    String js = "(function(){var s='';try{s+=document.cookie;}catch(e){}"
                            + "try{for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);s+='|'+k+'='+localStorage.getItem(k);}}catch(e){}"
                            + "return s.indexOf('PDDAccessToken')>=0||s.indexOf('pdd_user_id')>=0||s.indexOf('user_id')>=0?'1':'0';})()";
                    v.evaluateJavascript(js, value -> {
                        boolean ok = value != null && value.contains("1");
                        if (ok) Auth.markLogin(LoginActivity.this, "pdd");
                        try { v.destroy(); } catch (Throwable ignore) { }
                        if (after != null) after.run();
                    });
                }
            });
            probe.loadUrl("https://mobile.yangkeduo.com/");
        } catch (Throwable t) {
            if (after != null) after.run();
        }
    }

    private void renderRows() {
        rowsBox.removeAllViews();
        for (int i = 0; i < Auth.PLATFORMS.length; i++) {
            final String key = Auth.PLATFORMS[i];
            final String name = Auth.NAMES[i];
            boolean in = Auth.loggedIn(key) || Auth.markedLogin(this, key);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(16), 0, dp(16));

            // 状态灯
            View dot = new View(this);
            GradientDrawable db = new GradientDrawable();
            db.setShape(GradientDrawable.OVAL);
            db.setColor(in ? Color.parseColor("#22C55E") : Color.parseColor("#EF4444"));
            dot.setBackground(db);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(8), dp(8));
            dlp.rightMargin = dp(10);
            row.addView(dot, dlp);

            // 平台名 + 状态
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);

            TextView t = new TextView(this);
            t.setText(name);
            t.setTextSize(15f);
            t.setTextColor(INK);
            col.addView(t);

            TextView st = new TextView(this);
            st.setText(in ? "已登录" : "未登录");
            st.setTextSize(11f);
            st.setTextColor(in ? Color.parseColor("#16A34A") : Color.parseColor("#C0C4D2"));
            LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            stlp.topMargin = dp(2);
            col.addView(st, stlp);

            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            // 唯一的按钮
            Button one = new Button(this);
            one.setAllCaps(false);
            one.setText("一键登录");
            one.setTextSize(12.5f);
            one.setTextColor(Color.WHITE);
            GradientDrawable ob = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{BLUE, PINK});
            ob.setCornerRadius(dp(20));
            one.setBackground(ob);
            one.setOnClickListener(v -> startOneTap(key, name));
            row.addView(one, new LinearLayout.LayoutParams(dp(96), dp(38)));

            rowsBox.addView(row);
            if (i < Auth.PLATFORMS.length - 1) {
                View line = new View(this);
                line.setBackgroundColor(Color.parseColor("#F0F2F8"));
                rowsBox.addView(line, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            }
        }
    }

    /** 一键登录：先确保有号码（SIM → 本地 → 询问一次），再打开平台登录面板 */
    private void startOneTap(final String key, final String name) {
        String n = Auth.ownNumber(this);
        if (n != null) {
            number = n;
            toast("使用 " + Auth.mask(n) + " 登录");
            openLogin(key, name, true);
            return;
        }
        askPhoneFor(key, name);
    }

    private void askPhoneFor(final String key, final String name) {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setHint("输入 11 位手机号（只存本机）");
        et.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        et.setTextColor(INK);
        new android.app.AlertDialog.Builder(this)
                .setTitle("首次使用，录入本机号码")
                .setMessage("读不到 SIM 卡号码时需录入一次，之后自动复用")
                .setView(et)
                .setPositiveButton("保存并登录", (d, w) -> {
                    String v = Auth.clean(et.getText().toString());
                    if (v == null) { toast("格式不对（11 位，1 开头）"); return; }
                    Auth.setPhone(this, v);
                    number = v;
                    refreshPhoneLabel();
                    openLogin(key, name, true);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void openLogin(String key, String name, boolean auto) {
        String url;
        switch (key) {
            case "jd": url = "https://plogin.m.jd.com/login/login"; break;
            case "taobao": url = "https://login.taobao.com/member/login.jhtml"; break;
            default: url = "https://mobile.yangkeduo.com/login.html"; break;
        }
        LoginDialog d = new LoginDialog(this, name, url, auto, autoSendOn(), () -> {
            CookieManager.getInstance().flush();
            Auth.markLogin(this, key);      // 先乐观置绿，cookie 检查随后校正
            renderRows();
            if ("pdd".equals(key)) probePdd(this::renderRows);
            for (long delay : new long[]{600, 1500, 3000}) {
                phoneLabel.postDelayed(() -> {
                    CookieManager.getInstance().flush();
                    renderRows();
                }, delay);
            }
        });
        current = d;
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
        // 全部绿灯 → 直接进功能页
        phoneLabel.postDelayed(() -> {
            boolean allIn = true;
            for (String p : Auth.PLATFORMS) {
                if (!(Auth.loggedIn(p) || Auth.markedLogin(this, p))) { allIn = false; break; }
            }
            if (allIn && !isFinishing()) goMain();
        }, 1200);
    }

    @Override protected void onPause() {
        super.onPause();
        unregisterSms();
        try { CookieManager.getInstance().flush(); } catch (Throwable ignore) { }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    private boolean autoSendOn() {
        return getSharedPreferences("pcwatch", MODE_PRIVATE).getBoolean("auto_send", false);
    }

    private void setAutoSend(boolean v) {
        getSharedPreferences("pcwatch", MODE_PRIVATE).edit().putBoolean("auto_send", v).apply();
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) { return "?"; }
    }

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
