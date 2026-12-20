package cn.campus.pocket;
import android.content.Context;import android.graphics.Color;import org.json.JSONObject;import java.io.*;import java.util.*;
/** Display-only localization; school documents and saved user content are unchanged. */
public final class UiText {
 private static JSONObject words;private static List<String> keys;
 private static final String LANGUAGE_KEY="uiLanguage";
 static String language(Context c){
  String legacyDefault="red".equals(Reminders.options(c).optString("theme","blue"))?"en":"zh-CN";
  return "en".equals(Reminders.prefs(c).getString(LANGUAGE_KEY,legacyDefault))?"en":"zh-CN";
 }
 static void migrateLegacyAppearance(Context c){
  android.content.SharedPreferences prefs=Reminders.prefs(c);
  JSONObject options=Reminders.options(c);
  if(!"red".equals(options.optString("theme")))return;
  try{
   options.put("theme","blue");
   android.content.SharedPreferences.Editor update=prefs.edit().putString("localSettings",options.toString());
   if(!prefs.contains(LANGUAGE_KEY))update.putString(LANGUAGE_KEY,"en");
   update.apply();
  }catch(org.json.JSONException ignored){}
 }
 public static boolean english(Context c){return "en".equals(language(c));}
 private static synchronized void load(Context c){if(words!=null)return;try{InputStream in=c.getAssets().open("strings-en.json");ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);in.close();words=new JSONObject(out.toString("UTF-8"));keys=new ArrayList<String>();Iterator<String> it=words.keys();while(it.hasNext())keys.add(it.next());Collections.sort(keys,new Comparator<String>(){public int compare(String a,String b){return b.length()-a.length();}});}catch(Exception e){words=new JSONObject();keys=new ArrayList<String>();}}
 public static String text(Context c,String value){if(value==null)return "";if(!english(c))return value;load(c);if(words.has(value))return words.optString(value,value);String out=value;for(String key:keys)out=out.replace(key,words.optString(key,key));return out;}
 private static String theme(Context c){return Reminders.options(c).optString("theme","blue");}
 static boolean validTheme(String name){return name.matches("blue|green|lavender|apricot|night|anlongqing");}
 public static boolean dark(Context c){return "night".equals(theme(c));}
 public static int background(Context c){String t=theme(c);return Color.parseColor("green".equals(t)?"#f5f7f2":"lavender".equals(t)?"#f5f2f8":"apricot".equals(t)?"#faf4ed":"night".equals(t)?"#101a2d":"anlongqing".equals(t)?"#f3f4f7":"#eef5fe");}
 public static int accent(Context c){String t=theme(c);return Color.parseColor("green".equals(t)?"#216657":"lavender".equals(t)?"#714aa4":"apricot".equals(t)?"#97532f":"night".equals(t)?"#9cdcff":"anlongqing".equals(t)?"#495d9e":"#155ebc");}
 public static int ink(Context c){String t=theme(c);return Color.parseColor("green".equals(t)?"#304a40":"lavender".equals(t)?"#51465f":"apricot".equals(t)?"#604e3f":"night".equals(t)?"#e1e8f0":"anlongqing".equals(t)?"#41445f":"#162f51");}
 public static int muted(Context c){return dark(c)?Color.parseColor("#a6b6c8"):Color.parseColor("#566c84");}
 public static String eventType(Context c,String type){return english(c)?("exam".equals(type)?"Exam":"course".equals(type)?"Class":"Event"):("exam".equals(type)?"考试":"course".equals(type)?"课程":"日程");}
}
