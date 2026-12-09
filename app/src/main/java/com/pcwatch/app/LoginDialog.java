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

/**
 * 平台登录面板：
 * - auto=true：按「切手机号登录 → 填号码 → 同意协议 → 发送验证码」的顺序平滑推进，验证码由用户自己填
 * - auto=false：只打开登录页
 * 每一步的结果回显在提示条上，便于定位卡在哪。
 */
public class LoginDialog extends Dialog {

    public interface OnDone { void onClosed(); }

    private final String url;
    private final String title;
    private final boolean auto;
    private final OnDone onDone;

    private WebView web;
    private TextView hint;
    private String phone;

    public LoginDialog(Context ctx, String title, String url, boolean auto, OnDone onDone) {
        super(ctx);
        this.title = title;
        this.url = url;
        this.auto = auto;
        this.onDone = onDone;
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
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
        t.setText(auto ? ("自动登录 · " + title) : ("登录 · " + title));
        t.setTextSize(17f);
        t.setTextColor(Color.parseColor("#1A1C30"));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(8), 0, dp(6));
        root.addView(t);

        hint = new TextView(getContext());
        hint.setText(auto ? "准备中…（会依次：切手机号登录 → 填号码 → 同意协议 → 发送验证码）"
                          : "登录态只保存在本机");
        hint.setTextSize(12f);
        hint.setTextColor(Color.parseColor("#8A90A8"));
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, 0, 0, dp(10));
        hint.setOnClickListener(v -> dump());

        LinearLayout tools = new LinearLayout(getContext());
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setPadding(0, 0, 0, dp(8));

        Button dumpBtn = new Button(getContext());
        dumpBtn.setAllCaps(false);
        dumpBtn.setText("诊断页面结构");
        dumpBtn.setTextSize(12f);
        dumpBtn.setTextColor(Color.parseColor("#3A5CC8"));
        dumpBtn.setBackgroundColor(Color.TRANSPARENT);
        dumpBtn.setOnClickListener(v -> dump());
        tools.addView(dumpBtn, new LinearLayout.LayoutParams(0, dp(34), 1f));

        Button retry = new Button(getContext());
        retry.setAllCaps(false);
        retry.setText("重跑自动流程");
        retry.setTextSize(12f);
        retry.setTextColor(Color.parseColor("#F76A96"));
        retry.setBackgroundColor(Color.TRANSPARENT);
        retry.setOnClickListener(v -> {
            if (phone == null) { step("没有号码：请先录入本机号码"); return; }
            web.evaluateJavascript(injector(phone), value -> step("已重新开始自动流程"));
        });
        tools.addView(retry, new LinearLayout.LayoutParams(0, dp(34), 1f));

        root.addView(tools);

        web = new WebView(getContext());
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSupportMultipleWindows(false);
        s.setLoadsImagesAutomatically(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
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
                step("页面已加载");
                if (!auto || phone == null) return;
                v.evaluateJavascript(injector(phone), value -> step("注入完成"));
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
            lp.height = (int) (getContext().getResources().getDisplayMetrics().heightPixels * 0.88f);
            lp.gravity = Gravity.BOTTOM;
            win.setAttributes(lp);
            win.setWindowAnimations(android.R.style.Animation_InputMethod);
        }
    }

    /** 把页面里的 input / button 结构导出到剪贴板与提示条 */
    private void dump() {
        String js = "(function(){"
                + "function txt(e){return ((e.innerText||'')+(e.value||'')).replace(/\\s+/g,' ').trim().slice(0,20);}"
                + "var ins=[].slice.call(document.querySelectorAll('input')).slice(0,8).map(function(e){"
                + "  return 'input['+(e.type||'')+'|'+(e.name||'')+'|'+(e.id||'')+'|'+(e.placeholder||'')+'|'+(e.className||'').slice(0,24)+']';});"
                + "var bs=[].slice.call(document.querySelectorAll('a,button,div,span')).filter(function(e){var t=txt(e);return t&&t.length<14;}).slice(0,14).map(function(e){return 'btn['+txt(e)+']';});"
                + "return 'URL:'+location.host+'\\n'+ins.join('\\n')+'\\n'+bs.join('\\n');})()";
        web.evaluateJavascript(js, value -> {
            String text = value == null ? "(空)" : value.replace("\\n", "\n").replace("\\", "");
            try {
                android.content.ClipboardManager cm = (android.content.ClipboardManager)
                        getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("hw-dump", text));
            } catch (Throwable ignore) { }
            step("已复制页面结构到剪贴板（贴给我即可）");
        });
    }

    private void step(String s) {
        if (hint != null) hint.post(() -> hint.setText(s));
    }

    /** 平滑推进：不抢跑，每步之间留 900ms */
    private String injector(String pwd) {
        return "(function(){"
            + "var P='" + pwd + "';"
            + "function rep(s){try{if(window.__HW&&window.__HW.rep)window.__HW.rep(s);}catch(e){}}"
            + "function nativeSet(el,v){try{var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');d.set.call(el,v);}"
            + "catch(e){el.value=v;}['input','change','keyup'].forEach(function(t){el.dispatchEvent(new Event(t,{bubbles:true}));});}"
            + "function all(sel){return [].slice.call(document.querySelectorAll(sel));}"
            + "function phoneInput(){"
            + "  return all('input').filter(function(e){"
            + "    var k=((e.name||'')+(e.id||'')+(e.className||'')+(e.placeholder||'')+(e.getAttribute('aria-label')||'')).toLowerCase();"
            + "    return e.type==='tel'||/phone|mobile|tel|mobilephone|\\u624b\\u673a|\\u53f7\\u7801/i.test(k);})[0];}"
            + "function clickText(re,max){"
            + "  var els=all('a,button,div,span,li,label,p');"
            + "  for(var i=0;i<els.length;i++){var t=(els[i].innerText||'').replace(/\\s+/g,'').trim();"
            + "    if(t&&t.length<=(max||16)&&re.test(t)){els[i].click();return t;}}"
            + "  return null;}"
            + "var sentSend=false, agreed=false, filled=false, tabbed=false;"
            + "function doTab(){if(tabbed)return;var r=clickText(/^(\\u624b\\u673a\\u53f7\\u767b\\u5f55|\\u9a8c\\u8bc1\\u7801\\u767b\\u5f55|\\u77ed\\u4fe1\\u767b\\u5f55|\\u624b\\u673a\\u767b\\u5f55)$/,10);"
            + "  if(r){tabbed=true;rep('已切到 '+r);}else{rep('未找到手机号登录标签，尝试直接填号');}}"
            + "function doFill(){var i=phoneInput();if(!i){rep('未找到号码输入框');return;}"
            + "  if((i.value||'').length>=11){filled=true;return;}"
            + "  i.focus();nativeSet(i,P);filled=true;rep('已填入号码');}"
            + "function doAgree(){if(agreed)return;"
            + "  var r=clickText(/^(\\u540c\\u610f\\u5e76\\u7ee7\\u7eed|\\u540c\\u610f|\\u540c\\u610f\\u534f\\u8bae|\\u6211\\u5df2\\u9605\\u8bfb\\u5e76\\u540c\\u610f|\\u77e5\\u9053\\u4e86)$/,20);"
            + "  if(r){agreed=true;rep('已同意协议');}"
            + "  else{"
            + "    var cb=all('input[type=checkbox]').filter(function(c){return !c.checked;})[0];"
            + "    if(cb){cb.click();agreed=true;rep('已勾选协议');}"
            + "  }}"
            + "function doSend(){if(sentSend)return;"
            + "  var r=clickText(/\\u83b7\\u53d6\\u77ed\\u4fe1\\u9a8c\\u8bc1\\u7801|\\u83b7\\u53d6\\u9a8c\\u8bc1\\u7801|\\u53d1\\u9001\\u77ed\\u4fe1|\\u53d1\\u9001\\u9a8c\\u8bc1\\u7801|\\u514d\\u8d39\\u83b7\\u53d6/,16);"
            + "  if(r){sentSend=true;rep('已点发送验证码');}else{rep('未找到发送验证码按钮');}}"
            + "setTimeout(doTab,700);"
            + "setTimeout(doFill,1700);"
            + "setTimeout(doAgree,2700);"
            + "setTimeout(function(){doFill();},3100);"
            + "setTimeout(doSend,3800);"
            + "setTimeout(function(){doFill();},4600);"
            + "return 'started';})()";
    }

    private int dp(int v) {
        return (int) (v * getContext().getResources().getDisplayMetrics().density);
    }
}
