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
                v.evaluateJavascript(injectJs(phone), null);
                // 页面重渲染后再补一次（隐私协议弹层关闭后号码被清空的问题）
                v.postDelayed(() -> v.evaluateJavascript(
                        "(function(){if(window.__hwApply)window.__hwApply();})()", null), 2500);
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

    /**
     * 注入器：
     * 1) React/Vue 受控输入必须用原生 setter 赋值，否则状态不同步（点了隐私同意就被洗掉）
     * 2) 自动切到"手机号登录"标签（京东默认是账号密码登录）
     * 3) 持续重试：页面重渲染后自动补回号码
     * 4) 自动点"发送验证码"
     */
    private static String injectJs(String password) {
        return "(function(){"
            + "var PHONE='" + password + "';"
            + "if(window.__hwPhone){window.__hwPhone=PHONE;if(window.__hwApply)window.__hwApply();return 'exists';}"
            + "window.__hwPhone=PHONE;"
            + "function nativeSet(el,val){"
            + "  try{var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');"
            + "    d.set.call(el,val);}catch(e){el.value=val;}"
            + "  el.dispatchEvent(new Event('input',{bubbles:true}));"
            + "  el.dispatchEvent(new Event('change',{bubbles:true}));"
            + "  el.dispatchEvent(new KeyboardEvent('keyup',{bubbles:true}));}"
            + "function docs(){var a=[document];"
            + "  [].slice.call(document.querySelectorAll('iframe')).forEach(function(f){"
            + "    try{if(f.contentDocument)a.push(f.contentDocument);}catch(e){}});return a;}"
            + "function findPhone(d){"
            + "  var all=[].slice.call(d.querySelectorAll('input'));"
            + "  return all.filter(function(e){"
            + "    var k=((e.name||'')+(e.id||'')+(e.className||'')+(e.placeholder||'')"
            + "      +(e.getAttribute('aria-label')||'')).toLowerCase();"
            + "    return e.type==='tel'||/phone|mobile|tel|\\u624b\\u673a|\\u53f7\\u7801/.test(k);"
            + "  })[0];}"
            + "function clickByText(d,re,maxLen){"
            + "  var els=[].slice.call(d.querySelectorAll('a,button,div,span,li,label'));"
            + "  var hit=els.filter(function(e){var t=(e.innerText||'').trim();"
            + "    return t.length>0&&t.length<=(maxLen||14)&&re.test(t);});"
            + "  if(hit.length){hit[0].click();return true;}return false;}"
            + "var sent=false;"
            + "function apply(){"
            + "  var ds=docs(), field=null;"
            + "  for(var i=0;i<ds.length;i++){var f=findPhone(ds[i]);if(f){field=f;break;}}"
            + "  if(!field){"
            + "    for(var j=0;j<ds.length;j++){clickByText(ds[j],/\\u624b\\u673a\\u53f7\\u767b\\u5f55|\\u9a8c\\u8bc1\\u7801\\u767b\\u5f55|\\u77ed\\u4fe1\\u767b\\u5f55|\\u624b\\u673a\\u767b\\u5f55/,12);}"
            + "    return 'notab';"
            + "  }"
            + "  if((field.value||'').length<11){field.focus();nativeSet(field,PHONE);}"
            + "  if(!sent&&(field.value||'').length>=11){"
            + "    for(var k=0;k<ds.length;k++){"
            + "      if(clickByText(ds[k],/\\u53d1\\u9001\\u9a8c\\u8bc1\\u7801|\\u83b7\\u53d6\\u9a8c\\u8bc1\\u7801|\\u83b7\\u53d6\\u77ed\\u4fe1|\\u514d\\u8d39\\u83b7\\u53d6|\\u53d1\\u9001\\u77ed\\u4fe1/,14)){sent=true;break;}"
            + "    }"
            + "  }"
            + "  return 'ok';"
            + "}"
            + "window.__hwApply=apply;"
            + "apply();"
            + "var n=0;var t=setInterval(function(){apply();n++;if(n>60)clearInterval(t);},700);"
            + "document.addEventListener('click',function(){setTimeout(apply,350);setTimeout(apply,900);},true);"
            + "try{new MutationObserver(function(){setTimeout(apply,250);}).observe(document.body,{childList:true,subtree:true});}catch(e){}"
            + "return 'injected';})()";
    }

    /** 把短信验证码填进验证码输入框（同样用原生 setter） */
    public void fillCode(final String code) {
        if (web == null) return;
        String js = "(function(){var c='" + code + "';"
                + "function nativeSet(el,val){try{var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');d.set.call(el,val);}catch(e){el.value=val;}"
                + "el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));}"
                + "var ins=[].slice.call(document.querySelectorAll('input'));"
                + "var i=ins.filter(function(e){return /\\u9a8c\\u8bc1\\u7801|code|sms|verify/i.test((e.name||'')+(e.id||'')+(e.placeholder||''));})[0];"
                + "if(!i){i=ins.filter(function(e){return (e.type==='tel'||e.type==='number');})[1];}"
                + "if(!i)return 'nocode';"
                + "i.focus();nativeSet(i,c);return 'ok';})()";
        web.evaluateJavascript(js, null);
    }

    private int dp(int v) {
        return (int) (v * getContext().getResources().getDisplayMetrics().density);
    }
}
