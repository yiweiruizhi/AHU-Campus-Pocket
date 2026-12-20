package cn.campus.pocket;
import org.json.*;
public final class StudyPlanTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  JSONObject course=new JSONObject().put("code","EX1").put("nameZh","测试课程").put("credits",3).put("resultType","TAKING");
  JSONObject group=new JSONObject().put("nameZh","任选").put("requireInfo",new JSONObject().put("credits",12)).put("completionSummary",new JSONObject().put("passedCredits",3)).put("allCourseList",new JSONArray().put(course).put(course));
  JSONObject parent=new JSONObject().put("nameZh","通识").put("children",new JSONArray().put(group)).put("allCourseList",new JSONArray().put(course));
  JSONObject root=new JSONObject().put("moduleList",new JSONArray().put(parent)).put("requireInfo",new JSONObject().put("credits",155)).put("completionSummary",new JSONObject().put("passedCredits",56)).put("outerCourseList",new JSONArray().put(course));
  JSONObject p=StudyPlanData.parse(root);check(p.getDouble("required")==155&&p.getDouble("earned")==56);JSONArray gs=p.getJSONArray("groups");check(gs.length()==2&&gs.getJSONObject(0).getJSONArray("courses").length()==0);JSONArray cs=gs.getJSONObject(1).getJSONArray("courses");check(cs.length()==1&&"taking".equals(cs.getJSONObject(0).getString("status")));
  JSONObject required=new JSONObject().put("code","REQ").put("nameZh","必修示例").put("resultType","UNREPAIRED").put("courseProperty",new JSONObject().put("nameZh","必修"));
  JSONObject elective=new JSONObject().put("code","EL").put("nameZh","选修示例").put("resultType","NOT_TAKEN");
  group.put("courseList",new JSONArray().put(course)).getJSONArray("allCourseList").put(required);
  parent.put("optionalCourseList",new JSONArray().put(elective)).getJSONArray("allCourseList").put(required);
  gs=StudyPlanData.parse(root).getJSONArray("groups");JSONObject er=gs.getJSONObject(0).getJSONArray("courses").getJSONObject(0);
  check(gs.getJSONObject(0).getJSONArray("courses").length()==1&&"elective".equals(er.getString("nature")));
  cs=gs.getJSONObject(1).getJSONArray("courses");check(cs.length()==2&&"required".equals(cs.getJSONObject(1).getString("nature"))&&"unread".equals(cs.getJSONObject(1).getString("status")));
  root.remove("requireInfo");p=StudyPlanData.parse(root);check(!p.has("required"));root.put("completionSummary",new JSONObject().put("passedCredits",0));check(StudyPlanData.parse(root).getDouble("earned")==0);
  check("unknown".equals(StudyPlanData.status("SUBSTITUTED")));check("unread".equals(StudyPlanData.status("UNREPAIRED")));
  boolean rejected=false;try{StudyPlanData.parse(new JSONObject().put("error","sign in"));}catch(Exception e){rejected=true;}check(rejected);
  JSONObject a=new JSONObject().put("account","A").put("studentKey","11");check(StudyPlanSync.owner(a,a));check(!StudyPlanSync.owner(a,new JSONObject().put("account","A").put("studentKey","12")));check(!StudyPlanSync.owner(a,new JSONObject().put("account","B").put("studentKey","11")));System.out.println("PASS degree plan normalization and account scoping");
 }
}
