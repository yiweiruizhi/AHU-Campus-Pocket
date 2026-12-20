package cn.campus.pocket;

import android.app.*;
import android.content.*;
import org.json.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.ZonedDateTime;
import java.util.Locale;

final class PowerStore {
    private static final String LIGHT=PowerPolicy.LIGHT, AC=PowerPolicy.AC;
    static final String CHANNEL="dorm_power";
    private static final String TAG="dorm-power";
    static final String AUTO="autoEnabled", PROBLEM="autoProblem", ATTEMPT="autoAttempt", SUCCESS="autoSuccess";
    static final int JOB_ID=26756;
    private static final long MINUTE=60_000L, HOUR=60*MINUTE;
    final Context context;
    final SharedPreferences prefs;
    final String account, key;

    static String loginName(Context c){return Reminders.prefs(c).getString("loginAccount","").trim();}
    static String account(Context c){
        return loginName(c).toLowerCase(Locale.ROOT);
    }
    PowerStore(Context c,String account){
        context=c.getApplicationContext();this.account=account;key=partition(account);
        prefs=context.getSharedPreferences(key,Context.MODE_PRIVATE);
        RememberedLogin.removeLegacyPower(this);
    }
    private static String partition(String account){
        try{
            byte[] value=MessageDigest.getInstance("SHA-256").digest(account.getBytes(StandardCharsets.UTF_8));
            StringBuilder id=new StringBuilder("dorm_power_");
            for(int i=0;i<12;i++)id.append(String.format(Locale.ROOT,"%02x",value[i]&255));
            return id.toString();
        }catch(Exception e){throw new IllegalStateException(e);}
    }
    static JSONObject json(Object... pairs){
        JSONObject j=new JSONObject();
        for(int i=0;i<pairs.length;i+=2)try{j.put((String)pairs[i],pairs[i+1]);}catch(JSONException ignored){}
        return j;
    }
    JSONObject get(String key){
        try{return new JSONObject(prefs.getString(key,""));}catch(JSONException e){return new JSONObject();}
    }
    JSONObject binding(){return get("room");}

    JSONObject meters(){return binding().optJSONObject("meters");}
    boolean eligible(){
        if(account.isEmpty()||!account.equals(account(context))||!enabled())return false;
        JSONObject tracks=meters();
        return tracks!=null&&(tracks.optJSONObject(LIGHT)!=null||tracks.optJSONObject(AC)!=null);
    }
    boolean enabled(){return prefs.getBoolean(AUTO,false);}
    String problem(){return prefs.getString(PROBLEM,"");}
    String limit(String type){return prefs.getString("limit_"+type,PowerPolicy.DEFAULT);}
    static String title(String type){return LIGHT.equals(type)?"寝室用电":"空调用电";}
    static String amount(JSONObject r){
        JSONObject d=r.optJSONObject("data");
        return "ok".equals(r.optString("state"))&&d!=null?PowerPolicy.number(d.optString("remaining"),false):"";
    }
    void record(String type,String amount){
        JSONObject reading=json("remaining",amount,"checkedAt",System.currentTimeMillis());
        prefs.edit().putString("reading_"+type,reading.toString()).apply();
        evaluateAlert(type,reading);
    }
    void complete(){
        prefs.edit().putLong(SUCCESS,System.currentTimeMillis()).remove(PROBLEM).apply();
    }
    NotificationManager manager(){return context.getSystemService(NotificationManager.class);}
    boolean canNotify(){
        if(!Reminders.notificationsAllowed(context))return false;
        NotificationChannel c=manager().getNotificationChannel(CHANNEL);
        return c==null||c.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    void clearAlerts(){manager().cancel(TAG,1);manager().cancel(TAG,2);}
    private String tr(String s){return UiText.text(context,s);}
    void channel(){
        manager().createNotificationChannel(new NotificationChannel(CHANNEL,tr("寝室电量预警"),NotificationManager.IMPORTANCE_DEFAULT));
    }
    void enforceSeason(){
        if(!PowerPolicy.enabled(AC,System.currentTimeMillis()))manager().cancel(TAG,2);
    }
    void evaluateAlert(String type,JSONObject reading){
        String amount=reading.optString("remaining");if(PowerPolicy.number(amount,false).isEmpty())return;
        long now=System.currentTimeMillis(),at=reading.optLong("checkedAt");int id=LIGHT.equals(type)?1:2;
        if(!PowerPolicy.enabled(type,now)||!PowerPolicy.below(amount,limit(type))){
            prefs.edit().remove("sent_"+type).apply();manager().cancel(TAG,id);return;
        }
        if(at<=0||at>now||now-at>30*MINUTE||
            !PowerPolicy.notifyOnReading(type,amount,limit(type),now,prefs.getString("sent_"+type,""))||!canNotify())return;
        channel();
        Intent go=new Intent(context,MainActivity.class).putExtra("openTab","power").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open=PendingIntent.getActivity(context,26750+id,go,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        long duration=24*HOUR;
        if(AC.equals(type)){
            ZonedDateTime local=PowerPolicy.local(now);
            long off=local.toLocalDate().withMonth(10).withDayOfMonth(1).atStartOfDay(PowerPolicy.ZONE).toInstant().toEpochMilli();
            duration=Math.max(1L,Math.min(duration,off-now));
        }
        String message=UiText.english(context)?"Remaining: "+amount+" kWh (alert below "+limit(type)+")":"剩余 "+amount+" 度，低于 "+limit(type)+" 度";
        int icon=context.getResources().getIdentifier("notification_icon","drawable",context.getPackageName());
        Notification n=new Notification.Builder(context,CHANNEL).setSmallIcon(icon==0?android.R.drawable.ic_dialog_info:icon)
            .setContentTitle(tr(title(type))+" · "+tr("电量偏低")).setContentText(message)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).setTimeoutAfter(duration).build();
        try{
            manager().notify(TAG,id,n);
            prefs.edit().putString("sent_"+type,PowerPolicy.season(type,now)).apply();
        }catch(SecurityException ignored){}
    }

}
