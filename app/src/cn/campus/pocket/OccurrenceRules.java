package cn.campus.pocket;
import java.util.*;
/** Pure identity and single-occurrence changes shared by alarms and the widget. */
public final class OccurrenceRules {
 public static String hash(String s){int h=0x811c9dc5;for(int i=0;i<s.length();i++){h^=s.charAt(i);h*=0x01000193;}return Integer.toHexString(h);}
 public static String schoolId(String lesson,String name,int day,int first,int last){return "imported-"+hash(lesson+"\u001f"+name+"\u001f"+day+"\u001f"+first+"\u001f"+last);}
 public static String key(String id,String date){return hash(id+"@"+date);}
 public static class Change {
  public String sourceId,sourceDate,action,date,start,end,place,title,type;public int lead;
  public Change(String i,String d,String a,String target,String s,String e,String p,String t,String type,int lead){sourceId=i;sourceDate=d;action=a;date=target;start=s;end=e;place=p;title=t;this.type=type;this.lead=lead;}
 }
 public static List<Planner.Event> apply(List<Planner.Event> base,List<Change> changes,String from,String until){
  Map<String,Change> map=new LinkedHashMap<String,Change>();for(Change c:changes)map.put(c.sourceId+"@"+c.sourceDate,c);
  List<Planner.Event> out=new ArrayList<Planner.Event>();for(Planner.Event e:base)if(!map.containsKey(e.id+"@"+e.date))out.add(e);
  for(Change c:map.values())if("move".equals(c.action)&&c.date.compareTo(from)>=0&&c.date.compareTo(until)<=0)out.add(new Planner.Event("adjust-"+key(c.sourceId,c.sourceDate),c.title,c.place,c.type,c.date,c.start,c.end,"once",c.date,c.lead));
  return out;
 }
}
