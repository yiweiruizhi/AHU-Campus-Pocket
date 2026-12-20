package cn.campus.pocket;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.webkit.*;
import org.json.*;
import java.io.*;

final class PowerSession {
    interface Reply { void done(JSONObject answer); }
    interface Login { void changed(String phase); void done(String error); }
    static final String LOGIN_REQUIRED="校园卡登录已失效", VERIFY_REQUIRED="学校要求额外验证", REJECTED="学校未通过账号验证；请核对账号和密码";
    static final String LOGIN_URL = "https://ycard.ahu.edu.cn/berserker-auth/cas/redirect/neusoftCas?targetUrl=https%3A%2F%2Fycard.ahu.edu.cn%2Fplat%2F%3Fname%3DloginTransit";
    private final Activity activity;
    private final Context context;
    private final Handler clock = new Handler(Looper.getMainLooper());
    final WebView web;
    private final String inspect, submit, confirm, rpc;
    private String user, password;
    private Login login;
    private AlertDialog device;
    private boolean verified, dead, confirmed, silent, clickedPassword, promptDevice;
    private long loginDeadline, generation, counter;
    private String failed = "";
    private long authNavigations;

    PowerSession(Context c,Activity a) {
        activity=a;context=c;
        inspect=asset("power-auth.js"); submit=asset("login-submit.js"); confirm=asset("login-confirm.js"); rpc=asset("power-rpc.js");
        web=new WebView(c);
        if(a==null){
            // A detached WebView still needs a viewport for the school's form visibility checks.
            int width=Math.max(320,c.getResources().getDisplayMetrics().widthPixels);
            int height=Math.max(640,c.getResources().getDisplayMetrics().heightPixels);
            web.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
            web.layout(0,0,width,height);
        }
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        web.setFocusable(false);
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);s.setSupportMultipleWindows(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setSaveFormData(false);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                if(!r.isForMainFrame()) return !trusted(r.getUrl());
                if(trusted(r.getUrl())) return false;
                if(login!=null)finishLogin("学校跳转到不支持的页面");
                return true;
            }
            @Override public void onPageStarted(WebView v,String u,Bitmap icon){
                if(!trusted(Uri.parse(u))){
                    if(!"about:blank".equals(u)){v.stopLoading();if(login!=null)finishLogin("已停止不支持的跳转");}
                    return;
                }
                authNavigations++;
            }
            @Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e){
                h.cancel(); if(login!=null) finishLogin("学校连接证书校验未通过");
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                if(login!=null&&r.isForMainFrame()&&!e.getDescription().toString().contains("ERR_ABORTED"))
                    finishLogin("校园卡连接失败（"+e.getErrorCode()+"）");
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){
                if(login!=null&&r.isForMainFrame()) finishLogin("学校登录返回 HTTP "+e.getStatusCode());
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onJsAlert(WebView v,String u,String message,JsResult result){
                result.cancel();
                if(login!=null)finishLogin(message!=null&&message.matches("(?s).*?(密码|账号).*")?REJECTED:VERIFY_REQUIRED);
                return true;
            }
            @Override public boolean onJsConfirm(WebView v,String u,String m,JsResult result){result.cancel();return true;}
            @Override public boolean onConsoleMessage(ConsoleMessage m){return true;}
        });
    }
    private String asset(String name) {
        try(InputStream in=context.getAssets().open(name); ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[4096]; int n; while((n=in.read(b))!=-1)out.write(b,0,n);
            return out.toString("UTF-8");
        }catch(IOException e){throw new IllegalStateException("Missing asset",e);}
    }
    private static boolean trusted(Uri u){
        return "https".equals(u.getScheme())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&
            ("one.ahu.edu.cn".equals(u.getHost())||"ycard.ahu.edu.cn".equals(u.getHost()));
    }
    private Uri current(){return Uri.parse(web.getUrl()==null?"":web.getUrl());}
    private boolean cas(Uri u){
        if(!trusted(u)||!"one.ahu.edu.cn".equals(u.getHost())||!"/cas/login".equals(u.getPath()))return false;
        try{
            Uri service=Uri.parse(u.getQueryParameter("service"));
            if(!trusted(service)||!"ycard.ahu.edu.cn".equals(service.getHost())||!"/berserker-auth/cas/login/neusoftCas".equals(service.getPath()))return false;
            Uri redirect=Uri.parse(service.getQueryParameter("redirectUrl"));
            return platform(redirect)&&"/plat/".equals(redirect.getPath())&&"loginTransit".equals(redirect.getQueryParameter("name"));
        }catch(Exception e){return false;}
    }
    private boolean platform(Uri u){
        return trusted(u)&&"ycard.ahu.edu.cn".equals(u.getHost())&&u.getPath()!=null&&u.getPath().startsWith("/plat/");
    }
    boolean ready(){return verified&&platform(current());}
    void invalidate(){verified=false;}
    boolean usedPassword(){return clickedPassword;}
    void restore(Login listener){begin(null,null,activity!=null,listener);}
    void signIn(String account,String secret,Login listener){signIn(account,secret,activity!=null,listener);}
    void signIn(String account,String secret,boolean allowDevice,Login listener){begin(account,secret,activity!=null&&allowDevice,listener);}
    private void begin(String account,String secret,boolean allowDevice,Login listener){
        if(dead)return;
        generation++;authNavigations=0;failed="";confirmed=false;verified=false;clickedPassword=false;
        silent=secret==null;promptDevice=allowDevice;user=account;password=secret;login=listener;
        loginDeadline=SystemClock.elapsedRealtime()+(silent?22000:85000);
        listener.changed("正在连接校园卡");
        web.stopLoading();
        final long g=generation;
        clock.postDelayed(()->checkLoginDeadline(g),1000);
        // Clear only the old token on this WebView tab. The academic portal's cookies stay intact.
        Runnable open=()->{
            if(dead||g!=generation||login==null)return;
            web.loadUrl(LOGIN_URL);loginTick(g);
        };
        if(platform(current()))eval("(()=>{if(location.origin==='https://ycard.ahu.edu.cn')sessionStorage.removeItem('access_token');return {};})()",r->open.run());
        else open.run();
    }
    private void checkLoginDeadline(long g){
        if(dead||login==null||g!=generation)return;
        if(device==null&&SystemClock.elapsedRealtime()>loginDeadline){finishLogin("校园卡登录超时；请检查校园网或稍后重试");return;}
        clock.postDelayed(()->checkLoginDeadline(g),1000);
    }
    private void loginTick(long g){
        if(dead||login==null||g!=generation)return;
        if(device!=null){clock.postDelayed(()->loginTick(g),800);return;}
        if(SystemClock.elapsedRealtime()>loginDeadline){finishLogin("校园卡登录超时；请检查校园网或稍后重试");return;}
        Uri u=current();
        if(authNavigations==0||(!cas(u)&&!platform(u))){clock.postDelayed(()->loginTick(g),800);return;}
        eval(inspect, data->{
            if(dead||g!=generation||login==null)return;
            if(data.optBoolean("ready")){
                verified=true;CookieManager.getInstance().flush();finishLogin(null);return;
            }
            if(data.optBoolean("challenge")||(data.optBoolean("device")&&!promptDevice)){finishLogin(VERIFY_REQUIRED);return;}
            if(data.optBoolean("rejected")){finishLogin(REJECTED);return;}
            if(silent&&(data.optBoolean("login")||data.optBoolean("device"))){finishLogin(LOGIN_REQUIRED);return;}
            if(data.optBoolean("device")&&!confirmed&&device==null){
                askDevice(g);
            }else if(data.optBoolean("login")&&!data.optBoolean("clicked")&&password!=null&&cas(current())){
                login.changed("正在提交智慧安大登录");
                String href=JSONObject.quote(current().toString());
                eval("(()=>{if(location.href!=="+href+")return {kind:'waiting'};return "+submit+"("+JSONObject.quote(user)+","+JSONObject.quote(password)+");})()",out->{
                    if(dead||g!=generation||login==null)return;
                    String kind=out.optString("kind");
                    if("script-error".equals(kind)||"blocked".equals(kind)){finishLogin("学校登录表单未能提交");return;}
                    if("clicked".equals(kind)){clickedPassword=true;password=null;user=null;}
                    clock.postDelayed(()->loginTick(g),800);
                });
                return;
            }else if(data.optBoolean("dispatched")||platform(current())){
                login.changed("正在等待校园卡建立会话");
            }
            clock.postDelayed(()->loginTick(g),800);
        });
    }
    private void askDevice(long g){
        long opened=SystemClock.elapsedRealtime();
        device=new AlertDialog.Builder(activity).setTitle("确认本次学校登录")
            .setMessage("智慧安大要求确认当前设备。继续只处理本次登录，不会勾选「绑定此设备」。")
            .setPositiveButton("继续",(d,w)->{
                device=null;if(login==null||g!=generation||!cas(current()))return;
                loginDeadline+=SystemClock.elapsedRealtime()-opened;
                confirmed=true;
                eval(confirm,r->{if(g==generation&&login!=null&&!"confirmed".equals(r.optString("kind")))finishLogin("学校设备确认页已变化");});
            }).setNegativeButton("取消",(d,w)->{device=null;if(g==generation)finishLogin("已取消学校验证");})
            .setOnCancelListener(d->{device=null;if(g==generation)finishLogin("已取消学校验证");}).create();
        device.show();
    }
    private void finishLogin(String error){
        Login l=login; login=null; user=null;password=null;
        if(device!=null){device.dismiss();device=null;}
        if(error!=null){failed=error;verified=false;web.stopLoading();}
        if(l!=null)l.done(error);
    }
    private void eval(String script, Reply callback) {
        if(dead)return;
        web.evaluateJavascript(script, raw->{
            JSONObject value;
            try{value=new JSONObject(raw);}catch(Exception e){value=new JSONObject();}
            if(!dead)callback.done(value);
        });
    }
    void request(JSONObject command,Reply callback){
        if(!ready()){callback.done(error("auth"));return;}
        String id=Long.toString(++counter); long g=generation;
        try{command.put("id",id);}catch(Exception e){callback.done(error("bad-request"));return;}
        eval(rpc+"("+command+")", out->{
            if(g!=generation)return;
            if(!"started".equals(out.optString("state"))){verified=false;callback.done(error("auth"));return;}
            poll(id,g,SystemClock.elapsedRealtime()+14500,callback);
        });
    }
    private void poll(String id,long g,long deadline,Reply reply){
        clock.postDelayed(()->{
            if(dead||g!=generation)return;
            if(!ready()){reply.done(error("auth"));return;}
            if(SystemClock.elapsedRealtime()>deadline){reply.done(error("timeout"));return;}
            eval(rpc+"({op:'poll',id:"+JSONObject.quote(id)+"})",out->{
                if(g!=generation)return;
                String state=out.optString("state");
                if("waiting".equals(state)){poll(id,g,deadline,reply);return;}
                if("auth".equals(state)||"wrong-page".equals(state)) verified=false;
                reply.done(state.isEmpty()?error("format"):out);
            });
        },350);
    }
    private static JSONObject error(String state){try{return new JSONObject().put("state",state);}catch(Exception e){return new JSONObject();}}
    String diagnostics(){return "校园卡会话："+(ready()?"就绪":"未就绪")+"；登录跳转："+authNavigations+(failed.isEmpty()?"":"；"+failed);}
    void cancel(){generation++;finishLogin("已取消登录");}
    void destroy(){
        dead=true;login=null;user=null;password=null;clock.removeCallbacksAndMessages(null);
        if(device!=null){device.dismiss();device=null;}
        web.stopLoading();web.destroy();
    }
}
