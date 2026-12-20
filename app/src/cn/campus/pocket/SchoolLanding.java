package cn.campus.pocket;

import java.util.ArrayDeque;
import java.util.HashSet;

/** Records only route categories and bounds recovery from an official landing page. */
final class SchoolLanding {
 private static final long WAIT_MS=30000;
 private static final long RETRY_MS=12000;
 private final ArrayDeque<String> trail=new ArrayDeque<>();
 private final HashSet<String> continued=new HashSet<>();
 private long waitingSince=-1;
 private String document="none";

 private int portalMask,previousMask,portalCount,portalLabels,portalControls,portalFields;
 private long portalAt=-1;
 private int initialWidth,lastWidth,portalHints;
 private boolean triedWide;
 void viewport(int width,int hints){if(width>0&&width<=4096){if(initialWidth==0)initialWidth=width;lastWidth=width;}portalHints=hints&7;}
 boolean widenIfStalled(String status,long now){
  if(triedWide||!"no-entry".equals(status)||!portalSettled(now)||(portalMask&4)==0||(portalMask&(1|32))!=0||
     portalLabels!=4||portalControls!=4||portalFields!=0||lastWidth<=0||lastWidth>=1200)return false;
  triedWide=true;return true;
 }
 String viewportDiagnostic(){return initialWidth+">"+lastWidth+" / "+(triedWide?"wide":"normal")+" / "+portalHints;}

 private String previousStep="none";
 boolean portalSettled(long now){return portalAt<0||now-portalAt>=4500;}
 void portalShape(int labels,int controls,int fields){portalLabels=labels&31;portalControls=controls&31;portalFields=fields&15;}
 void notDispatched(String step){if(step.equals(portalStep)){portalMask=previousMask;portalStep=previousStep;}}

 private String portalStep="none",portalResult="none";
 int portalMask(){return portalMask;}
 boolean markPortal(String step,long now){
  int bit="app".equals(step)?1:"all".equals(step)?2:"business".equals(step)?4:"center".equals(step)?8:"enter".equals(step)?16:"search".equals(step)?32:"more".equals(step)?64:"menu".equals(step)?128:0;
  if(portalCount>=12||bit==0||(portalMask&bit)!=0)return false;
  previousMask=portalMask;previousStep=portalStep;portalAt=now;portalCount++;portalMask|=bit;portalStep=step;return true;
 }
 void portalResult(String s){portalResult=s.matches("ready|started|settling|ambiguous|verification|embedded|await-app|no-entry|outside|invalid")?s:"invalid";}
 private String launch="",popup="",sketch="";
 void sketch(String value){
  String word="(?:student|for-std|cas|sso|login|home|index|index[.]html|index[.]jsp|auth|signin|oauth|authorize|course-table|exam-arrange|grade|sheet|x)";
  if(value.length()<=64&&value.matches(word+"(?:/"+word+"){0,4}(?:[+]q)?(?:[+]f)?"))sketch=value;
 }
 boolean stalledUnknownPopup(String status,String observed,String control,long now){
  return "await-app".equals(status)&&"academic-path".equals(observed)&&control.matches("icon|link|button|caption")&&
     (portalMask&1)!=0&&portalSettled(now);
 }
 void launchResult(String control,String window){
  if(control.matches("icon|link|button|caption")){launch=control;popup=window.matches("same-view|student-sso|student-root|academic-read|blank-wait|blank-expired|blank-closed|academic-path|academic-fragment|academic-query|academic-ticket|academic-cas|cas-other|portal-link|school-other|blocked-target|invalid-target|blank")?window:"none";}
 }
 String portalDiagnostic(){return portalStep+"/"+portalResult+" ["+portalLabels+","+portalControls+","+portalFields+"]"+(launch.isEmpty()?"":" / "+launch+" / "+popup)+(sketch.isEmpty()?"":" ["+sketch+"]");}
 void reset(){launch=popup=sketch="";initialWidth=lastWidth=portalHints=0;triedWide=false;portalMask=previousMask=portalCount=portalLabels=portalControls=portalFields=0;portalAt=-1;previousStep="none";portalStep="none";portalResult="none";trail.clear();continued.clear();waitingSince=-1;document="none";}
 void navigated(String url){record(url);waitingSince=-1;document="none";}
 void record(String url){
  if(url==null||url.isEmpty())return;
  String route=SchoolPage.diagnosticRoute(url);
  if(route.equals(trail.peekLast()))return;
  if(trail.size()==8)trail.removeFirst();
  trail.addLast(route);
 }
 void waiting(String route,String shape,long now){
  document=shape.matches("loading|blank|embedded|form|verification|page")?shape:"none";
  if("student-sso".equals(route)||"school".equals(route)||"vpn-entry".equals(route)||"portal".equals(route)){
   if(waitingSince<0)waitingSince=now;
  }else waitingSince=-1;
 }
 void progressed(){waitingSince=-1;}
 boolean timedOut(long now){return waitingSince>=0&&now-waitingSince>=WAIT_MS;}
 boolean continueOnce(int phase,String kind){return continued.add(phase+":"+kind);}
 boolean retryRead(String url,int phase,boolean submitted,long now){
  if(!submitted||waitingSince<0||now-waitingSince<RETRY_MS||!document.matches("blank|page"))return false;
  String category=SchoolPage.diagnosticRoute(url);
  if(!category.matches("wvpn:(?:root|other-page|proxy-page|vpn-entry)|one:(?:root|other-page)"))return false;
  return continueOnce(phase,"read-retry");
 }
 String trail(){return trail.isEmpty()?"none":String.join(" > ",trail);}
 String document(){return document;}
}
