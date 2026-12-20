package cn.campus.pocket;

import java.util.Map;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONObject;

final class PowerCandidates {
    private PowerCandidates() {}

    // Match the request that goes to the school, independently of display names and field order.
    static String route(JSONObject path) {
        JSONArray identity=new JSONArray().put(path.optString("entry"));
        JSONArray trail=path.optJSONArray("trail");
        if(trail==null)return identity.toString();
        Map<String,String> fields=new TreeMap<>();
        for(int i=0;i<trail.length();i++){
            JSONObject item=trail.optJSONObject(i);
            if(item!=null)fields.put(item.optString("key"),item.optString("value"));
        }
        for(Map.Entry<String,String> f:fields.entrySet())identity.put(new JSONArray().put(f.getKey()).put(f.getValue()));
        return identity.toString();
    }

    static boolean hasReading(JSONObject result) {
        JSONObject data=result==null?null:result.optJSONObject("data");
        return result!=null&&"ok".equals(result.optString("state"))&&data!=null
            &&!PowerPolicy.number(data.optString("remaining"),false).isEmpty();
    }

    // A timeout or sign-in error does not rule out an alternative. One successful
    // read can be selected automatically only when all alternatives answer without a meter reading.
    static int onlyReadable(JSONObject[] checks) {
        int found=-1;
        for(int i=0;i<checks.length;i++){
            JSONObject result=checks[i];
            if(hasReading(result)){
                if(found!=-1)return -1;
                found=i;
            }else if(result==null||!"reading".equals(result.optString("state")))return -1;
        }
        return found;
    }
}
