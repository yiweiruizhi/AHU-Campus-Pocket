package cn.campus.pocket;
import android.app.Activity;
import android.content.SharedPreferences;
import android.webkit.CookieManager;
import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import org.json.*;
/** A read-only companion to an authenticated timetable read. Its failures cannot stop school sync. */
final class StudyPlanSync {
 private final Activity a;private final SharedPreferences prefs;private final Runnable changed;
 private int serial;private String status="idle";private boolean closed;
 StudyPlanSync(Activity a,Runnable changed){this.a=a;this.changed=changed;prefs=Reminders.prefs(a);}
 void invalidate(){serial++;status="idle";}
 void close(){closed=true;invalidate();}
 static boolean owner(JSONObject plan,JSONObject schedule){return !schedule.optString("account").isEmpty()&&schedule.optString("account").equalsIgnoreCase(plan.optString("account"))&&!schedule.optString("studentKey").isEmpty()&&schedule.optString("studentKey").equals(plan.optString("studentKey"));}
 JSONObject snapshot()throws JSONException{JSONObject p=Reminders.object(a,"studyPlan");JSONObject s=Reminders.object(a,"schedule");return new JSONObject().put("status",status).put("data",owner(p,s)?p:new JSONObject());}
 void start(String base,JSONObject schedule,String agent){
  final String key=schedule.optString("studentKey"),account=schedule.optString("account");
  final int id=++serial;if(account.isEmpty()||!key.matches("[0-9]{1,20}")||!("https://jw.ahu.edu.cn".equals(base)||SchoolPage.ACADEMIC_VPN.equals(base))){status="identity";changed.run();return;}
  final String endpoint=base+"/student/for-std/program-completion-preview/json/"+key;
  final String cookie=CookieManager.getInstance().getCookie(endpoint);
  status="loading";changed.run();
  new Thread(()->{JSONObject result=null;String outcome="network";HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL(endpoint).openConnection();c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setConnectTimeout(10000);c.setReadTimeout(25000);
    c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent",agent);
    if(cookie!=null)c.setRequestProperty("Cookie",cookie);
    int http=c.getResponseCode();
    if(http==401||http==403||http/100==3)outcome="denied";
    else if(http==404)outcome="unsupported";
    else if(http==200){outcome="format";try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
     byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>16*1024*1024)throw new IOException();out.write(buf,0,n);}
     JSONObject parsed=StudyPlanData.parse(new JSONObject(out.toString(StandardCharsets.UTF_8.name())));
     parsed.put("account",account).put("studentKey",key).put("synced",System.currentTimeMillis());result=parsed;outcome="ready";
    }}
   }catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
   final JSONObject received=result;final String end=outcome;a.runOnUiThread(()->{if(closed||id!=serial)return;
    JSONObject current=Reminders.object(a,"schedule");if(!account.equalsIgnoreCase(current.optString("account"))||!key.equals(current.optString("studentKey"))){invalidate();return;}
    status=end;if(received!=null&&!prefs.edit().putString("studyPlan",received.toString()).commit())status="storage";changed.run();
   });
  },"campus-study-plan").start();
 }
}
