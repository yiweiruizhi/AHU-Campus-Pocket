package cn.campus.pocket;
import java.util.*;
import org.json.*;
/** Keep only recognized degree-audit fields; never add earned credits across nested modules. */
final class StudyPlanData {
 static final int MAX_GROUPS=180, MAX_ROWS=6000;
 private int rows;
 static String label(JSONObject o,String... keys){if(o!=null)for(String k:keys){Object v=o.opt(k);if(v instanceof String&&!((String)v).trim().isEmpty())return ((String)v).trim();}return "";}
 static Double number(JSONObject o,String... keys){if(o!=null)for(String k:keys){Object v=o.opt(k);if(!(v instanceof Number)&&!(v instanceof String))continue;try{double n=Double.parseDouble(v.toString().trim());if(n>=0&&n<=2000)return n;}catch(Exception ignored){}}return null;}
 static Double goal(JSONObject o){Double n=number(o.optJSONObject("requireInfo"),"credits","requiredCredits");return n==null?number(o,"requiredCredits","requireCredits"):n;}
 static Double passed(JSONObject o){return number(o.optJSONObject("completionSummary"),"passedCredits");}
 static JSONArray array(JSONObject o,String... keys){for(String k:keys){JSONArray a=o.optJSONArray(k);if(a!=null&&a.length()>0)return a;}return new JSONArray();}
 static String status(String s){switch(s.toUpperCase(Locale.ROOT)){case "PASSED":case "已通过":return "passed";case "TAKING":case "在读":case "在修":return "taking";case "NOT_TAKEN":case "UNTAKEN":case "NOT_STUDIED":case "未修习":case "UNREPAIRED":case "未修读":case "未修":return "unread";case "FAILED":case "未通过":return "failed";default:return "unknown";}}
 static String nature(String s){
  String n=s.trim().toUpperCase(Locale.ROOT);
  boolean r=n.contains("必修")||n.matches("COMPULSORY|MANDATORY|REQUIRED");
  boolean e=n.matches(".*(选修|任选|限选|选学).*")||n.matches("ELECTIVE|OPTIONAL");
  return r==e?"":r?"required":"elective";
 }
 static String nature(JSONObject o){if(o==null)return "";
  for(String k:new String[]{"courseProperty","courseNature","courseType","compulsoryType","courseCategory","moduleType"}){
   JSONObject nested=o.optJSONObject(k);String v=nature(nested!=null?label(nested,"nameZh","name","code"):label(o,k));if(!v.isEmpty())return v;
  }
  for(String k:new String[]{"compulsory","isCompulsory","mandatory","isMandatory","isRequired"}){
   Object flag=o.opt(k);if(flag instanceof Boolean)return (Boolean)flag?"required":"elective";
  }return "";
 }
 static int rank(String s){return "passed".equals(s)?4:"taking".equals(s)?3:"failed".equals(s)?2:"unread".equals(s)?1:0;}
 static String id(JSONObject c){String code=c.optString("code");return code.isEmpty()?"name:"+c.optString("name"): "code:"+code;}
 static void enrich(JSONObject dst,JSONObject src)throws JSONException{
  if(rank(src.optString("status"))>rank(dst.optString("status")))dst.put("status",src.optString("status"));
  if(dst.optString("nature").isEmpty()&&!src.optString("nature").isEmpty())dst.put("nature",src.optString("nature"));
  if(!dst.has("credit")&&src.has("credit"))dst.put("credit",src.get("credit"));
 }
 private Map<String,JSONObject> visit(JSONObject m,JSONArray groups,int depth,String inherited)throws Exception{
  if(depth>10||groups.length()>=MAX_GROUPS)throw new Exception();
  String name=label(m,"nameZh","name");if(name.isEmpty()||name.length()>180)throw new Exception();
  String groupKind=nature(m);if(groupKind.isEmpty())groupKind=nature(name);if(groupKind.isEmpty())groupKind=inherited;
  JSONArray children=array(m,"children","moduleList","childModuleList","childrenList");
  JSONArray courses=new JSONArray();groups.put(new JSONObject().put("name",name).put("nature",groupKind).put("depth",depth).put("required",goal(m)).put("earned",passed(m)).put("courses",courses));
  Map<String,JSONObject> seen=new LinkedHashMap<>();
  for(int i=0;i<children.length();i++)seen.putAll(visit(children.getJSONObject(i),groups,depth+1,groupKind));
  for(String field:new String[]{"courseList","planCourseList","compulsoryCourseList","requiredCourseList","electiveCourseList","optionalCourseList","allCourseList"}){
   JSONArray list=m.optJSONArray(field);if(list==null)continue;
   for(int i=0;i<list.length();i++){
    JSONObject c=list.getJSONObject(i),detail=c.optJSONObject("course");if(detail==null)detail=c;
    String title=label(detail,"nameZh","name"),code=label(detail,"code","courseCode");if(title.isEmpty()||title.length()>240||code.length()>80)throw new Exception();
    String kind=nature(c);if(kind.isEmpty())kind=nature(detail);if(kind.isEmpty()&&(field.equals("requiredCourseList")||field.equals("compulsoryCourseList")))kind="required";if(kind.isEmpty()&&(field.equals("electiveCourseList")||field.equals("optionalCourseList")))kind="elective";
    String st=label(c,"resultType","status");if(st.isEmpty())st=label(detail,"resultType","status");
    JSONObject row=new JSONObject().put("name",title).put("code",code).put("credit",number(detail,"credits","credit")).put("status",status(st)).put("nature",kind);
    String key=id(row);if(seen.containsKey(key)){enrich(seen.get(key),row);continue;}
    if(++rows>MAX_ROWS)throw new Exception();seen.put(key,row);courses.put(row);
   }
  }
  return seen;
 }
 static JSONObject parse(JSONObject raw)throws Exception{
  JSONObject root=raw.optJSONObject("data");if(root==null)root=raw;
  JSONObject tree=root.optJSONObject("rootModule");if(tree==null)tree=root;
  JSONArray mods=array(tree,"moduleList","children","childModuleList","childrenList");if(mods.length()==0)throw new Exception();
  StudyPlanData parser=new StudyPlanData();JSONArray groups=new JSONArray();for(int i=0;i<mods.length();i++)parser.visit(mods.getJSONObject(i),groups,0,"");
  Double needed=goal(tree),done=passed(tree);if(needed==null)needed=goal(root);if(done==null)done=passed(root);
  if(done==null&&parser.rows==0)throw new Exception();
  return new JSONObject().put("required",needed).put("earned",done).put("groups",groups);
 }
}
