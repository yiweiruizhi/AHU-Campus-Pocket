package cn.campus.pocket;
import org.json.*;import java.time.*;import java.util.*;
/** Validated, authoritative school snapshot kept separately from handwritten events. */
public final class ExamData {
 static String clean(String value,int max)throws Exception{String s=value.replaceAll("\\s+"," ").trim();if(s.length()>max)throw new Exception("exam field too long");return s;}
 public static boolean timed(JSONObject j){try{return !j.optBoolean("pending")&&!j.optBoolean("cancelled")&&!j.optBoolean("finished")&&LocalTime.parse(j.getString("end")).isAfter(LocalTime.parse(j.getString("start")))&&LocalDate.parse(j.getString("date"))!=null;}catch(Exception e){return false;}}
 public static JSONObject normalize(JSONObject raw,String account,String studentKey,long now)throws Exception{
  if(account.isEmpty()||!studentKey.matches("[0-9]+")||!studentKey.equals(raw.optString("studentKey"))||!"exams".equals(raw.optString("kind"))||!raw.optBoolean("complete"))throw new Exception("exam identity or completeness mismatch");
  JSONArray source=raw.getJSONArray("items");if(source.length()>1000)throw new Exception("too many exams");
  LinkedHashMap<String,JSONObject> unique=new LinkedHashMap<String,JSONObject>();
  for(int i=0;i<source.length();i++){
   JSONObject row=source.getJSONObject(i),j=new JSONObject();String key=row.getString("sourceKey"),title=clean(row.getString("title"),200);
   if(!key.matches("[0-9]+|fallback-[0-9a-f]+")||title.isEmpty())throw new Exception("invalid exam identity");
   String date=clean(row.optString("date"),10),start=clean(row.optString("start"),5),end=clean(row.optString("end"),5);
   boolean pending=row.optBoolean("pending");
   if(!date.isEmpty()){if(!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new Exception("invalid exam date");LocalDate.parse(date);}
   if(!pending){if(date.isEmpty()||!start.matches("[0-9]{2}:[0-9]{2}")||!end.matches("[0-9]{2}:[0-9]{2}")||!LocalTime.parse(end).isAfter(LocalTime.parse(start)))throw new Exception("invalid exam time");}
   j.put("id","school-exam-"+OccurrenceRules.hash(account+"\u001f"+key));j.put("sourceKey",key);j.put("title",title);j.put("date",date);j.put("start",pending?"":start);j.put("end",pending?"":end);j.put("type","exam");j.put("repeat","once");j.put("until",date);j.put("lead",-2);
   j.put("place",clean(row.optString("place"),200));j.put("seat",clean(row.optString("seat"),40));j.put("examType",clean(row.optString("examType"),80));j.put("rawTime",clean(row.optString("rawTime"),200));j.put("status",clean(row.optString("status"),80));j.put("pending",pending);j.put("finished",row.optBoolean("finished"));j.put("cancelled",row.optBoolean("cancelled"));unique.put(key,j);
  }
  JSONArray items=new JSONArray();for(JSONObject j:unique.values())items.put(j);
  JSONObject out=new JSONObject();out.put("account",account);out.put("studentKey",studentKey);out.put("parserVersion",1);out.put("synced",now);out.put("items",items);return out;
 }
 static String name(String value){return value.replaceAll("[\\s\\p{Z}]+","").toLowerCase(Locale.ROOT);}
 public static boolean manualMatch(JSONObject exam,JSONArray manual){for(int i=0;i<manual.length();i++){JSONObject m=manual.optJSONObject(i);if(m==null||!"exam".equals(m.optString("type"))||!name(exam.optString("title")).equals(name(m.optString("title")))||!exam.optString("start").equals(m.optString("start"))||!exam.optString("end").equals(m.optString("end")))continue;
   try{LocalDate date=LocalDate.parse(exam.getString("date")),first=LocalDate.parse(m.getString("date"));if("weekly".equals(m.optString("repeat"))?!date.isBefore(first)&&!date.isAfter(LocalDate.parse(m.optString("until",first.toString())))&&date.getDayOfWeek()==first.getDayOfWeek():date.equals(first))return true;}catch(Exception ignored){}
  }return false;}
 public static JSONArray calendarRows(JSONObject cache,JSONArray manual){JSONArray out=new JSONArray(),items=cache.optJSONArray("items");if(items!=null)for(int i=0;i<items.length();i++){JSONObject j=items.optJSONObject(i);if(j!=null&&timed(j)&&!manualMatch(j,manual))out.put(j);}return out;}
 public static Set<String> reconcileDelivered(JSONObject previous,JSONObject next,Set<String> delivered){
  Set<String> out=new HashSet<String>(delivered);Map<String,JSONObject> old=new HashMap<String,JSONObject>();JSONArray a=previous.optJSONArray("items"),b=next.optJSONArray("items");
  if(a!=null)for(int i=0;i<a.length();i++){JSONObject j=a.optJSONObject(i);if(j!=null)old.put(j.optString("id"),j);}
  if(b!=null)for(int i=0;i<b.length();i++){JSONObject j=b.optJSONObject(i);if(j==null)continue;JSONObject before=old.get(j.optString("id"));if(before!=null&&(!before.optString("date").equals(j.optString("date"))||!before.optString("start").equals(j.optString("start"))||!before.optString("end").equals(j.optString("end"))||timed(before)!=timed(j))){out.remove(before.optString("id")+"@"+before.optString("date"));out.remove(j.optString("id")+"@"+j.optString("date"));}}
  return out;
 }
}
