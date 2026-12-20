package cn.campus.pocket;

import android.content.Context;
import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** In-memory Android preferences boundary for the native integration tests. */
public final class Reminders {
 static Map<String,JSONObject> data=new HashMap<>();
 static Map<String,String> strings=new HashMap<>();
 static JSONArray manual=new JSONArray();
 static JSONObject object(Context c,String key){
  if(strings.containsKey(key))try{return new JSONObject(strings.get(key));}catch(Exception ignored){}
  JSONObject j=data.get(key);
  try{return j==null?new JSONObject():new JSONObject(j.toString());}catch(Exception ignored){return new JSONObject();}
 }
 static JSONObject options(Context c){return object(c,"localSettings");}
 static JSONArray events(Context c){return manual;}
 static SharedPreferences prefs(Context c){
  return (SharedPreferences)Proxy.newProxyInstance(SharedPreferences.class.getClassLoader(),new Class<?>[]{SharedPreferences.class},(proxy,method,args)->{
   switch(method.getName()){
    case "getString":return strings.containsKey(args[0])?strings.get(args[0]):args[1];
    case "contains":return strings.containsKey(args[0]);
    case "edit":return editor();
    default:throw new UnsupportedOperationException(method.getName());
   }
  });
 }
 private static SharedPreferences.Editor editor(){
  Map<String,String> draft=new HashMap<>();
  return (SharedPreferences.Editor)Proxy.newProxyInstance(SharedPreferences.Editor.class.getClassLoader(),new Class<?>[]{SharedPreferences.Editor.class},(proxy,method,args)->{
   switch(method.getName()){
    case "putString":draft.put((String)args[0],(String)args[1]);return proxy;
    case "apply":strings.putAll(draft);return null;
    default:throw new UnsupportedOperationException(method.getName());
   }
  });
 }
}
