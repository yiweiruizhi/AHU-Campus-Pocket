package cn.campus.pocket;
import java.util.Locale;
/** Host-specific rendering policy; independent of course and reminder settings. */
public final class WidgetCompatibility {
 public static boolean simpleHost(String manufacturer,String brand){
  String value=(manufacturer+" "+brand).toLowerCase(Locale.ROOT);
  return value.contains("vivo")||value.contains("iqoo");
 }
 public static boolean animated(String manufacturer,String brand,boolean repaired,boolean reduceMotion,boolean systemAnimations){
  return !simpleHost(manufacturer,brand)&&!repaired&&!reduceMotion&&systemAnimations;
 }
}
