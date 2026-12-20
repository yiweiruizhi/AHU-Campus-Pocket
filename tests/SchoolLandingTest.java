package cn.campus.pocket;

public final class SchoolLandingTest {
 public static void main(String[] args){
  SchoolLanding l=new SchoolLanding();
  String cas="https://one.ahu.edu.cn/cas/login?service=SYNTHETIC_SESSION";
  String proxy="https://wvpn.ahu.edu.cn/https/abcdef0123456789/example/DO_NOT_COPY?ticket=SECRET";
  l.navigated(cas);
  l.navigated(proxy);
  l.record(proxy);
  require("one:cas > wvpn:proxy-page".equals(l.trail()),"route categories contain no raw path or query");
  l.waiting("school","page",1000);
  require(!l.retryRead(proxy,1,true,12999),"let the login redirect finish first");
  require(!l.retryRead(proxy,1,false,13000),"never retry an unsubmitted login");
  l.waiting("school","verification",13000);
  require(!l.retryRead(proxy,1,true,13000),"do not interrupt verification");
  l.waiting("school","embedded",13000);
  require(!l.retryRead(proxy,1,true,13000),"do not interrupt an embedded screen");
  l.waiting("school","blank",13000);
  require(!l.retryRead("https://other.ahu.edu.cn/page",1,true,13000),"unrelated school host");
  require(l.retryRead(proxy,1,true,13000)&&!l.retryRead(proxy,1,true,13000),"only one read recovery in this phase");
  require(!l.timedOut(30999)&&l.timedOut(31000),"unrecognized document does not wait for the global timeout");
  l.navigated(SchoolPage.ACADEMIC_VPN+"/student/login");
  require(!l.timedOut(60000)&&l.trail().endsWith("wvpn:academic-login"),"an expected navigation disarms the landing timer");
  require(l.continueOnce(3,"portal")&&!l.continueOnce(3,"portal"),"bound resuming the original exam page");
  l.reset();
  require("none".equals(l.trail())&&"none".equals(l.document())&&l.continueOnce(3,"portal"),"new sync starts clean");
  // Replay the report: the very same portal is visited on both sides of academic-login.
  String portal="https://wvpn.ahu.edu.cn/https/abcdef/tp_up/view";
  for(String page:new String[]{cas,SchoolPage.ACADEMIC_VPN+"/student/login",portal,SchoolPage.ACADEMIC_VPN+"/student/login",portal})l.navigated(page);
  l.waiting("portal","page",13000);
  require(!l.retryRead(portal,1,true,26000)&&!l.timedOut(26000),"do not force a timetable GET from a visible portal");
  require(l.markPortal("center",1000)&&!l.markPortal("center",1000),"one center click");
  l.navigated(portal);require(l.markPortal("app",6000)&&!l.markPortal("app",6000),"never re-launch an already attempted portal app");
  require(l.portalMask()==9,"visiting the portal again preserves steps");
  l.reset();require(l.portalMask()==0,"a new sync can try again");
  require(l.markPortal("business",1000),"reserve business while checking the current document");
  l.notDispatched("business");require(l.portalMask()==0,"a replacement DOM did not receive a click");
  require(l.markPortal("center",2000)&&!l.portalSettled(6000)&&l.portalSettled(6500),"let a dispatched navigation settle");
  l.reset();l.markPortal("business",1000);l.portalShape(4,4,0);l.viewport(393,0);
  require(!l.widenIfStalled("verification",6000)&&!l.widenIfStalled("no-entry",5000),"do not touch verification or pending menu action");
  l.portalShape(4,4,1);require(!l.widenIfStalled("no-entry",6000),"preserve active search field");
  l.portalShape(4,4,0);require(l.widenIfStalled("no-entry",6000)&&!l.widenIfStalled("no-entry",7000),"field trace triggers a single layout-only attempt");
  l.viewport(1280,2);require(l.viewportDiagnostic().startsWith("393>1280 / wide"),"report observed width change, not just the requested setting");
  l.reset();l.markPortal("business",1000);l.portalShape(4,4,0);l.viewport(1366,0);require(!l.widenIfStalled("no-entry",8000),"already desktop width");
  l.reset();l.launchResult("caption","blank-wait");l.launchResult("caption","portal-link");
  require(l.portalDiagnostic().endsWith("caption / portal-link"),"later poll refines launch status");
  l.launchResult("caption","https://test.invalid/private");require(!l.portalDiagnostic().contains("private"),"popup never leaks address");
  l.reset();require(!l.portalDiagnostic().contains("caption"),"discard old receipt on a new attempt");
  require(!l.stalledUnknownPopup("await-app","academic-path","caption",6000),"needs real app step");
  l.markPortal("app",1000);
  require(!l.stalledUnknownPopup("verification","academic-path","caption",6000)&&!l.stalledUnknownPopup("await-app","portal-link","caption",6000)&&!l.stalledUnknownPopup("await-app","academic-path","caption",2000),"only stalled academic popup");
  require(l.stalledUnknownPopup("await-app","academic-path","caption",6000)&&!l.stalledUnknownPopup("await-app","student-sso","caption",9000),"stop on a genuinely unknown path, never replace SSO with a read");
  l.sketch("student/x/x+q");l.sketch("student/private-name?ticket=value");require(l.portalDiagnostic().contains("[student/x/x+q]")&&!l.portalDiagnostic().contains("private"),"safe path sketch only");
  require("student-root".equals(SchoolPage.route(SchoolPage.ACADEMIC_VPN+"/student/"))&&!"student-root".equals(SchoolPage.route("https://wvpn.ahu.edu.cn/https/abc/student/")),"exact academic proxy");
  System.out.println("PASS landing recovery, limits, redirect diagnostics and sensitive URL omission");
 }
 private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
