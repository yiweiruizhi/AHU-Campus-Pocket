package cn.campus.pocket;
public class WidgetCompatibilityTest {
 public static void main(String[] args){
  check(!WidgetCompatibility.animated("vivo","vivo",false,false,true));
  check(!WidgetCompatibility.animated("BBK","iQOO",false,false,true));
  check(!WidgetCompatibility.animated("VIVO","other",false,false,true));
  check(WidgetCompatibility.animated("Google","google",false,false,true));
  check(!WidgetCompatibility.animated("Google","google",true,false,true));
  check(!WidgetCompatibility.animated("Google","google",false,true,true));
  check(!WidgetCompatibility.animated("Google","google",false,false,false));
  check(!WidgetCompatibility.simpleHost(null,null));
  System.out.println("PASS widget host policy: vivo/iQOO static; other hosts retain motion; repair, reduced motion and system animation settings respected");
 }
 static void check(boolean value){if(!value)throw new AssertionError();}
}
