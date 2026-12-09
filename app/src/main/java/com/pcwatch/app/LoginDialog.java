package com.pcwatch.app;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 从底部弹出的平台登录面板（带滑入动画） */
public class LoginDialog extends Dialog {

    public interface OnDone { void onClosed(); }

    private final String url;
    private final String title;
    private final OnDone onDone;
    private WebView web;
    private String phone;

    public LoginDialog(Context ctx, String title, String url, OnDone onDone) {
        super(ctx);
        this.title = title;
        this.url = url;
        this.onDone = onDone;
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(savedInstanceState);

        int pad = dp(16);
        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(12), pad, pad);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        root.setBackground(bg);

        TextView t = new TextView(getContext());
        t.setText("登录" + title);
        t.setTextSize(17f);
        t.setTextColor(Color.parseColor("#1A1C30"));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(8), 0, dp(10));
        root.addView(t);

        TextView hint = new TextView(getContext());
        hint.setText("登录态只保存在本机 · 完成后点下方按钮");
        hint.setTextSize(12f);
        hint.setTextColor(Color.parseColor("#8A90A8"));
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, 0, 0, dp(10));
        root.addView(hint);

        web = new WebView(getContext());
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUserAgentString("Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36");
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        phone = Auth.ownNumber(getContext());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                return !(u.startsWith("http") || u.startsWith("about:"));
            }
            @Override public void onPageFinished(WebView v, String u) {
                if (phone == null) return;
                String js = "(function(){var p='" + phone + "';"
                        + "var i=document.querySelector('input[type=tel],input[name*=phone],input[name*=mobile],input[id*=phone],input[placeholder*=\u624b\u673a]');"
                        + "if(!i)return;if(i.value&&i.value.length>=11)return;"
                        + "i.focus();i.value=p;i.dispatchEvent(new Event('input',{bubbles:true}));"
                        + "i.dispatchEvent(new Event('change',{bubbles:true}));})()";
                v.evaluateJavascript(js, null);
            }
        });
        web.loadUrl(url);
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        Button done = new Button(getContext());
        done.setText("完成登录");
        done.setAllCaps(false);
        done.setTextColor(Color.WHITE);
        done.setTextSize(16f);
        GradientDrawable bb = new GradientDrawable();
        bb.setColor(Color.parseColor("#F76A96"));
        bb.setCornerRadius(dp(24));
        done.setBackground(bb);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        dlp.topMargin = dp(12);
        done.setOnClickListener(v -> {
            CookieManager.getInstance().flush();
            dismiss();
            if (onDone != null) onDone.onClosed();
        });
        root.addView(done, dlp);

        setContentView(root);

        Window win = getWindow();
        if (win != null) {
            win.setBackgroundDrawableResource(android.R.color.transparent);
            WindowManager.LayoutParams lp = win.getAttributes();
            lp.width = WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = (int) (getContext().getResources().getDisplayMetrics().heightPixels * 0.86f);
            lp.gravity = Gravity.BOTTOM;
            win.setAttributes(lp);
            win.setWindowAnimations(android.R.style.Animation_InputMethod);
        }
    }

    /** 填号码 + 自动点"发送验证码" */
    private static String fillAndSendJs(String p) {
        return "(function(){var p='" + p + "';"
                + "var i=document.querySelector('input[type=tel],input[name*=phone],input[name*=mobile],input[id*=phone],input[placeholder*=\u624b\u673a]');"
                + "if(!i)return 'nofield';"
                + "i.focus();i.value=p;i.dispatchEvent(new Event('input',{bubbles:true}));"
                + "i.dispatchEvent(new Event('change',{bubbles:true}));i.blur();"
                + "var els=[].slice.call(document.querySelectorAll('a,button,div,span'));"
                + "var b=els.filter(function(e){var t=(e.innerText||'').trim();"
                + "return /\u53d1\u9001\u9a8c\u8bc1\u7801|\u83b7\u53d6\u9a8c\u8bc1\u7801|\u83b7\u53d6\u77ed\u4fe1\u9a8c\u8bc1\u7801|\u514d\u8d39\u83b7\u53d6|\u53d1\u9001\u77ed\u4fe1/.test(t)&&t.length<14;});"
                + "if(b.length){b[0].click();return 'sent';}return 'filled';})()";
    }

    /** 把短信验证码填进验证码输入框 */
    public void fillCode(String code) {
        if (web == null) return;
        String js = "(function(){var c='" + code + "';"
                + "var ins=[].slice.call(document.querySelectorAll('input'));"
                + "var i=ins.filter(function(e){return /\u9a8c\u8bc1\u7801|code|sms/i.test((e.name||'')+(e.id||'')+(e.placeholder||''));})[0];"
                + "if(!i){i=ins.filter(function(e){return (e.type==='tel'||e.type==='number')&&e!==document.activeElement;})[1];}"
                + "if(!i)return;"
                + "i.focus();i.value=c;i.dispatchEvent(new Event('input',{bubbles:true}));"
                + "i.dispatchEvent(new Event('change',{bubbles:true}));})()";
        web.evaluateJavascript(js, null);
    }

    private int dp(int v) {
        return (int) (v * getContext().getResources().getDisplayMetrics().density);
    }
}
