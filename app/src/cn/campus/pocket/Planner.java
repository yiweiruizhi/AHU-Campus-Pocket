package cn.campus.pocket;
import java.time.*;
import java.util.*;
/** Pure rules used by local notifications. Times follow the university's time zone. */
public final class Planner {
 public static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");
 public static class Event {
  public String id,title,place,type,date,until,start,end,repeat;
  public int lead;
  public Event(String id,String title,String place,String type,String date,String start,String end,String repeat,String until,int lead){this.id=id;this.title=title;this.place=place;this.type=type;this.date=date;this.start=start;this.end=end;this.repeat=repeat;this.until=until;this.lead=lead;}
 }
 public static class Occurrence {
  public String key,title,place,type,time;
  public long start,trigger;
  Occurrence(Event e,LocalDate d){key=e.id+"@"+d;title=e.title;place=e.place;type=e.type;time=e.start;start=d.atTime(LocalTime.parse(e.start)).atZone(ZONE).toInstant().toEpochMilli();trigger=start-e.lead*60000L;}
 }
 public static boolean occurs(Event e,LocalDate day){LocalDate first=LocalDate.parse(e.date);if(day.isBefore(first))return false;if(!"weekly".equals(e.repeat))return day.equals(first);return !day.isAfter(LocalDate.parse(e.until))&&day.getDayOfWeek()==first.getDayOfWeek();}
 public static List<Occurrence> upcoming(List<Event> events,long now,Set<String> delivered){
  List<Occurrence> result=new ArrayList<Occurrence>();LocalDate today=Instant.ofEpochMilli(now).atZone(ZONE).toLocalDate();
  for(Event e:events){if(e.lead<0)continue;try{if(!"weekly".equals(e.repeat)){Occurrence o=new Occurrence(e,LocalDate.parse(e.date));if(o.start+60000>now&&!delivered.contains(o.key))result.add(o);continue;}LocalDate first=LocalDate.parse(e.date),base=first.isAfter(today)?first:today;for(int i=0;i<=180;i++){LocalDate d=base.plusDays(i);if(!occurs(e,d))continue;Occurrence o=new Occurrence(e,d);if(o.start+60000>now&&!delivered.contains(o.key))result.add(o);}}catch(Exception ignored){}}
  Collections.sort(result,new Comparator<Occurrence>(){public int compare(Occurrence a,Occurrence b){int c=Long.compare(a.trigger,b.trigger);return c!=0?c:a.key.compareTo(b.key);}});return result;
 }
 public static boolean weekMatches(String rule,int week){if(week<1)return false;if(rule.contains("单")&&week%2==0||rule.contains("双")&&week%2!=0)return false;String cleaned=rule.replaceAll("[（(][^）)]*[）)]","").replaceAll("[单双周\\s]","");for(String p:cleaned.split("[,，、]")){try{String[] a=p.split("[~～—–-]");int from=Integer.parseInt(a[0]),to=a.length>1?Integer.parseInt(a[1]):from;if(week>=from&&week<=to)return true;}catch(Exception ignored){}}return false;}
}
