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
    private final boolean autoSend;
    private final OnDone onDone;

    private WebView web;
    private TextView hint;
    private String phone;

    public LoginDialog(Context ctx, String title, String url, boolean auto, boolean autoSend, OnDone onDone) {
        super(ctx);
        this.title = title;
        this.url = url;
        this.auto = auto;
        this.autoSend = autoSend;
        this.onDone = onDone;
    }

    @Override public void dismiss() {
        try { CookieManager.getInstance().flush(); } catch (Throwable ignore) { }
        super.dismiss();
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
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setSaveFormData(true);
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
                CookieManager.getInstance().flush();
                step("页面已加载");
                if (!auto || phone == null) return;
                v.evaluateJavascript(injector(phone), value -> step("自动流程已启动"));
                v.postDelayed(() -> v.evaluateJavascript("document.title", t -> {
                    String s2 = t == null ? "" : t.replace("\"", "");
                    if (s2.startsWith("HW|")) {
                        String st = s2.substring(3);
                        if (st.startsWith("filled:")) step("已填入尾号 " + st.substring(7) + "（不对就关掉去登录页改号码）");
                        else if (st.startsWith("riskblock")) step("平台风控拒绝该号码 → 建议改用「扫码」登录");
                        else step("进度：" + st);
                    }
                }), 6200);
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

    /** 平滑推进：切标签 → 填号 → 勾协议 → 发码；每步写 title 便于诊断 */
    private String injector(String pwd) {
        return "(function(){"
            + "var P='" + pwd + "';var AUTOSEND=" + (autoSend ? "true" : "false") + ";var LOG='';"
            + "function mark(t){LOG=t;try{document.title='HW|'+t;}catch(e){}}"
            + "function vis(e){var r=e.getBoundingClientRect();return r.width>0&&r.height>0;}"
            + "function nativeSet(el,v){"
            + "  el.focus();"
            + "  try{var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');d.set.call(el,v);}"
            + "  catch(e){el.value=v;}"
            + "  ['input','change','keyup','blur'].forEach(function(t){try{el.dispatchEvent(new Event(t,{bubbles:true}));}catch(e){}});"
            + "  try{el.dispatchEvent(new InputEvent('input',{bubbles:true,data:v}));}catch(e){}"
            + "  return el.value;}"
            + "function editable(e){"
            + "  if(e.readOnly||e.disabled)return false;"
            + "  if(e.getAttribute('readonly')!==null)return false;"
            + "  return true;}"
            + "function pickPhone(){"
            + "  var ins=[].slice.call(document.querySelectorAll('input')).filter(function(e){"
            + "    var t=(e.type||'text').toLowerCase();"
            + "    if(t==='checkbox'||t==='radio'||t==='hidden'||t==='submit'||t==='button'||t==='password')return false;"
            + "    if(!vis(e)||!editable(e))return false;"
            + "    var k=((e.name||'')+(e.id||'')+(e.className||'')+(e.placeholder||'')+(e.getAttribute('aria-label')||'')).toLowerCase();"
            + "    if(/authcode|checkcode|\\u9a8c\\u8bc1\\u7801|verify|smscode|\\u56fe\\u7247/.test(k))return false;"
            + "    if(/sim-input|siminput|sim_/.test(k))return false;"
            + "    return true;});"
            + "  if(!ins.length)return null;"
            + "  var score=ins.map(function(e){"
            + "    var k=((e.name||'')+(e.id||'')+(e.className||'')+(e.placeholder||'')).toLowerCase();"
            + "    var sc=0;"
            + "    if(/sms-login|login-id|mobile|phone/.test(k))sc+=6;"
            + "    if(/\\u8bf7\\u8f93\\u5165\\u624b\\u673a|\\u624b\\u673a\\u53f7/.test(e.placeholder||''))sc+=4;"
            + "    if(e.type==='tel')sc+=3;"
            + "    if((e.maxLength||0)>=11&&(e.maxLength||0)<=13)sc+=2;"
            + "    return {e:e,sc:sc};});"
            + "  score.sort(function(a,b){return b.sc-a.sc;});"
            + "  return score[0].e;}"
            + "function clickText(re,max){"
            + "  var els=[].slice.call(document.querySelectorAll('a,button,div,span,li,label,p'));"
            + "  var cand=[];"
            + "  for(var i=0;i<els.length;i++){var e=els[i];var t=(e.innerText||'').replace(/\\s+/g,'');"
            + "    if(!t||t.length>(max||16)||!vis(e))continue;"
            + "    if(/^(\\u5df2|\\u9a8c\\u8bc1\\u7801\\u5df2)/.test(t))continue;"
            + "    if(!re.test(t))continue;"
            + "    var sc=0;var tag=(e.tagName||'').toLowerCase();"
            + "    if(tag==='button'||tag==='a')sc+=5;"
            + "    if((e.getAttribute('role')||'')==='button')sc+=3;"
            + "    if(t.length<=8)sc+=2;"
            + "    cand.push({e:e,sc:sc});}"
            + "  if(!cand.length)return null;"
            + "  cand.sort(function(a,b){return b.sc-a.sc;});"
            + "  cand[0].e.click();return (cand[0].e.innerText||'').replace(/\\s+/g,'');}"
            + "function tickAgree(){"
            + "  var cbs=[].slice.call(document.querySelectorAll('input[type=checkbox]')).filter(function(c){return !c.checked;});"
            + "  if(cbs.length){cbs[0].click();return true;}"
            + "  var r=clickText(/^(\\u540c\\u610f\\u5e76\\u7ee7\\u7eed|\\u540c\\u610f|\\u6211\\u5df2\\u9605\\u8bfb\\u5e76\\u540c\\u610f|\\u77e5\\u9053\\u4e86)$/,20);"
            + "  return !!r;}"
            + "var didTab=false,didAgree=false,didSend=false;"
            + "function captcha(){"
            + "  var ins=[].slice.call(document.querySelectorAll('input'));"
            + "  return ins.some(function(e){"
            + "    var k=((e.name||'')+(e.id||'')+(e.placeholder||'')+(e.className||'')).toLowerCase();"
            + "    return /checkcode|\\u56fe\\u7247\\u9a8c\\u8bc1|imgcode/.test(k)&&vis(e);});}"
            + "function step1(){mark('start');"
            + "  if(!pickPhone()){var r=clickText(/^(\\u624b\\u673a\\u767b\\u5f55|\\u624b\\u673a\\u53f7\\u767b\\u5f55|\\u624b\\u673a\\u53f7\\u7801\\u767b\\u5f55|\\u9a8c\\u8bc1\\u7801\\u767b\\u5f55|\\u77ed\\u4fe1\\u767b\\u5f55|\\u624b\\u673a\\u53f7\\u5feb\\u6377\\u767b\\u5f55)$/,12);if(r)didTab=true;"
            + "    else{var r2=clickText(/\\u624b\\u673a.*\\u767b\\u5f55/,8);if(r2)didTab=true;}}}"
            + "function step2(){var i=pickPhone();if(!i){mark('noinput');return;}"
            + "  if((i.value||'').length>=11){mark('filled');return;}"
            + "  var got=nativeSet(i,P);"
            + "  mark((got&&got.length>=11)?('filled:'+got.substring(7)):'fillfail');}"
            + "function step3(){if(didAgree)return;if(tickAgree()){didAgree=true;mark('agreed');}}"
            + "function step4(){if(didSend)return;var r=clickText(/\\u83b7\\u53d6\\u77ed\\u4fe1\\u9a8c\\u8bc1\\u7801|\\u83b7\\u53d6\\u9a8c\\u8bc1\\u7801|\\u53d1\\u9001\\u77ed\\u4fe1|\\u53d1\\u9001\\u9a8c\\u8bc1\\u7801|\\u514d\\u8d39\\u83b7\\u53d6/,16);"
            + "  if(r){didSend=true;mark(captcha()?'sent+captcha':'sent:'+r);}else{mark(captcha()?'captcha':'nosend');}}"
            + "setTimeout(step3,500);"
            + "setTimeout(step1,1100);"
            + "setTimeout(step2,1900);"
            + "setTimeout(step3,2600);"
            + "setTimeout(step2,3100);"
            + "if(AUTOSEND)setTimeout(step4,3800);"
            + "setTimeout(function(){step2();},4600);"
            + "setTimeout(function(){var i=pickPhone();if(i&&(i.value||'').length<11)step2();},6200);"
            + "setTimeout(function(){var t=(document.body&&document.body.innerText)||'';"
            + "  if(/\\u672a\\u901a\\u8fc7\\u5b89\\u5168\\u98ce\\u9669\\u6838\\u9a8c|\\u8bf7\\u66f4\\u6362\\u5176\\u4ed6\\u624b\\u673a\\u53f7\\u7801/.test(t))mark('riskblock');},7000);"
            + "return 'ok';})()";
    }

    private int dp(int v) {
        return (int) (v * getContext().getResources().getDisplayMetrics().density);
    }
}
