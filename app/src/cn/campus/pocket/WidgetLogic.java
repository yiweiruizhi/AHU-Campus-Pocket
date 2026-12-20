package cn.campus.pocket;
import java.time.*;import java.util.*;
public final class WidgetLogic {
 public static class State {public Planner.Event event;public boolean ongoing;public long nextUpdate;}
 public static State select(List<Planner.Event> events,long now){State result=new State();LocalDate today=Instant.ofEpochMilli(now).atZone(Planner.ZONE).toLocalDate();result.nextUpdate=today.plusDays(1).atStartOfDay(Planner.ZONE).toInstant().toEpochMilli();long best=Long.MAX_VALUE;boolean foundOngoing=false;
  for(Planner.Event e:events){if(!"course".equals(e.type)&&!"exam".equals(e.type))continue;try{long start=LocalDate.parse(e.date).atTime(LocalTime.parse(e.start)).atZone(Planner.ZONE).toInstant().toEpochMilli(),end=LocalDate.parse(e.date).atTime(LocalTime.parse(e.end)).atZone(Planner.ZONE).toInstant().toEpochMilli();if(end<=now)continue;boolean ongoing=start<=now;
   if(result.event==null||ongoing&&!foundOngoing||ongoing==foundOngoing&&start<best){result.event=e;result.ongoing=ongoing;foundOngoing=ongoing;best=start;}
   if(start>now)result.nextUpdate=Math.min(result.nextUpdate,start);if(end>now)result.nextUpdate=Math.min(result.nextUpdate,end);
  }catch(Exception ignored){}}
  return result;
 }
}
