package cn.campus.pocket;

/** One extra CAS form for the academic handoff, with no automatic repeat on a lost session. */
final class CasContinuation {
 enum Decision { WAIT, START, STOP }
 private int followUpGeneration=-1;
 private String service="none", outcome="none";

 void reset(){followUpGeneration=-1;service="none";outcome="none";}
 void observed(String url){String kind=SchoolPage.casService(url);if(!"none".equals(kind))service=kind;}
 boolean handoffPending(boolean initialDispatched,int academicClicks,int generation){
  return initialDispatched&&academicClicks>0&&generation!=followUpGeneration;
 }
 Decision next(String url,boolean initialDispatched,int academicClicks,int generation,boolean formTouched,boolean hasSecret){
  if(formTouched||!handoffPending(initialDispatched,academicClicks,generation))return Decision.WAIT;
  observed(url);
  if(followUpGeneration>=0){outcome="returned-to-cas";return Decision.STOP;}
  if(!SchoolPage.casForm(url)||!("portal".equals(service)||"academic".equals(service))){outcome="unknown-service";return Decision.STOP;}
  if(!hasSecret){outcome="sign-in-needed";return Decision.STOP;}
  followUpGeneration=generation;outcome="second-form";return Decision.START;
 }
 String service(){return service;}
 String outcome(){return outcome;}
}
