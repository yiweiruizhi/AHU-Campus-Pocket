package android.content;
public class Intent {
 private String action;public Intent(String a){action=a;}public Intent(Intent i){action=i.action;}
 public Intent setAction(String a){action=a;return this;}public String getAction(){return action;}
}
