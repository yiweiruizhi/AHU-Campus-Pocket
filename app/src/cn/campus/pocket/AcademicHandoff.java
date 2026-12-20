package cn.campus.pocket;

/** Gives the second school login its own deadline and limits retries across page loads. */
final class AcademicHandoff {
 static final long TIMEOUT_MS=35000;
 private static final int MAX_CLICKS=2;
 private long enteredAt=-1;
 private int clickedGeneration=-1,clicks=0;
 private boolean dispatched=false;
 private String result="none";

 void reset(){enteredAt=-1;clickedGeneration=-1;clicks=0;dispatched=false;result="none";}
 void navigated(boolean academic,long now){
  if(academic){if(enteredAt<0){enteredAt=now;dispatched=false;result="waiting";}}
  else enteredAt=-1;
 }
 void observed(String value){
  if(!value.matches("waiting|missing|disabled|ambiguous|ready|started|blocked|script-error|invalid-response"))value="invalid-response";
  if("started".equals(value))dispatched=true;
  result=value;
 }
 boolean mayClick(int generation){return enteredAt>=0&&clickedGeneration!=generation&&clicks<MAX_CLICKS;}
 void clicked(int generation){clickedGeneration=generation;clicks++;}
 void notClicked(int generation){if(clickedGeneration==generation){clickedGeneration=-1;clicks--;}}
 boolean exhausted(int generation){return clicks>=MAX_CLICKS&&clickedGeneration!=generation;}
 boolean timedOut(long now){return enteredAt>=0&&now-enteredAt>=TIMEOUT_MS;}
 boolean dispatched(){return dispatched;}
 String result(){return result;}
 int clicks(){return clicks;}
}
