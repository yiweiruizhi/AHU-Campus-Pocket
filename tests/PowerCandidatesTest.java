package cn.campus.pocket;

import java.util.HashSet;
import java.util.Set;
import org.json.*;

public final class PowerCandidatesTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static JSONObject entry(String key,String value,String label) throws JSONException {
        return new JSONObject().put("key",key).put("value",value).put("label",label);
    }
    private static JSONObject path(String id,String group,JSONObject... entries) throws JSONException{
        JSONArray trail=new JSONArray();
        for(JSONObject field:entries)trail.put(field);
        return new JSONObject().put("entry",id).put("group",group).put("trail",trail);
    }
    private static JSONObject ok(String val)throws JSONException{
        return new JSONObject().put("state","ok").put("data",new JSONObject().put("remaining",val));
    }
    private static JSONObject error(String type)throws JSONException{return new JSONObject().put("state",type);}
    public static void main(String[] args)throws Exception{
        JSONObject floor=entry("floor","1","1层"), building=entry("building","DEMO-L","示例楼照明");
        JSONObject a=path("488","C",building,floor,entry("room","109","示例楼照明-1-109"));
        JSONObject alias=path("488","C",entry("room","109","109"),entry("floor","1","一层"),building);
        JSONObject otherProject=path("489","A",building,floor,entry("room","109","109"));
        JSONObject otherMeter=path("488","C",building,floor,entry("room","0109","109"));
        Set<String> candidates=new HashSet<>();
        for(JSONObject p:new JSONObject[]{a,alias,otherProject,otherMeter})candidates.add(PowerCandidates.route(p));
        check(candidates.size()==3,"Collapse a duplicate request but keep separate meters and billing projects");
        check(PowerCandidates.onlyReadable(new JSONObject[]{error("reading"),ok("0")})==1,"Zero is a successful reading");
        check(PowerCandidates.onlyReadable(new JSONObject[]{ok("4.12"),ok("4.12")})==-1,"Equal balances don't identify a meter");
        check(PowerCandidates.onlyReadable(new JSONObject[]{ok("4.12"),error("timeout")})==-1,"Unverified alternatives stay selectable");
        check(PowerCandidates.onlyReadable(new JSONObject[]{ok("4.12"),error("auth")})==-1,"Unverified alternative after sign-in failure");
        check(PowerCandidates.onlyReadable(new JSONObject[]{error("reading"),error("reading")})==-1,"No queried readings");
        System.out.println("PASS meter candidates: query aliases, distinct projects, zero, multiple readings, and transient failures");
    }
}
