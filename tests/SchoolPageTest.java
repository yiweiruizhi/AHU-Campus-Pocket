package cn.campus.pocket;
public class SchoolPageTest{
 public static void main(String[] args){
  String base="https://wvpn.ahu.edu.cn/https/SYNTHETIC_HOST";
  check("academic-login",base+"/student/login?refer=https://jw.ahu.edu.cn/student/for-std/course-table");
  check("academic-login",base+"/student/login/?refer=/student/for-std/course-table");
  check("cas",base+"/cas/login?service=https://jw.ahu.edu.cn/student/for-std/course-table");
  check("timetable",base+"/student/for-std/course-table");
  check("grades",base+"/student/for-std/grade/sheet/semester-index/123");
  check("exams",base+"/student/for-std/exam-arrange/info/90000");
  check("academic-login",base+"/student/login?refer=/student/for-std/exam-arrange");
  check("home",base+"/student/home");
  check("school","https://wvpn.ahu.edu.cn/login?refer=/student/for-std/course-table");
  check("academic-entry","https://jw.ahu.edu.cn/?refer=/student/login");
  check("academic-entry",SchoolPage.ACADEMIC_VPN+"/");
  check("portal","https://one.ahu.edu.cn/tp_up/view?m=example");
  check("portal","https://wvpn.ahu.edu.cn/https/0123456789abcdef/tp_up/view");
  check("vpn-entry","https://wvpn.ahu.edu.cn/");
  check("school","https://other.ahu.edu.cn/");
  check("school","https://jw.ahu.edu.cn/root?service=/tp_up/view");
  check("student-sso",SchoolPage.ACADEMIC_VPN+"/student/sso/login");
  check("student-sso","https://jw.ahu.edu.cn/student/sso/login/");
  check("school","https://wvpn.ahu.edu.cn/https/bb/student/sso/login");
  check("school","https://other.ahu.edu.cn/student/sso/login");
  String direct="https://jw.ahu.edu.cn",vpn=SchoolPage.ACADEMIC_VPN;
  // The handset reached jw:home after the second CAS, with WebVPN still selected.
  for(String page:new String[]{"/student/home","/student/for-std/course-table","/student/for-std/grade/sheet/semester-index/123","/student/for-std/exam-arrange"}){
   checkBase(direct,direct+page,vpn);checkBase(vpn,vpn+page,direct);
  }
  checkBase(vpn,"https://one.ahu.edu.cn/cas/login?service="+direct+"/student/home",vpn);
  checkBase(vpn,"https://unrelated.example/student/home",vpn);
  checkBase(direct,"https://wvpn.ahu.edu.cn/https/abc/student/home",direct);
  checkBase(vpn,null,vpn);
  System.out.println("PASS keep reads in authenticated origin: portal -> direct JW home with WebVPN selected, proxied academic session, and untrusted routes");
  System.out.println("PASS 20 actual-path route checks");
 }
 static void checkBase(String expected,String page,String preferred){if(!expected.equals(SchoolPage.readBase(page,preferred)))throw new AssertionError("incorrect academic read base");}
 static void check(String expected,String url){if(!expected.equals(SchoolPage.route(url)))throw new AssertionError(expected+" for "+url);}
}
