package cn.campus.pocket;

import java.net.URLEncoder;

public final class CasContinuationTest {
 private static final String CAS="https://wvpn.ahu.edu.cn/https/0123456789abcdef/cas/login";
 private static final String PORTAL="https://one.ahu.edu.cn/tp_up/view?m=sample";
 private static final String ACADEMIC="https://jw.ahu.edu.cn/student/sso/login";
 static String query(String target)throws Exception{return "?service="+URLEncoder.encode(target,"UTF-8");}
 public static void main(String[] args)throws Exception{
  CasContinuation c=new CasContinuation();
  String initial=CAS+query("https://wvpn.ahu.edu.cn/after-login");
  String second=CAS+query(PORTAL);
  c.observed(initial);
  require("vpn".equals(c.service()),"first CAS targets the VPN");
  require(c.next(initial,true,0,1,false,true)==CasContinuation.Decision.WAIT,"no automatic repeat on the initial CAS form");
  require(c.handoffPending(true,1,5),"old form timeout cannot fire after the academic handoff");
  require(c.next(second,true,1,5,false,true)==CasContinuation.Decision.START,"the fresh portal CAS form starts its own attempt");
  require("portal".equals(c.service())&&"second-form".equals(c.outcome()),"report only the service category and action");
  require(!c.handoffPending(true,1,5),"settle and time the second form independently");
  require(c.next(second,true,1,5,true,false)==CasContinuation.Decision.WAIT,"do not submit the current form twice");
  require(c.next(second,true,1,6,false,false)==CasContinuation.Decision.STOP&&"returned-to-cas".equals(c.outcome()),"a fresh third form stops the loop");
  c.reset();
  require(c.next(CAS+query(ACADEMIC),true,1,5,false,true)==CasContinuation.Decision.START,"official direct academic service can continue");
  c.reset();
  require(c.next(second,true,1,5,false,false)==CasContinuation.Decision.STOP&&"sign-in-needed".equals(c.outcome()),"a cached session with no password cannot resubmit");
  for(String unsafe:new String[]{CAS+query("https://outside.example/tp_up/view"),CAS+query("https://one.ahu.edu.cn.evil.example/tp_up/view"),
    CAS+query("http://one.ahu.edu.cn/tp_up/view"),CAS+query("https://jw.ahu.edu.cn/student/../unrelated"),
    CAS+query("https://one.ahu.edu.cn@outside.example/tp_up/view"),second+"&"+query(ACADEMIC).substring(1),initial,
    "https://other.ahu.edu.cn/cas/login"+query(PORTAL)}){
   c.reset();
   require(c.next(unsafe,true,1,5,false,true)==CasContinuation.Decision.STOP&&"unknown-service".equals(c.outcome()),"unrecognized service cannot trigger a second submission");
  }
  require(SchoolPage.academicDestination("https://jw.ahu.edu.cn/",true),"public academic root is allowed from the portal shortcut");
  require(!SchoolPage.academicDestination("https://wvpn.ahu.edu.cn/https/abcdef/student/login",true),"unrelated proxy mapping is rejected");
  System.out.println("PASS distinct WebVPN and academic CAS submissions, safe target checks, deadlines and no retry loop");
 }
 static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
