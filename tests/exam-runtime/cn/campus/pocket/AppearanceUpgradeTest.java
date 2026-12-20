package cn.campus.pocket;

import android.content.Context;
import org.json.JSONObject;

public final class AppearanceUpgradeTest {
 private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 public static void main(String[] args)throws Exception{
  Context c=new Context();
  JSONObject old=new JSONObject().put("theme","red").put("notify",true).put("lead",25).put("syncDays",14)
   .put("network","campus").put("reduceMotion",true).put("hideImported",true);
  Reminders.strings.put("localSettings",old.toString());
  Reminders.strings.put("loginAccount","TEST");
  Reminders.strings.put("events","[]");
  check(UiText.english(c),"legacy English remains available before activity migration");
  UiText.migrateLegacyAppearance(c);
  JSONObject current=Reminders.options(c);
  check("blue".equals(current.getString("theme"))&&"en".equals(Reminders.strings.get("uiLanguage")),"split prior red theme into blue and English");
  check(old.put("theme","blue").similar(current),"preserve all other settings");
  check("TEST".equals(Reminders.strings.get("loginAccount"))&&"[]".equals(Reminders.strings.get("events")),"leave unrelated data alone");
  UiText.migrateLegacyAppearance(c);
  check(current.similar(Reminders.options(c)),"safe to run again");
  Reminders.strings.put("uiLanguage","zh-CN");
  Reminders.strings.put("localSettings","{\"theme\":\"red\"}");
  UiText.migrateLegacyAppearance(c);
  check(!UiText.english(c)&&"blue".equals(Reminders.options(c).getString("theme")),"respect previously selected Chinese");
  Reminders.strings.clear();
  Reminders.strings.put("localSettings","{\"theme\":\"anlongqing\"}");
  UiText.migrateLegacyAppearance(c);
  check(!UiText.english(c)&&"anlongqing".equals(Reminders.options(c).getString("theme"))&&!Reminders.prefs(c).contains("uiLanguage"),"keep mascot and default Chinese");
  check(!UiText.validTheme("red")&&!UiText.validTheme("college-law")&&UiText.validTheme("night"),"only the supported themes remain valid");
  System.out.println("PASS stable upgrade: English migration, independent explicit choice, mascot and existing data retained");
 }
}
