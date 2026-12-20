package cn.campus.pocket;
import org.json.*;import java.time.*;import java.util.*;
public class ExamDataTest {
 static int n;static void check(boolean ok,String label){n++;if(!ok)throw new AssertionError(label);}
 static JSONObject row(String key,String title,String date,String start,String end)throws Exception{return new JSONObject().put("sourceKey",key).put("title",title).put("date",date).put("start",start).put("end",end).put("place","示例楼101").put("seat","8").put("examType","期中").put("pending",false).put("finished",false);}
 static JSONObject raw(JSONArray items)throws Exception{return new JSONObject().put("kind","exams").put("studentKey","90000").put("complete",true).put("items",items);}
 public static void main(String[] args)throws Exception{
  JSONObject a=row("9001","示例课程甲","2027-03-06","09:00","11:00"),past=row("8001","历史课程","2026-01-01","09:00","11:00").put("finished",true),pending=row("9002","待排考试","","","").put("pending",true);
  JSONObject cache=ExamData.normalize(raw(new JSONArray().put(a).put(past).put(pending)),"TEST","90000",123);JSONArray items=cache.getJSONArray("items");
  check(items.length()==3,"keep pending and hidden history");check(items.getJSONObject(0).getString("seat").equals("8"),"seat preserved");check(ExamData.calendarRows(cache,new JSONArray()).length()==1,"only complete upcoming rows reach calendar");
  JSONObject second=ExamData.normalize(raw(new JSONArray().put(a).put(a)),"TEST","90000",124);check(second.getJSONArray("items").length()==1,"duplicate school ids deduplicate");String stable=items.getJSONObject(0).getString("id");
  JSONObject changed=new JSONObject(a.toString()).put("start","14:00").put("end","16:00").put("place","新教室").put("seat","9");JSONObject update=ExamData.normalize(raw(new JSONArray().put(changed)),"TEST","90000",125);check(update.getJSONArray("items").getJSONObject(0).getString("id").equals(stable),"time, room and seat changes retain identity");check(update.getJSONArray("items").length()==1,"authoritative query replaces old sessions");
  JSONObject another=ExamData.normalize(raw(new JSONArray().put(a)),"OTHER","90000",126);check(!another.getJSONArray("items").getJSONObject(0).getString("id").equals(stable),"alarm identity scoped by account");
  boolean rejected=false;try{ExamData.normalize(raw(new JSONArray().put(a)),"TEST","99999",1);}catch(Exception expected){rejected=true;}check(rejected,"wrong student identity rejected");
  rejected=false;try{ExamData.normalize(raw(new JSONArray().put(a)).put("complete",false),"TEST","90000",1);}catch(Exception expected){rejected=true;}check(rejected,"partial query cannot replace cache");
  rejected=false;try{ExamData.normalize(raw(new JSONArray().put(new JSONObject(a.toString()).put("end","08:00"))),"TEST","90000",1);}catch(Exception expected){rejected=true;}check(rejected,"invalid time cannot replace cache");
  JSONObject manual=new JSONObject(a.toString()).put("id","manual").put("type","exam").put("title","示例\u3000课程甲").put("repeat","once");check(ExamData.calendarRows(cache,new JSONArray().put(manual)).length()==0,"matching manual exam wins including Unicode spaces");
  manual.put("date","2027-02-27").put("repeat","weekly").put("until","2027-04-01");check(ExamData.manualMatch(a,new JSONArray().put(manual)),"weekly manual matching uses occurrence date");manual.put("until","2027-03-05");check(!ExamData.manualMatch(a,new JSONArray().put(manual)),"expired weekly series does not hide import");
  check(ExamData.normalize(raw(new JSONArray()),"TEST","90000",127).getJSONArray("items").length()==0,"confirmed empty snapshot clears removed exams");
  long now=LocalDate.parse("2027-03-06").atTime(8,0).atZone(Planner.ZONE).toInstant().toEpochMilli();Planner.Event event=new Planner.Event(stable,a.getString("title"),a.getString("place"),"exam",a.getString("date"),a.getString("start"),a.getString("end"),"once",a.getString("date"),20);
  List<Planner.Occurrence> alarms=Planner.upcoming(Arrays.asList(event),now,new HashSet<String>());check(alarms.size()==1&&alarms.get(0).trigger==LocalDate.parse("2027-03-06").atTime(8,40).atZone(Planner.ZONE).toInstant().toEpochMilli(),"exam alarm follows exact clock and default advance time");
  Set<String> sent=new HashSet<String>();sent.add(stable+"@2027-03-06");sent.add("manual@2027-03-06");check(ExamData.reconcileDelivered(cache,cache,sent).equals(sent),"unchanged query cannot resend reminders");Set<String> rescheduled=ExamData.reconcileDelivered(cache,update,sent);check(!rescheduled.contains(stable+"@2027-03-06")&&rescheduled.contains("manual@2027-03-06"),"changed exam clock clears only its previous reminder");
  System.out.println("PASS "+n+" exam normalization, stable identity, authoritative update, empty/partial/invalid, pending/history, manual merge and reminder checks");
 }
}
