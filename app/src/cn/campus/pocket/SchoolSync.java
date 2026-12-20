package cn.campus.pocket;
import android.app.Activity;import android.content.*;import android.graphics.Bitmap;import android.net.Uri;import android.net.http.SslError;import android.os.*;import android.view.*;import android.webkit.*;import android.widget.FrameLayout;import org.json.*;import java.io.*;
/** Reads authenticated school documents behind the permanently opaque app UI. */
public final class SchoolSync {
 public interface Listener{void changed();void loginRequired(String message);void authenticated();void complete();void rememberFailed();void rememberChanged();}
 private static final String VPN=SchoolPage.ACADEMIC_VPN;
 final StudyPlanSync plan;private final Activity activity;private final Listener listener;private final android.content.SharedPreferences prefs;private final Handler handler=new Handler();private final WebView engine;public final SyncState state=new SyncState();
 private final SyncPulse pulse=new SyncPulse();private long operationStarted=0,operationEnded=0,devicePromptAt=0;private String lastPage="";private boolean heartbeatRunning=false;private volatile boolean deviceRequestSeen=false;private int domChecks=0,navigations=0;private String lastKind="none",lastDevice="none";
 private final AcademicHandoff academic=new AcademicHandoff(),role=new AcademicHandoff();private final SchoolLanding landing=new SchoolLanding();private final CasContinuation cas=new CasContinuation();private boolean triedPortalSSO=false;private boolean automatic=false,examsOnly=false;
 private android.app.AlertDialog deviceDialog;private boolean deviceConfirmed=false;
 private String rememberAfterLogin,continuationSecret;
 private boolean manualInput,unlocking,checkedSaved,manuallyRequested;
 private RememberedLogin.Ticket savedAttempt;
 private int generation=0,attempts=0;private boolean submitted=false,submitting=false,dispatched=false,destroyed=false;private long submittedAt=0,loginReadyAt=0;private String pendingAccount=null,pendingPassword=null,expectedAccount=null;private final String extract,submitScript,confirmScript,academicScript,entryScript,portalScript,examExtract;
 public SchoolSync(Activity a,FrameLayout root,Listener l){activity=a;listener=l;plan=new StudyPlanSync(a,l::changed);prefs=Reminders.prefs(a);extract=asset("extract.js");submitScript=asset("login-submit.js");confirmScript=asset("login-confirm.js");academicScript=asset("academic-sso.js");entryScript=asset("academic-entry.js");portalScript=asset("portal-entry.js");examExtract=asset("exam-extract.js");engine=new WebView(a);engine.setFocusable(false);engine.setFocusableInTouchMode(false);engine.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);engine.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);root.addView(engine,new FrameLayout.LayoutParams(-1,-1));WebSettings s=engine.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportMultipleWindows(false);engine.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);engine.setWebChromeClient(new WebChromeClient(){@Override public boolean onJsAlert(WebView v,String u,String message,JsResult result){result.cancel();if(state.active){
 boolean rejected=message!=null&&message.matches("(?s).*?(用户名或密码错误|用户名密码错误|账号或密码错误|密码不正确|密码错误).*?");
 if(rejected)rejectedLogin();else needLogin("学校弹出了额外登录提示（L07），请稍后重试");
 }return true;}});CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(engine,true);engine.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){if(!state.active)return !"about:blank".equals(r.getUrl().toString());if(trusted(r.getUrl().toString()))return false;fail("学校返回了不支持的连接，已有内容已保留");return true;}@Override public void onPageStarted(WebView v,String u,Bitmap icon){if(!state.active)return;if(submitting){submitting=false;submitted=true;dispatched=true;submittedAt=SystemClock.elapsedRealtime();pendingPassword=null;pendingAccount=null;}generation++;attempts=0;navigations++;pulse.navigated();lastPage=u;
 String route=SchoolPage.route(u);if(!"portal".equals(route))portalWide(false);landing.navigated(u);navigationStage(route);cas.observed(u);
 if("academic-entry".equals(route))academicMessage("正在进入学生教务系统…");
 else if("student-sso".equals(route))academicMessage("正在等待教务单点登录跳转…");
 else if("academic-login".equals(route))academicMessage("正在等待教务登录入口…");
 else if(route.matches("school|vpn-entry|portal"))academicMessage("正在等待学校登录跳转…");
 else if(submitted){state.message=state.phase==3?"正在查询考试安排…":state.phase==2?"正在载入学校成绩…":isLoginPage(u)?"正在等待学校登录…":"学校正在跳转，正在获取课表…";listener.changed();}
 }@Override public void onPageCommitVisible(WebView v,String u){if(!destroyed&&state.active&&trusted(u)&&samePage(u,v.getUrl()))pulse.committed();}
 @Override public void onPageFinished(WebView v,String u){if(!destroyed&&state.active&&trusted(u)&&samePage(u,v.getUrl()))pulse.committed();CookieManager.getInstance().flush();}@Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){if(deviceRequest(r.getUrl()))deviceRequestSeen=true;return null;}@Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(state.active&&!e.getDescription().toString().contains("ERR_ABORTED")&&(r.isForMainFrame()||deviceRequest(r.getUrl())))fail(deviceRequest(r.getUrl())?"学校设备验证连接失败（L10），请检查网络后重试":"连接学校失败，请检查网络后重试");}@Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse response){if(state.active&&(r.isForMainFrame()||deviceRequest(r.getUrl())))fail("学校连接返回 HTTP "+response.getStatusCode()+"（L10），请稍后重试");}@Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e){h.cancel();if(state.active)fail("学校连接验证未通过，已停止登录");}});}
 private String asset(String name){try{InputStream in=activity.getAssets().open(name);ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)b.write(buf,0,n);in.close();return b.toString("UTF-8");}catch(Exception e){return "";}}
 private boolean trusted(String value){try{Uri u=Uri.parse(value);String h=u.getHost();return "https".equals(u.getScheme())&&h!=null&&(h.equals("ahu.edu.cn")||h.endsWith(".ahu.edu.cn"))&&(u.getPort()==-1||u.getPort()==443);}catch(Exception e){return false;}}
 private String readBase(){return SchoolPage.readBase(engine.getUrl(),base());}
 private String base(){return "campus".equals(Reminders.options(activity).optString("network","vpn"))?"https://jw.ahu.edu.cn":VPN;}
 public boolean hasAccount(){return Reminders.object(activity,"schedule").has("account");}
 private void endClock(){if(operationStarted>0&&operationEnded==0)operationEnded=SystemClock.elapsedRealtime();}
 private boolean samePage(String a,String b){try{return Uri.parse(a).buildUpon().fragment(null).build().equals(Uri.parse(b).buildUpon().fragment(null).build());}catch(Exception e){return false;}}
 public String diagnostic(){
  String page=SchoolPage.route(lastPage);
  String runtime="unknown";try{android.content.pm.PackageInfo info=WebView.getCurrentWebViewPackage();if(info!=null)runtime=info.versionName;}catch(Exception ignored){}
  return "安大课间 0.7.7\nAndroid "+Build.VERSION.SDK_INT+" / WebView "+runtime+"\n连接="+(base().startsWith(VPN)?"WebVPN":"校园网")+" / 页面="+page+"\n状态="+state.status+" / "+state.message+"\n等待="+Math.max(0,operationStarted==0?0:((operationEnded==0?SystemClock.elapsedRealtime():operationEnded)-operationStarted)/1000)+"秒 / 导航="+navigations+" / 检查="+domChecks+"\n页面结果="+lastKind+" / 设备结果="+lastDevice+"\n原生观察到设备请求="+deviceRequestSeen+"\n教务入口="+academic.result()+" / 点击="+academic.clicks()+"\n学生入口="+role.result()+" / 点击="+role.clicks()+"\n跳转="+landing.trail()+"\n文档="+landing.document()+"\n认证目标="+cas.service()+" / 二次认证="+cas.outcome()+"\n门户入口="+landing.portalDiagnostic()+"\n门户布局="+landing.viewportDiagnostic();
 }
 private boolean deviceRequest(Uri u){return u!=null&&trusted(u.toString())&&u.getPath()!=null&&u.getPath().endsWith("/cas/device");}
 public String message(){return state.message;}
 private void startHeartbeat(){
  if(heartbeatRunning)return;heartbeatRunning=true;
  handler.post(new Runnable(){public void run(){
   if(destroyed||!state.active){heartbeatRunning=false;return;}
   long now=SystemClock.elapsedRealtime();
   if(deviceDialog==null&&role.timedOut(now)){landingFailure();heartbeatRunning=false;return;}
   if(deviceDialog==null&&academic.timedOut(now)){academicFailure();heartbeatRunning=false;return;}
   if(deviceDialog==null&&landing.timedOut(now)){landingFailure();heartbeatRunning=false;return;}
   if(deviceDialog==null&&now-operationStarted>=180000){fail("同步等待超时（L12），已有数据已保留");heartbeatRunning=false;return;}
   // This timeout runs on Android, even if JS or page loading stops replying.
   if(deviceDialog==null&&submitted&&submittedAt>0&&state.phase==1&&isLoginPage(lastPage)&&!cas.handoffPending(dispatched,academic.clicks(),generation)&&now-submittedAt>=60000){needLogin("学校账号与设备验证未完成（L11），可重试或切换连接方式");heartbeatRunning=false;return;}
   poll(generation);handler.postDelayed(this,1000);
  }});
 }
 private void academicMessage(String text){if(!text.equals(state.message)){state.message=text;listener.changed();}}
 private void navigationStage(String route){long now=SystemClock.elapsedRealtime();academic.navigated("academic-login".equals(route),now);role.navigated("academic-entry".equals(route),now);}
 private void landingFailure(){fail("学校登录未跳转到教务页面（L14），已有数据已保留");}
 private String handoffScript(String route,String url,boolean click){
  if("academic-entry".equals(route)){
   String root="jw.ahu.edu.cn".equals(Uri.parse(url).getHost())?"https://jw.ahu.edu.cn":VPN;
   return entryScript+"("+click+","+JSONObject.quote(root)+")";
  }
  return academicScript+"("+click+")";
 }
 private void academicFailure(){fail(academic.dispatched()||academic.clicks()>0?"学校未完成教务认证跳转（L13），请重试":"教务登录入口未加载或暂不兼容（L13），请重试");}
 private void handoffResult(String raw,final int token,boolean fromClick,final String route){
  boolean rolePage="academic-entry".equals(route);AcademicHandoff handoff=rolePage?role:academic;
  String kind;try{kind=new JSONObject(raw).optString("kind");}catch(Exception e){kind="invalid-response";}
  if(fromClick&&kind.matches("waiting|missing|disabled|ambiguous|blocked"))handoff.notClicked(token);
  lastKind=route;handoff.observed(kind);
  if(rolePage)academicMessage("正在进入学生教务系统…");
  else if(handoff.dispatched())academicMessage("正在等待学校完成教务认证…");
  else academicMessage("正在等待教务登录入口…");
  if(fromClick||!"ready".equals(kind))return;
  if(handoff.exhausted(token)){if(rolePage)landingFailure();else academicFailure();return;}
  if(!handoff.mayClick(token))return;
  String url=engine.getUrl();handoff.clicked(token);if(!rolePage)academicMessage("正在等待学校完成教务认证…");
  engine.evaluateJavascript(handoffScript(route,url,true),answer->{
   if(!destroyed&&state.active&&token==generation&&route.equals(SchoolPage.route(engine.getUrl())))handoffResult(answer,token,true,route);
  });
 }
 private boolean isLoginPage(String url){return "cas".equals(SchoolPage.route(url));}
 public JSONObject snapshot(){JSONObject j=new JSONObject();try{j.put("status",state.status);j.put("message",state.message);j.put("needsLogin",state.needsLogin);j.put("account",account());j.put("remembered",RememberedLogin.remembered(activity,account()));j.put("canResume",RememberedLogin.usable(activity,account()));}catch(Exception ignored){}return j;}
 private String account(){
  String name=RememberedLogin.active(activity);
  return name.isEmpty()?Reminders.object(activity,"schedule").optString("account"):name;
 }
 public void autoRefresh(){
  if(destroyed||state.active||state.needsLogin)return;
  if(!hasAccount()){
   if(!prefs.getBoolean("firstLoginOffered",false)&&prefs.getString("loginAccount","").length()==0)requestLogin("登录后自动同步课表、成绩和考试安排");
   return;
  }
  long now=System.currentTimeMillis(),cached=SyncPolicy.cached(Reminders.object(activity,"schedule").optLong("synced"),Reminders.object(activity,"grades").optLong("synced"));
  if(!SyncPolicy.due(Reminders.options(activity).optInt("syncDays",7),now,prefs.getLong("lastSchoolSync",0),prefs.getLong("lastAutoAttempt",0),cached))return;
  prefs.edit().putLong("lastAutoAttempt",now).apply();examsOnly=false;automatic=true;pendingAccount=null;pendingPassword=null;expectedAccount=account();manuallyRequested=false;begin(false);
 }
 // Unload school scripts when idle; cookies remain available for the next scheduled refresh.
 private void portalWide(boolean wide){
  android.view.ViewGroup.LayoutParams params=engine.getLayoutParams();
  if(params==null)return;
  int desired=wide?Math.round(1280*activity.getResources().getDisplayMetrics().density):-1;
  if(params.width!=desired){params.width=desired;engine.setLayoutParams(params);}
 }
 private void park(){portalWide(false);engine.stopLoading();engine.loadUrl("about:blank");}
 public void requestLogin(String message){offerLogin(message,false);}
 public void requestExamLogin(String message){offerLogin(message,true);}
 private void offerLogin(String message,boolean onlyExams){prefs.edit().putBoolean("firstLoginOffered",true).apply();cancel();examsOnly=onlyExams;automatic=false;state.requireLogin(message);listener.changed();listener.loginRequired(message);}
 public void retryLogin(){
  if(!RememberedLogin.usable(activity,account())){
   offerLogin("请重新登录智慧安大",examsOnly);return;
  }
  refreshFor(examsOnly);
 }
 public void refreshExams(){refreshFor(true);}
 public void refresh(){refreshFor(false);}
 private void refreshFor(boolean onlyExams){
  if(state.active||destroyed)return;
  examsOnly=onlyExams;automatic=false;manuallyRequested=true;pendingAccount=null;pendingPassword=null;
  expectedAccount=account();if(expectedAccount.isEmpty())expectedAccount=null;
  begin(false);
 }
 public void login(String account,String password,boolean remember){
  cancel();automatic=false;manuallyRequested=true;pendingAccount=account;pendingPassword=password;expectedAccount=account;
  manualInput=true;rememberAfterLogin=remember?password:null;continuationSecret=password;
  begin(true);
 }
 private void rejectedLogin(){
  if(savedAttempt!=null)savedAttempt.rejected();
  needLogin("学校提示账号或密码有误，请重新输入");
 }
 private void clearSecrets(){
  pendingAccount=null;pendingPassword=null;rememberAfterLogin=null;continuationSecret=null;manualInput=false;savedAttempt=null;unlocking=false;
 }
 private boolean useRemembered(){
  if(checkedSaved||manualInput||expectedAccount==null)return false;
  checkedSaved=true;savedAttempt=RememberedLogin.begin(activity,expectedAccount,RememberedLogin.ACADEMIC,manuallyRequested);
  if(savedAttempt==null)return false;
  final RememberedLogin.Ticket ticket=savedAttempt;
  unlocking=true;state.message="正在恢复智慧安大登录…";listener.changed();
  ticket.unlock(password->{
   if(destroyed||!state.active||ticket!=savedAttempt)return;
   unlocking=false;
   if(password==null){ticket.rejected();needLogin("请重新登录以恢复记住我");return;}
   pendingAccount=ticket.account;pendingPassword=password;continuationSecret=password;
  });
  return true;
 }
 private void begin(boolean fresh){triedPortalSSO=false;final String entry=!fresh&&examsOnly&&expectedAccount!=null&&expectedAccount.equalsIgnoreCase(Reminders.object(activity,"schedule").optString("account"))&&Reminders.object(activity,"schedule").optString("studentKey").matches("[0-9]+")?"/student/for-std/exam-arrange":"/student/for-std/course-table";deviceRequestSeen=false;domChecks=0;navigations=0;lastPage="";lastKind="none";lastDevice="none";academic.reset();role.reset();landing.reset();cas.reset();checkedSaved=false;dismissDevice();deviceConfirmed=false;submitted=false;submitting=false;dispatched=false;loginReadyAt=0;attempts=0;final long operation=state.begin();if(entry.endsWith("exam-arrange"))state.exams();generation++;pulse.cancel();operationStarted=SystemClock.elapsedRealtime();operationEnded=0;engine.stopLoading();listener.changed();startHeartbeat();if(fresh)CookieManager.getInstance().removeAllCookies(new ValueCallback<Boolean>(){public void onReceiveValue(Boolean value){if(!destroyed&&state.current(operation))engine.loadUrl(base()+entry);}});else engine.loadUrl(base()+entry);}
 private void needLogin(String text){endClock();dismissDevice();clearSecrets();expectedAccount=null;String message=automatic?"本次自动更新需要重新登录，已保留本地内容，可稍后手动更新":text;state.requireLogin(message);generation++;pulse.cancel();park();listener.changed();if(!automatic)listener.loginRequired(text);}
 private void fail(String message){if(destroyed)return;endClock();dismissDevice();clearSecrets();expectedAccount=null;state.fail(message);generation++;pulse.cancel();park();listener.changed();}
 public void cancel(){endClock();dismissDevice();submitting=false;state.cancel();clearSecrets();expectedAccount=null;generation++;pulse.cancel();park();}
 private void again(final int token){/* The native heartbeat owns the next check. */}
 private void continueFromLanding(String kind){
  if(!landing.continueOnce(state.phase,kind)){landingFailure();return;}
  reopenAcademicRead();
 }
 private void reopenAcademicRead(){
  openAcademicPage(readBase()+(state.phase==3?"/student/for-std/exam-arrange":state.phase==2?"/student/for-std/grade/sheet":"/student/for-std/course-table"));
 }
 private void openAcademicPage(String url){
  landing.progressed();generation++;pulse.cancel();academicMessage("正在返回教务页面…");engine.loadUrl(url);
 }
 private void portalPoll(final int token,final String url,final boolean unclassified,final String kind){
  final int mask=landing.portalMask(); final boolean settled=landing.portalSettled(SystemClock.elapsedRealtime());
  engine.evaluateJavascript(portalScript+"("+mask+",'',"+settled+","+state.phase+")",raw->{
   if(destroyed||!state.active||generation!=token||!samePage(url,engine.getUrl())||mask!=landing.portalMask())return;
   try{
    JSONObject r=new JSONObject(raw);String status=r.optString("result"),step=r.optString("step");
    if("portal-login-shell".equals(status)&&"portal".equals(SchoolPage.route(url))){if(!triedPortalSSO){triedPortalSSO=true;openAcademicPage("https://jw.ahu.edu.cn/student/sso/login");}else landingFailure();return;}
    if(unclassified&&"outside".equals(status)){
     if("home".equals(kind)||"portal".equals(kind))continueFromLanding(kind);
     else if(landing.retryRead(url,state.phase,submitted&&dispatched,SystemClock.elapsedRealtime()))reopenAcademicRead();
     return;
    }
    landing.portalShape(r.optInt("labels"),r.optInt("controls"),r.optInt("fields"));landing.portalResult(status);landing.launchResult(r.optString("launch"),r.optString("popup"));
    landing.sketch(r.optString("shape"));
    if(landing.stalledUnknownPopup(status,r.optString("popup"),r.optString("launch"),SystemClock.elapsedRealtime())){fail("未识别门户返回的教务入口（L14），已有数据已保留");return;}
    landing.viewport(r.optInt("width"),r.optInt("hints"));
    if(landing.widenIfStalled(status,SystemClock.elapsedRealtime())){portalWide(true);return;}
    if(!"ready".equals(status)||!landing.markPortal(step,SystemClock.elapsedRealtime()))return;
    landing.progressed();landing.waiting("portal","page",SystemClock.elapsedRealtime());
    academicMessage("正在打开门户中的教务系统…");
    engine.evaluateJavascript(portalScript+"("+mask+","+JSONObject.quote(step)+","+settled+","+state.phase+")",answer->{
     if(destroyed||!state.active||generation!=token||!samePage(url,engine.getUrl()))return;
     try{JSONObject a=new JSONObject(answer);String outcome=a.optString("result");landing.portalResult(outcome);landing.launchResult(a.optString("launch"),a.optString("popup"));landing.sketch(a.optString("shape"));
      if(!"started".equals(outcome)&&outcome.matches("ready|ambiguous|settling|verification|embedded|no-entry|outside"))landing.notDispatched(step);}catch(Exception ignored){landing.portalResult("invalid");}
    });
   }catch(Exception ignored){landing.portalResult("invalid");}
  });
 }
 private boolean stopOrStartCasContinuation(String url,int token,JSONObject data){
  if(!isLoginPage(url)||!submitted||submitting||unlocking)return false;
  if(data.optBoolean("rejected",false)||"rejected".equals(data.optString("device"))){rejectedLogin();return true;}
  CasContinuation.Decision next=cas.next(url,dispatched,Math.max(academic.clicks(),triedPortalSSO?1:0),token,data.optBoolean("clicked",false),continuationSecret!=null&&expectedAccount!=null&&!expectedAccount.isEmpty());
  if(next==CasContinuation.Decision.WAIT)return false;
  if(next==CasContinuation.Decision.STOP){
   if("sign-in-needed".equals(cas.outcome()))needLogin("学校需要再次登录才能进入教务（L15）");
   else fail("学校未能完成二次认证（L15），已有数据已保留");
   return true;
  }
  if(savedAttempt!=null&&!savedAttempt.current()){needLogin("请重新登录智慧安大");return true;}
  pendingAccount=expectedAccount;pendingPassword=continuationSecret;continuationSecret=null;
  submitted=false;dispatched=false;deviceConfirmed=false;submittedAt=0;loginReadyAt=0;
  academicMessage("正在完成第二步学校认证…");
  return false;
 }
 private void poll(final int token){if(destroyed||!state.active||token!=generation||deviceDialog!=null||!trusted(engine.getUrl()))return;
 final long ticket=pulse.acquire(SystemClock.elapsedRealtime());if(ticket==0)return;
 final String capturedUrl=engine.getUrl(),route=SchoolPage.route(capturedUrl);final boolean handoff=route.matches("academic-login|academic-entry");
 // This is a school-controlled redirect endpoint, not a credential form or a data page.
 if("student-sso".equals(route)){pulse.finish(ticket);lastKind=route;landing.waiting(route,"loading",SystemClock.elapsedRealtime());return;}
 engine.evaluateJavascript(handoff?handoffScript(route,capturedUrl,false):"exams".equals(route)?examExtract:extract,new ValueCallback<String>(){public void onReceiveValue(String raw){if(!pulse.finish(ticket)||destroyed||!state.active||token!=generation)return;try{String url=engine.getUrl();if(!route.equals(SchoolPage.route(url)))return;if(url!=null)lastPage=url;landing.record(url);navigationStage(route);
  if(handoff){landing.progressed();if(raw!=null&&!"null".equals(raw))domChecks++;handoffResult(raw,token,false,route);return;}
  if(raw==null||"null".equals(raw))return;JSONObject data=new JSONObject(raw);String kind=data.optString("kind");domChecks++;lastKind=kind.matches("login|device-confirm|schedule|grades|exams|home|portal|academic-link|error|waiting")?kind:"unknown";String observedDevice=data.optString("device");lastDevice=observedDevice.matches("checking|accepted|confirmation|rejected|network-error|binding-failed|unknown|invalid-response")?observedDevice:"none";
  boolean unclassified="school".equals(route)&&SchoolPage.diagnosticRoute(url).matches("(wvpn|one):other-page")&&
    (kind.matches("home|portal")||("waiting".equals(kind)&&"page".equals(data.optString("shape"))));
  if(("portal".equals(route)||unclassified)&&kind.matches("waiting|home|portal|login")){
   landing.waiting(route,data.optString("shape","page"),SystemClock.elapsedRealtime());
   portalPoll(token,url,unclassified,kind);return;
  }
  if("waiting".equals(kind)){
   long now=SystemClock.elapsedRealtime();String shape=data.optString("shape");landing.waiting(route,shape,now);
   if("student-root".equals(route)&&"page".equals(shape)&&landing.portalSettled(now)&&landing.continueOnce(state.phase,"student-root-read")){reopenAcademicRead();return;}
   if(landing.retryRead(url,state.phase,submitted&&dispatched,now))reopenAcademicRead();
   return;
  }
  landing.progressed();
  if("device-confirm".equals(kind)){
   String device=data.optString("device");
   if("network-error".equals(device)||"binding-failed".equals(device)||"invalid-response".equals(device)){needLogin("学校设备验证失败（L08），请稍后重试");return;}
   if(deviceConfirmed){if(SystemClock.elapsedRealtime()-submittedAt>45000){needLogin("学校设备确认响应超时（L08），请稍后重试");return;}again(token);return;}
   confirmDevice(token);return;
  }
  if("login".equals(kind)){
   if(data.optBoolean("challenge",false)){needLogin("学校当前要求额外验证，本版暂不支持该验证，请稍后再试");return;}
   if(unlocking)return;
   if(stopOrStartCasContinuation(url,token,data))return;
   if(pendingPassword!=null){
    if(submitting)return;
    if(savedAttempt!=null&&!savedAttempt.current()){needLogin("请重新登录智慧安大");return;}
    final String page=engine.getUrl();
    if(!isLoginPage(page)){needLogin("学校登录表单暂不兼容（L03），请稍后重试");return;}
    long now=SystemClock.elapsedRealtime();if(loginReadyAt==0)loginReadyAt=now;
    if(now-loginReadyAt>30000){needLogin("学校登录组件未加载完成（L01），请稍后重试");return;}
    submitting=true;state.message="正在准备学校安全登录…";listener.changed();
    final String script="(()=>{if(location.href!=="+JSONObject.quote(page)+")return {kind:'waiting'};return "+submitScript+"("+JSONObject.quote(pendingAccount)+","+JSONObject.quote(pendingPassword)+");})()";
    engine.evaluateJavascript(script,new ValueCallback<String>(){public void onReceiveValue(String answer){
     if(!state.active||destroyed||token!=generation)return;submitting=false;
     try{JSONObject result=new JSONObject(answer);String resultKind=result.optString("kind");
      if("waiting".equals(resultKind)){again(token);return;}
      pendingPassword=null;pendingAccount=null;
      if("script-error".equals(resultKind)){needLogin("学校登录脚本未能执行（L02），请稍后重试");return;}
      if(!"clicked".equals(resultKind)){needLogin("学校登录表单暂不兼容（L03），请稍后重试");return;}
      submitted=true;dispatched=result.optBoolean("dispatched");submittedAt=SystemClock.elapsedRealtime();
      state.message=dispatched?"已提交，正在等待学校验证…":"学校正在验证账号与设备…";listener.changed();again(token);
     }catch(Exception e){needLogin("无法读取学校登录状态（L04），请重新登录");}
    }});return;
   }
   if(submitted){
    if(data.optBoolean("rejected",false)||"rejected".equals(data.optString("device"))){rejectedLogin();return;}
    String device=data.optString("device");
    if("network-error".equals(device)||"invalid-response".equals(device)||"binding-failed".equals(device)||"unknown".equals(device)){needLogin("学校设备检查未通过（L09），请稍后重试");return;}
    if(!dispatched&&data.optBoolean("dispatched",false)){dispatched=true;submittedAt=SystemClock.elapsedRealtime();state.message="已提交，正在等待学校验证…";listener.changed();}
    long elapsed=SystemClock.elapsedRealtime()-submittedAt;
    if(!dispatched&&elapsed>=("checking".equals(device)?45000:15000)){needLogin("checking".equals(device)?"学校设备检查响应超时（L09），请稍后重试":"confirmation".equals(device)?"学校设备确认未能显示（L08），请稍后重试":"学校页面没有完成登录提交（L05），请稍后重试");return;}
    if(elapsed<60000){again(token);return;}
    needLogin("学校登录响应超时（L06），请稍后重试");return;
   }
   if(useRemembered())return;
   needLogin(hasAccount()?"登录已失效，请重新登录":"请登录智慧安大账号");return;
  }
  if("home".equals(kind)||"portal".equals(kind)){continueFromLanding(kind);return;}
  if("error".equals(kind)){fail(data.optString("message","无法读取当前课表"));return;}
  if("schedule".equals(kind)){
   if(expectedAccount!=null&&!expectedAccount.equalsIgnoreCase(data.optString("account"))){needLogin("学校返回的账号不一致，请重新登录");return;}
   final String confirmed=data.optString("account");
   if(!confirmed.isEmpty()){
    String previous=RememberedLogin.active(activity);
    boolean rememberedChanged=RememberedLogin.remembered(activity,previous)&&!previous.equalsIgnoreCase(confirmed);
    if(rememberedChanged)RememberedLogin.forget(activity);
    prefs.edit().putString("loginAccount",manualInput&&expectedAccount!=null?expectedAccount:confirmed).apply();
    if(manualInput&&submitted){
     if(rememberAfterLogin!=null){
      if(RememberedLogin.save(activity,expectedAccount,rememberAfterLogin))rememberedChanged=true;else listener.rememberFailed();
     }else if(RememberedLogin.remembered(activity,expectedAccount)){RememberedLogin.forget(activity);rememberedChanged=true;}
    }else if(manualInput&&rememberAfterLogin!=null&&!RememberedLogin.usable(activity,confirmed))listener.rememberFailed();
    if(rememberedChanged)listener.rememberChanged();
   }
   clearSecrets();
   JSONObject old=Reminders.object(activity,"schedule");if(!old.optString("account").equals(data.optString("account"))){plan.invalidate();prefs.edit().remove("grades").remove("exams").remove("studyPlan").remove("localStudyPlan").apply();}data.put("synced",System.currentTimeMillis());prefs.edit().putString("schedule",data.toString()).apply();if(!examsOnly&&SchoolPage.academicDestination(engine.getUrl(),false)&&"timetable".equals(SchoolPage.route(engine.getUrl())))plan.start(readBase(),data,engine.getSettings().getUserAgentString());if(examsOnly)state.exams();else state.grades();listener.changed();listener.authenticated();engine.loadUrl(readBase()+(examsOnly?"/student/for-std/exam-arrange":"/student/for-std/grade/sheet"));return;
  }
  if("grades".equals(kind)){
   JSONObject schedule=Reminders.object(activity,"schedule");String key=schedule.optString("studentKey");String path=Uri.parse(engine.getUrl()).getPath();if(!key.matches("[0-9]+")||path==null||!path.endsWith("/semester-index/"+key)){fail("成绩身份未能确认，已保留原数据");return;}
   data.put("account",schedule.optString("account"));data.put("synced",System.currentTimeMillis());prefs.edit().putString("grades",data.toString()).apply();state.exams();listener.changed();engine.loadUrl(readBase()+"/student/for-std/exam-arrange");return;
  }
  if("exams".equals(kind)){
   JSONObject schedule=Reminders.object(activity,"schedule");String key=schedule.optString("studentKey");String path=Uri.parse(engine.getUrl()).getPath();if(!key.matches("[0-9]+")||path==null||!path.endsWith("/exam-arrange/info/"+key)){fail("考试身份未能确认，已有考试安排已保留");return;}
   JSONObject cache=ExamData.normalize(data,schedule.optString("account"),key,System.currentTimeMillis());String previousExams=prefs.getString("exams",null);long previousExamSync=prefs.getLong("lastExamSync",0),previousSchoolSync=prefs.getLong("lastSchoolSync",0);java.util.Set<String> previousDelivered=Reminders.delivered(activity);
   android.content.SharedPreferences.Editor edit=prefs.edit().putString("exams",cache.toString()).putStringSet("delivered",ExamData.reconcileDelivered(Reminders.object(activity,"exams"),cache,previousDelivered)).putLong("lastExamSync",System.currentTimeMillis());if(!examsOnly)edit.putLong("lastSchoolSync",System.currentTimeMillis());if(!edit.commit()){android.content.SharedPreferences.Editor undo=prefs.edit().putStringSet("delivered",previousDelivered).putLong("lastExamSync",previousExamSync).putLong("lastSchoolSync",previousSchoolSync);if(previousExams==null)undo.remove("exams");else undo.putString("exams",previousExams);undo.apply();fail("考试安排保存失败，已有内容已保留");return;}
   clearSecrets();expectedAccount=null;endClock();state.finish();if(examsOnly)state.message="考试安排已更新并加入日程";generation++;pulse.cancel();park();listener.changed();listener.complete();return;
  }
  again(token);
 }catch(Exception e){fail("暂时无法解析学校数据，已有内容已保留");}}});}
 private void dismissDevice(){if(deviceDialog!=null){deviceDialog.dismiss();deviceDialog=null;}}
 private void confirmDevice(final int token){
  if(deviceDialog!=null||destroyed||!state.active||token!=generation)return;
  if(automatic){needLogin("学校需要确认本次设备登录");return;}
  devicePromptAt=SystemClock.elapsedRealtime();state.message="学校需要确认本次设备登录";listener.changed();
  deviceDialog=new android.app.AlertDialog.Builder(activity,UiText.dark(activity)?android.app.AlertDialog.THEME_DEVICE_DEFAULT_DARK:android.app.AlertDialog.THEME_DEVICE_DEFAULT_LIGHT)
   .setTitle(UiText.text(activity,"确认本次学校登录"))
   .setMessage(UiText.text(activity,"学校要求确认是否信任当前设备。继续后将由学校验证此次登录；应用不会勾选“绑定此设备”选项。"))
   .setPositiveButton(UiText.text(activity,"继续登录"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int which){
    deviceDialog=null;if(destroyed||!state.active||token!=generation)return;
    deviceConfirmed=true;operationStarted+=SystemClock.elapsedRealtime()-devicePromptAt;submittedAt=SystemClock.elapsedRealtime();state.message="正在完成学校设备验证…";listener.changed();
    engine.evaluateJavascript(confirmScript,new ValueCallback<String>(){public void onReceiveValue(String answer){
     if(destroyed||!state.active||token!=generation)return;
     try{if(!"confirmed".equals(new JSONObject(answer).optString("kind"))){needLogin("学校设备确认状态已变化（L08），请重新登录");return;}again(token);}
     catch(Exception e){needLogin("无法完成学校设备确认（L08），请重新登录");}
    }});
   }})
   .setNegativeButton(UiText.text(activity,"取消"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int which){if(!destroyed&&state.active&&token==generation)needLogin("已取消本次设备确认，可重新登录");}})
   .setOnCancelListener(new DialogInterface.OnCancelListener(){public void onCancel(DialogInterface dialog){if(!destroyed&&state.active&&token==generation)needLogin("已取消本次设备确认，可重新登录");}}).create();
  deviceDialog.setCanceledOnTouchOutside(false);deviceDialog.show();
 }
 public void destroy(){plan.close();dismissDevice();destroyed=true;pulse.cancel();clearSecrets();expectedAccount=null;handler.removeCallbacksAndMessages(null);engine.stopLoading();engine.destroy();}
}
