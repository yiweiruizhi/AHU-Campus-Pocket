package cn.campus.pocket;
import java.net.URI;
import java.net.URLDecoder;
/** Classify the actual path, never a refer/service target embedded in a query. */
public final class SchoolPage {
 static final String ACADEMIC_PROXY_PATH="/https/77726476706e69737468656265737421fae00f9d2f2526557a1dc7af96";
 static final String ACADEMIC_VPN="https://wvpn.ahu.edu.cn"+ACADEMIC_PROXY_PATH;
 static boolean casForm(String url){
  try{
   URI u=new URI(url);String host=u.getHost(),path=u.getRawPath();
   return https(u)&&(("one.ahu.edu.cn".equals(host)&&"/cas/login".equals(path))||
    ("wvpn.ahu.edu.cn".equals(host)&&path!=null&&path.matches("/cas/login|/https/[0-9a-f]+/cas/login")));
  }catch(Exception ignored){return false;}
 }
 private static boolean https(URI u){return "https".equals(u.getScheme())&&(u.getPort()==-1||u.getPort()==443)&&u.getUserInfo()==null;}
 /** Only classify destinations; never return or log the supplied URL or ticket. */
 static String casService(String url){
  if(!casForm(url))return "none";
  try{
   String query=new URI(url).getRawQuery(),service=null;
   if(query==null)return "other";
   for(String item:query.split("&")){
    int eq=item.indexOf('=');if(eq<0||!"service".equals(URLDecoder.decode(item.substring(0,eq),"UTF-8")))continue;
    if(service!=null)return "other";
    service=URLDecoder.decode(item.substring(eq+1),"UTF-8");
   }
   if(service==null)return "other";
   URI target=new URI(service);String host=target.getHost(),path=target.getRawPath();
   if(!https(target)||path==null)return "other";
   if("portal".equals(route(service))&&path.replaceFirst("/$","").endsWith("/tp_up/view"))return "portal";
   if(academicDestination(service,false))return "academic";
   if("wvpn.ahu.edu.cn".equals(host))return "vpn";
  }catch(Exception ignored){}
  return "other";
 }
 static boolean academicDestination(String url,boolean allowRoot){
  try{
   URI u=new URI(url);String path=u.getPath(),host=u.getHost();
   if(!https(u)||path==null||!path.equals(u.normalize().getPath())||path.contains("//")||
      !path.matches("[A-Za-z0-9_./-]*")||path.matches(".*(?:^|/)\\.{1,2}(?:/|$).*"))return false;
   if("jw.ahu.edu.cn".equals(host))return path.startsWith("/student/")||
    allowRoot&&(path.isEmpty()||"/".equals(path));
   if("wvpn.ahu.edu.cn".equals(host))return path.startsWith(ACADEMIC_PROXY_PATH+"/student/")||
    allowRoot&&(ACADEMIC_PROXY_PATH.equals(path)||(ACADEMIC_PROXY_PATH+"/").equals(path));
  }catch(Exception ignored){}
  return false;
 }
 /** Follow the academic site actually serving the current student page.
     VPN and direct JW have separate sessions. The preference is only the entrance. */
 static String readBase(String url,String preferred){
  if(academicDestination(url,false)||"student-root".equals(route(url))){
   try{String h=new URI(url).getHost();
    if("jw.ahu.edu.cn".equals(h))return "https://jw.ahu.edu.cn";
    if("wvpn.ahu.edu.cn".equals(h))return ACADEMIC_VPN;
   }catch(Exception ignored){}
  }
  return preferred;
 }
 public static String route(String url){
  try{URI u=new URI(url);String p=u.getPath(),host=u.getHost();
   if(p==null||!"https".equals(u.getScheme())||(u.getPort()!=-1&&u.getPort()!=443)||u.getUserInfo()!=null)return "school";
   String path=p.endsWith("/")?p.substring(0,p.length()-1):p;
   if(("jw.ahu.edu.cn".equals(host)&&path.isEmpty())||("wvpn.ahu.edu.cn".equals(host)&&ACADEMIC_PROXY_PATH.equals(path)))return "academic-entry";
   if(("one.ahu.edu.cn".equals(host)&&(path.equals("/tp_up")||path.startsWith("/tp_up/")))||
     ("wvpn.ahu.edu.cn".equals(host)&&path.matches("/https/[0-9a-f]+/tp_up(?:/[a-zA-Z0-9_./-]*)?")))return "portal";
   if("wvpn.ahu.edu.cn".equals(host)&&path.isEmpty())return "vpn-entry";
   if(("jw.ahu.edu.cn".equals(host)&&path.equals("/student"))||("wvpn.ahu.edu.cn".equals(host)&&path.equals(ACADEMIC_PROXY_PATH+"/student")))return "student-root";
   if(("jw.ahu.edu.cn".equals(host)&&path.equals("/student/sso/login"))||
      ("wvpn.ahu.edu.cn".equals(host)&&path.equals(ACADEMIC_PROXY_PATH+"/student/sso/login")))return "student-sso";
   if(path.endsWith("/cas/login"))return "cas";
   if(path.endsWith("/student/login"))return "academic-login";
   if(p.contains("/student/for-std/course-table"))return "timetable";
   if(p.contains("/student/for-std/grade/sheet"))return "grades";
   if(p.contains("/student/for-std/exam-arrange"))return "exams";
   if(p.endsWith("/student/home"))return "home";
  }catch(Exception ignored){}return "school";
 }
 static String diagnosticRoute(String url){
  try{URI u=new URI(url);String host=u.getHost(),p=u.getRawPath();
   String site="wvpn.ahu.edu.cn".equals(host)?"wvpn":"jw.ahu.edu.cn".equals(host)?"jw":"one.ahu.edu.cn".equals(host)?"one":"other";
   String route=route(url);
   if(!"school".equals(route))return site+":"+route;
   if(p==null||p.isEmpty()||"/".equals(p))return site+":root";
   if("wvpn".equals(site)&&p.startsWith("/https/"))return "wvpn:proxy-page";
   return site+":other-page";
  }catch(Exception ignored){return "page-unknown";}
 }
}
