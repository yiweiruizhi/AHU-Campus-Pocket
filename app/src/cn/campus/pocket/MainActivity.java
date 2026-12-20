package cn.campus.pocket;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.provider.Settings;
import android.util.Base64;
import android.view.*;
import android.webkit.*;
import android.widget.Toast;import android.widget.FrameLayout;
import org.json.*;
import java.io.*;
import java.time.*;
import java.util.UUID;
public class MainActivity extends Activity {
 private WebView ui;private SchoolSync school;private DormPower dorm;private LoginPanel loginPanel;private FrameLayout root;private boolean started=false;private android.content.SharedPreferences prefs;private boolean loaded=false,foreground=false;
 private static java.lang.ref.WeakReference<MainActivity> visibleActivity=new java.lang.ref.WeakReference<>(null);
 static boolean powerBackgroundBlocked(){
  MainActivity a=visibleActivity.get();
  return a!=null&&(a.school!=null&&(a.school.state.active||a.loginPanel!=null&&a.loginPanel.showing())||a.dorm!=null&&a.dorm.interacting());
 }
 @Override public void onCreate(Bundle b){super.onCreate(b);visibleActivity=new java.lang.ref.WeakReference<>(this);prefs=Reminders.prefs(this);UiText.migrateLegacyAppearance(this);ScheduleData.migrateMarkers(this);root=new FrameLayout(this);setContentView(root);loginPanel=new LoginPanel(this,new LoginPanel.Listener(){public void submit(String account,String password,boolean campus,boolean remember,boolean power){if(power){dorm.enterPassword(account,password,remember);return;}try{JSONObject options=Reminders.options(MainActivity.this);options.put("network",campus?"campus":"vpn");prefs.edit().putString("localSettings",options.toString()).apply();}catch(Exception ignored){}school.login(account,password,remember);}public void cancel(){if(loginPanel.powerMode())dorm.cancelLogin();else school.cancel();sendState();}public void diagnostic(){android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);clipboard.setPrimaryClip(ClipData.newPlainText(UiText.text(MainActivity.this,"连接诊断"),UiText.text(MainActivity.this,school.diagnostic())));toast("连接诊断已复制，不含账号、密码或会话信息");}});school=new SchoolSync(this,root,new SchoolSync.Listener(){public void changed(){if(school.state.active)PowerDaily.stop();sendState();if(loginPanel.showing()&&!loginPanel.powerMode()){if(school.state.active)loginPanel.setStatus(school.state.message,true);else if("error".equals(school.state.status))loginPanel.setStatus(school.state.message,false);}}public void loginRequired(String message){
  String account=RememberedLogin.active(MainActivity.this);
  if(account.isEmpty())account=Reminders.object(MainActivity.this,"schedule").optString("account");
  loginPanel.show(account,message,"campus".equals(Reminders.options(MainActivity.this).optString("network")),false);
 }public void authenticated(){loginPanel.dismiss();reschedule();}
 public void rememberFailed(){MainActivity.this.rememberFailed();}
 public void rememberChanged(){if(dorm!=null)dorm.credentialsChanged();}public void complete(){loginPanel.dismiss();reschedule();sendState();if(dorm!=null&&foreground)dorm.resumed();toast(school.message());}});dorm=new DormPower(this,root,this::sendPowerState);ui=new WebView(this);ui.setBackgroundColor(Color.rgb(241,246,250));root.addView(ui,new FrameLayout.LayoutParams(-1,-1));WebSettings s=ui.getSettings();s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setDomStorageEnabled(false);ui.addJavascriptInterface(new LocalUI(),"Campus");ui.setWebChromeClient(new WebChromeClient(){@Override public boolean onJsConfirm(WebView v,String u,String message,final JsResult result){new AlertDialog.Builder(MainActivity.this,UiText.dark(MainActivity.this)?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT).setMessage(message).setPositiveButton(UiText.text(MainActivity.this,"确认"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){result.confirm();}}).setNegativeButton(UiText.text(MainActivity.this,"取消"),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){result.cancel();}}).setOnCancelListener(new DialogInterface.OnCancelListener(){public void onCancel(DialogInterface d){result.cancel();}}).show();return true;}});ui.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}@Override public void onPageFinished(WebView w,String u){loaded=true;sendState();if(!started){started=true;openWidgetTarget();school.autoRefresh();dorm.resumed();}}});ui.loadUrl("file:///android_asset/index.html");Reminders.channel(this);theme();}
 private void theme(){int color=UiText.background(this);if(ui!=null)ui.setBackgroundColor(color);getWindow().setStatusBarColor(color);getWindow().setNavigationBarColor(color);getWindow().getDecorView().setSystemUiVisibility(UiText.dark(this)?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
 private void sendState(){if(!loaded)return;try{JSONObject d=new JSONObject();d.put("schedule",Reminders.object(this,"schedule"));d.put("grades",Reminders.object(this,"grades"));d.put("studyPlan",school.plan.snapshot());JSONObject localPlan=Reminders.object(this,"localStudyPlan");if(StudyPlanSync.owner(localPlan,Reminders.object(this,"schedule")))d.put("localStudyPlan",localPlan);d.put("legacySettings",Reminders.object(this,"settings"));d.put("settings",Reminders.options(this));d.put("language",UiText.language(this));d.put("events",Reminders.events(this));d.put("exams",ScheduleData.schoolExams(this));d.put("overrides",ScheduleData.changes(this));d.put("name",prefs.getString("displayName",Reminders.object(this,"schedule").optString("name","同学")));d.put("notifications",Reminders.notificationsAllowed(this));d.put("exact",Reminders.exact(this));d.put("version","0.7.7");d.put("power",dorm.snapshot());d.put("online",school.snapshot());File a=new File(getFilesDir(),"avatar.jpg");if(a.isFile()){FileInputStream in=new FileInputStream(a);ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);in.close();d.put("avatar","data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP));}ui.evaluateJavascript("window.receiveState&&window.receiveState("+d.toString()+")",null);}catch(Exception e){toast("读取本机数据失败");}}
 private void sendPowerState(){if(loaded&&ui!=null&&!isDestroyed())ui.evaluateJavascript("window.powerStateReceived&&window.powerStateReceived("+dorm.snapshot()+")",null);}
 boolean powerMayRefresh(){return foreground&&school!=null&&!school.state.active&&loginPanel!=null&&!loginPanel.showing();}
 boolean openPowerLogin(String message){
  if(!powerMayRefresh()||RememberedLogin.active(this).isEmpty())return false;
  loginPanel.show(RememberedLogin.active(this),message,false,true);return true;
 }
 void openSchoolLogin(){if(!school.state.active&&!loginPanel.showing()&&!dorm.interacting())school.requestLogin("登录后自动同步课表、成绩和考试安排");}
 void powerLoginProgress(String message){if(loginPanel.showing()&&loginPanel.powerMode())loginPanel.setStatus(message,true);}
 void powerLoginFinished(String message,boolean ok){
  if(loginPanel.showing()&&loginPanel.powerMode()){if(ok)loginPanel.dismiss();else loginPanel.setStatus(message,false);}
  sendState();
 }
 void rememberFailed(){toast("已登录，未能保存记住我");}
 private void forgetRememberedLogin(){
  if(school.state.active||loginPanel.showing()||dorm.interacting())return;
  PowerDaily.stop();
  RememberedLogin.forget(this);
  dorm.credentialsChanged();
  sendState();toast("已取消记住我");
 }
 private void sendWidgetStatus(String result){if(loaded&&ui!=null&&!isDestroyed())ui.evaluateJavascript("window.widgetStatusReceived&&window.widgetStatusReceived("+WidgetSetup.status(this).toString()+","+JSONObject.quote(result)+")",null);}
 private void openWidgetTarget(){String target=getIntent().getStringExtra("openTab");if(loaded&&"power".equals(target)){ui.evaluateJavascript("window.openPowerNotification&&window.openPowerNotification()",null);getIntent().removeExtra("openTab");return;}if(loaded&&target!=null&&target.matches("today|calendar|settings")){ui.evaluateJavascript("window.openFromWidget&&window.openFromWidget("+JSONObject.quote(target)+","+JSONObject.quote(getIntent().getStringExtra("widgetDate")==null?"":getIntent().getStringExtra("widgetDate"))+")",null);getIntent().removeExtra("openTab");}}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);openWidgetTarget();}
 private void clearOccurrenceMarkers(String id,String date){java.util.Set<String> sent=Reminders.delivered(this);java.util.Iterator<String> it=sent.iterator();String changed="adjust-"+OccurrenceRules.key(id,date)+"@";while(it.hasNext()){String key=it.next();if(key.equals(id+"@"+date)||key.startsWith(changed))it.remove();}prefs.edit().putStringSet("delivered",sent).apply();}
 private void toast(String t){Toast.makeText(this,UiText.text(this,t),Toast.LENGTH_LONG).show();}
 private void reschedule(){new Thread(new Runnable(){public void run(){Reminders.schedule(MainActivity.this);CourseWidget.refresh(MainActivity.this);}}).start();}
 private JSONObject validateEvent(String text)throws Exception{if(text.length()>12000)throw new Exception();JSONObject e=new JSONObject(text);String title=e.getString("title").trim();if(title.length()==0||title.length()>80||!e.optString("type").matches("course|exam|event"))throw new Exception();LocalDate date=LocalDate.parse(e.getString("date"));LocalTime from=LocalTime.parse(e.getString("start")),to=LocalTime.parse(e.getString("end"));if(!to.isAfter(from))throw new Exception();String repeat=e.optString("repeat","once");if(!repeat.matches("once|weekly"))throw new Exception();LocalDate until=LocalDate.parse(e.optString("until",date.toString()));if("weekly".equals(repeat)&&(until.isBefore(date)||until.isAfter(date.plusYears(5))))throw new Exception();int lead=e.optInt("lead",-2);if(lead< -2||lead>1440||e.optString("place").length()>200||e.optString("note").length()>1000)throw new Exception();String id=e.optString("id");if(!id.matches("[a-zA-Z0-9-]{1,70}"))id=UUID.randomUUID().toString();e.put("id",id);e.put("title",title);e.put("date",date.toString());e.put("start",from.toString());e.put("end",to.toString());return e;}
 public class LocalUI {
  @JavascriptInterface public void powerBind(){runOnUiThread(()->dorm.bind());}
  @JavascriptInterface public void powerUnbind(){runOnUiThread(()->dorm.unbind());}
  @JavascriptInterface public void powerRefresh(){runOnUiThread(()->dorm.refresh(true));}
  @JavascriptInterface public void powerEnter(){runOnUiThread(()->{sendPowerState();if(powerMayRefresh())dorm.refresh(false);});}
  @JavascriptInterface public void powerConfigureAuto(){runOnUiThread(()->dorm.configureAuto());}
  @JavascriptInterface public void powerDisableAuto(){runOnUiThread(()->dorm.disableAuto());}
  @JavascriptInterface public void powerLogin(){runOnUiThread(()->dorm.loginOnly());}
  @JavascriptInterface public void powerPermission(){runOnUiThread(()->dorm.requestPermission());}
  @JavascriptInterface public void powerThresholds(String general,String ac){runOnUiThread(()->dorm.thresholds(general,ac));}
 
  @JavascriptInterface public void saveStudyTable(final String account,final String key,final String table,final String required){runOnUiThread(()->{try{
   JSONObject schedule=Reminders.object(MainActivity.this,"schedule");JSONObject value=new JSONObject().put("account",account).put("studentKey",key);
   if(!StudyPlanSync.owner(value,schedule)||table.length()>180000||table.trim().isEmpty()||!required.matches("[0-9]{1,3}(?:\\.[0-9]{1,2})?")||Double.parseDouble(required)<=0)throw new Exception();
   value.put("table",table).put("required",Double.parseDouble(required)).put("synced",System.currentTimeMillis());
   if(!prefs.edit().putString("localStudyPlan",value.toString()).commit())throw new Exception();
   ui.evaluateJavascript("window.finishPlanImport()",null);sendState();
  }catch(Exception e){toast("未能保存培养方案");}});}
  @JavascriptInterface public void refreshSchool(){runOnUiThread(new Runnable(){public void run(){if(!loginPanel.showing()&&!dorm.interacting())school.refresh();}});}
  @JavascriptInterface public void refreshExams(){runOnUiThread(new Runnable(){public void run(){if(!loginPanel.showing()&&!dorm.interacting())school.refreshExams();}});}
  @JavascriptInterface public void schoolLogin(){runOnUiThread(()->openSchoolLogin());}
  @JavascriptInterface public void retrySchoolLogin(){runOnUiThread(()->{if(!loginPanel.showing()&&!dorm.interacting())school.retryLogin();});}
  @JavascriptInterface public void forgetSchoolLogin(){runOnUiThread(()->forgetRememberedLogin());}
  @JavascriptInterface public void cancelSync(){runOnUiThread(new Runnable(){public void run(){school.cancel();sendState();}});}

  @JavascriptInterface public void widgetStatus(){runOnUiThread(new Runnable(){public void run(){sendWidgetStatus("");}});}
  @JavascriptInterface public void addWidget(){runOnUiThread(new Runnable(){public void run(){sendWidgetStatus(WidgetSetup.request(MainActivity.this));}});}
  @JavascriptInterface public void repairWidget(){new Thread(new Runnable(){public void run(){prefs.edit().putBoolean("widgetSafeMode",true).apply();try{CourseWidget.refresh(MainActivity.this);}catch(Exception ignored){}runOnUiThread(new Runnable(){public void run(){sendWidgetStatus("repaired");}});}},"campus-widget-repair").start();}
  @JavascriptInterface public void widgetHome(){runOnUiThread(new Runnable(){public void run(){try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){toast("请按手机的主页键，长按桌面空白处添加小组件");}}});}
  @JavascriptInterface public void widgetDiagnostic(){runOnUiThread(new Runnable(){public void run(){android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);clipboard.setPrimaryClip(ClipData.newPlainText("Widget",WidgetSetup.diagnostic(MainActivity.this)));toast("小组件诊断已复制，不含账号、密码或课表内容");}});}
  @JavascriptInterface public void saveOccurrenceChange(final String text){runOnUiThread(new Runnable(){public void run(){try{
   if(text.length()>5000)throw new Exception();JSONObject input=new JSONObject(text);String id=input.getString("sourceId"),date=input.getString("sourceDate"),action=input.getString("action");LocalDate sourceDate=LocalDate.parse(date);if(!action.matches("cancel|move")||id.length()>100)throw new Exception();
   Planner.Event original=null;for(Planner.Event e:ScheduleData.base(MainActivity.this,sourceDate,1))if(id.equals(e.id)){original=e;break;}if(original==null)throw new Exception();
   String key=OccurrenceRules.key(id,date);JSONObject row=new JSONObject();row.put("key",key);row.put("sourceId",id);row.put("sourceDate",date);row.put("action",action);row.put("title",original.title);row.put("type",original.type);int lead=-2;if(!id.startsWith("imported-")){JSONArray events=Reminders.events(MainActivity.this);for(int i=0;i<events.length();i++){JSONObject e=events.optJSONObject(i);if(e!=null&&id.equals(e.optString("id")))lead=e.optInt("lead",-2);}}row.put("lead",lead);String account=id.startsWith("imported-")?Reminders.object(MainActivity.this,"schedule").optString("account"):"";row.put("account",account);
   if("move".equals(action)){LocalDate target=LocalDate.parse(input.getString("date"));LocalTime start=LocalTime.parse(input.getString("start")),end=LocalTime.parse(input.getString("end"));String place=input.optString("place");if(!end.isAfter(start)||place.length()>200||target.isBefore(sourceDate.minusYears(5))||target.isAfter(sourceDate.plusYears(5)))throw new Exception();row.put("date",target.toString());row.put("start",start.toString());row.put("end",end.toString());row.put("place",place);}
   JSONArray old=new JSONArray(prefs.getString("occurrenceChanges","[]")),next=new JSONArray();for(int i=0;i<old.length();i++){JSONObject e=old.getJSONObject(i);if(!(key.equals(e.optString("key"))&&account.equals(e.optString("account"))))next.put(e);}if(next.length()>=1000)throw new Exception();next.put(row);if(!prefs.edit().putString("occurrenceChanges",next.toString()).commit())throw new Exception();clearOccurrenceMarkers(id,date);reschedule();ui.evaluateJavascript("window.closeEditor&&window.closeEditor()",null);sendState();toast("本次安排已更新");
  }catch(Exception e){toast("未能保存调整，请核对作息、日期与时间");}}});}
  @JavascriptInterface public void restoreOccurrence(final String key){runOnUiThread(new Runnable(){public void run(){try{JSONArray old=new JSONArray(prefs.getString("occurrenceChanges","[]")),next=new JSONArray();String account=Reminders.object(MainActivity.this,"schedule").optString("account");for(int i=0;i<old.length();i++){JSONObject e=old.getJSONObject(i);if(key.equals(e.optString("key"))&&(e.optString("account").isEmpty()||account.equals(e.optString("account"))))clearOccurrenceMarkers(e.optString("sourceId"),e.optString("sourceDate"));else next.put(e);}if(!prefs.edit().putString("occurrenceChanges",next.toString()).commit())throw new Exception();reschedule();ui.evaluateJavascript("window.closeEditor&&window.closeEditor()",null);sendState();toast("已恢复原安排");}catch(Exception e){toast("未能保存调整，请核对作息、日期与时间");}}});}
  @JavascriptInterface public void ready(){runOnUiThread(new Runnable(){public void run(){sendState();}});}
  @JavascriptInterface public void saveEvent(final String text){runOnUiThread(new Runnable(){public void run(){try{JSONObject e=validateEvent(text);JSONArray old=Reminders.events(MainActivity.this),next=new JSONArray();for(int i=0;i<old.length();i++)if(!e.getString("id").equals(old.getJSONObject(i).optString("id")))next.put(old.get(i));if(next.length()>=1000){toast("日程数量已达上限");return;}next.put(e);prefs.edit().putString("events",next.toString()).apply();java.util.Set<String> sent=Reminders.delivered(MainActivity.this);java.util.Iterator<String> it=sent.iterator();while(it.hasNext())if(it.next().startsWith(e.getString("id")+"@"))it.remove();prefs.edit().putStringSet("delivered",sent).apply();reschedule();ui.evaluateJavascript("window.closeEditor&&window.closeEditor()",null);sendState();toast("已保存");}catch(Exception ex){toast("请检查标题、日期、时间及重复结束日期");}}});}
  @JavascriptInterface public void deleteEvent(final String id){runOnUiThread(new Runnable(){public void run(){try{JSONArray old=Reminders.events(MainActivity.this),next=new JSONArray();for(int i=0;i<old.length();i++)if(!id.equals(old.getJSONObject(i).optString("id")))next.put(old.get(i));JSONArray changes=new JSONArray(prefs.getString("occurrenceChanges","[]")),keep=new JSONArray();for(int j=0;j<changes.length();j++){JSONObject change=changes.getJSONObject(j);if(!id.equals(change.optString("sourceId")))keep.put(change);}prefs.edit().putString("events",next.toString()).putString("occurrenceChanges",keep.toString()).apply();reschedule();ui.evaluateJavascript("window.closeEditor&&window.closeEditor()",null);sendState();toast("已删除");}catch(Exception ex){toast("删除失败");}}});}
  // Store only reminder preferences: an unfinished clock/name/theme draft cannot block this switch.
  @JavascriptInterface public void saveReminderSettings(final boolean enabled,final int lead,final long request){runOnUiThread(new Runnable(){public void run(){
   boolean saved=false;String previous=prefs.getString("localSettings","{}");
   try{
    if(lead<0||lead>1440)throw new IllegalArgumentException();
    JSONObject options=Reminders.options(MainActivity.this);options.put("notify",enabled);options.put("lead",lead);
    saved=prefs.edit().putString("localSettings",options.toString()).commit();
    if(!saved)prefs.edit().putString("localSettings",previous).apply();
   }catch(Exception ignored){}
   if(saved){Reminders.channel(MainActivity.this);reschedule();}else toast("提醒设置保存失败，请重试");
   JSONObject actual=Reminders.options(MainActivity.this);
   if(loaded&&ui!=null&&!isDestroyed())ui.evaluateJavascript("window.reminderSettingsSaved&&window.reminderSettingsSaved("+request+","+saved+","+actual.optBoolean("notify",false)+","+actual.optInt("lead",10)+")",null);
  }});}
  @JavascriptInterface public void saveInterfaceLanguage(final String value,final long request){runOnUiThread(()->{
   String previous=UiText.language(MainActivity.this);
   boolean saved=false;
   if("zh-CN".equals(value)||"en".equals(value)){
    saved=prefs.edit().putString("uiLanguage",value).commit();
    if(!saved)prefs.edit().putString("uiLanguage",previous).apply();
   }
   if(saved){
    Reminders.channel(MainActivity.this);
    new Thread(()->CourseWidget.refresh(MainActivity.this),"campus-widget-language").start();
   }
   if(loaded&&ui!=null&&!isDestroyed())ui.evaluateJavascript(
    "window.interfaceLanguageSaved&&window.interfaceLanguageSaved("+request+","+JSONObject.quote(UiText.language(MainActivity.this))+","+saved+")",null);
  });}
  @JavascriptInterface public void saveSettings(final String text,final String name){runOnUiThread(new Runnable(){public void run(){try{JSONObject v=new JSONObject(text);if(!UiText.validTheme(v.optString("theme","blue"))||v.optInt("lead",10)<0||v.optInt("lead",10)>1440||name.length()>32)throw new Exception();int syncDays=v.optInt("syncDays",7);if(syncDays!=0&&syncDays!=7&&syncDays!=14)throw new Exception();v.put("syncDays",syncDays);if(v.has("schoolTimes")){JSONArray times=v.getJSONArray("schoolTimes");if(times.length()!=13)throw new Exception();LocalTime previous=null;for(int i=0;i<13;i++){JSONArray pair=times.getJSONArray(i);LocalTime begin=LocalTime.parse(pair.getString(0)),end=LocalTime.parse(pair.getString(1));if(!end.isAfter(begin)||previous!=null&&begin.isBefore(previous))throw new Exception();previous=end;}JSONObject old=Reminders.object(MainActivity.this,"settings");old.put("times",times);old.put("timeConfirmed",v.optBoolean("schoolTimeConfirmed"));prefs.edit().putString("settings",old.toString()).apply();v.remove("schoolTimes");v.remove("schoolTimeConfirmed");}prefs.edit().putString("localSettings",v.toString()).putString("displayName",name.trim().length()>0?name.trim():"同学").apply();theme();Reminders.channel(MainActivity.this);reschedule();sendState();toast("设置已保存");}catch(Exception e){toast("请检查设置");}}});}
  @JavascriptInterface public void avatar(){runOnUiThread(new Runnable(){public void run(){try{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.setType("image/*");pick.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(pick,42);}catch(Exception e){toast("未找到系统图片选择器");}}});}
  @JavascriptInterface public void notificationPermission(){runOnUiThread(new Runnable(){public void run(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},43);else{try{startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(Exception e){toast("请在系统设置中开启本应用通知");}}}});}
  @JavascriptInterface public void testReminder(){runOnUiThread(new Runnable(){public void run(){if(!Reminders.notificationsAllowed(MainActivity.this)){toast("请先允许通知权限");return;}Reminders.channel(MainActivity.this);Notification n=new Notification.Builder(MainActivity.this,Reminders.CHANNEL).setSmallIcon(getResources().getIdentifier("notification_icon","drawable",getPackageName())).setContentTitle(UiText.text(MainActivity.this,"安大课间 · 提醒已就绪")).setContentText(UiText.text(MainActivity.this,"课程与考试会按你设置的时间提醒。")).setAutoCancel(true).build();((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(99,n);}});}
  @JavascriptInterface public void exactPermission(){runOnUiThread(new Runnable(){public void run(){try{if(Build.VERSION.SDK_INT>=31)startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));else toast("此系统无需额外授权");}catch(Exception e){toast("请在系统设置中允许闹钟与提醒");}}});}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=42||result!=RESULT_OK||data==null||data.getData()==null)return;final Uri uri=data.getData();new Thread(new Runnable(){public void run(){try{BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;InputStream in=getContentResolver().openInputStream(uri);BitmapFactory.decodeStream(in,null,bounds);in.close();if(bounds.outWidth<1||bounds.outHeight<1||bounds.outWidth>50000||bounds.outHeight>50000)throw new IOException();BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;while(Math.max(bounds.outWidth,bounds.outHeight)/opts.inSampleSize>1024)opts.inSampleSize*=2;in=getContentResolver().openInputStream(uri);Bitmap bitmap=BitmapFactory.decodeStream(in,null,opts);in.close();if(bitmap==null)throw new IOException();int orientation=1;try{InputStream exifIn=getContentResolver().openInputStream(uri);try{orientation=new ExifInterface(exifIn).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);}finally{exifIn.close();}}catch(Exception ignored){}Matrix m=new Matrix();if(orientation==3)m.postRotate(180);if(orientation==6)m.postRotate(90);if(orientation==8)m.postRotate(270);if(orientation==2)m.postScale(-1,1);if(orientation==4)m.postScale(1,-1);if(orientation==5){m.postRotate(90);m.postScale(-1,1);}if(orientation==7){m.postRotate(270);m.postScale(-1,1);}bitmap=Bitmap.createBitmap(bitmap,0,0,bitmap.getWidth(),bitmap.getHeight(),m,true);int size=Math.min(bitmap.getWidth(),bitmap.getHeight());bitmap=Bitmap.createBitmap(bitmap,(bitmap.getWidth()-size)/2,(bitmap.getHeight()-size)/2,size,size);Bitmap scaled=Bitmap.createScaledBitmap(bitmap,384,384,true);File temporary=new File(getFilesDir(),"avatar.tmp");FileOutputStream out=new FileOutputStream(temporary);scaled.compress(Bitmap.CompressFormat.JPEG,86,out);out.flush();out.getFD().sync();out.close();if(!temporary.renameTo(new File(getFilesDir(),"avatar.jpg")))throw new IOException();runOnUiThread(new Runnable(){public void run(){sendState();toast("头像已更新");}});}catch(Exception e){runOnUiThread(new Runnable(){public void run(){toast("无法读取此图片，请选择 JPG 或 PNG 图片");}});}}}).start();}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);sendState();reschedule();if(r==44&&dorm!=null)dorm.permissionChanged();}
 @Override protected void onResume(){super.onResume();foreground=true;if(ui!=null){sendState();sendWidgetStatus("");reschedule();if(loaded&&school!=null&&!loginPanel.showing()&&!dorm.interacting())school.autoRefresh();}if(dorm!=null)dorm.resumed();}
 @Override protected void onPause(){foreground=false;if(dorm!=null)dorm.paused();super.onPause();}
 @Override public void onBackPressed(){ui.evaluateJavascript("window.handleBack&&window.handleBack()",new ValueCallback<String>(){public void onReceiveValue(String v){if(!"true".equals(v))MainActivity.super.onBackPressed();}});}
 @Override protected void onDestroy(){if(visibleActivity.get()==this)visibleActivity.clear();if(loginPanel!=null)loginPanel.dismiss();if(school!=null)school.destroy();if(dorm!=null)dorm.destroy();if(ui!=null)ui.destroy();super.onDestroy();}
}
