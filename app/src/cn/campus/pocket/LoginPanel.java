package cn.campus.pocket;
import android.app.*;import android.content.*;import android.graphics.Color;import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.text.InputType;import android.view.*;import android.view.inputmethod.InputMethodManager;import android.widget.*;
/** An app-owned Android screen; no school document is ever put in this window. */
public final class LoginPanel {
 public interface Listener{void submit(String account,String password,boolean campus,boolean remember,boolean power);void cancel();void diagnostic();}
 private final Activity activity;private final Listener listener;private Dialog dialog;private EditText username,password;private TextView status;private Button login;private Spinner network;private CheckBox remember;private boolean powerMode;
 public LoginPanel(Activity a,Listener l){activity=a;listener=l;}
 private int dp(int n){return(int)(activity.getResources().getDisplayMetrics().density*n+.5f);}
 private TextView text(String value,int size,int color){TextView v=new TextView(activity);v.setText(UiText.text(activity,value));v.setTextSize(size);v.setTextColor(color);return v;}
 private int mix(int a,int b,float ratio){
  return Color.rgb(Math.round(Color.red(a)*(1-ratio)+Color.red(b)*ratio),
    Math.round(Color.green(a)*(1-ratio)+Color.green(b)*ratio),
    Math.round(Color.blue(a)*(1-ratio)+Color.blue(b)*ratio));
 }
 private void field(EditText view,int bg,int accent){
  boolean dark=UiText.dark(activity);
  int paper=mix(bg,Color.WHITE,dark?.065f:.8f);
  GradientDrawable panel=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
      new int[]{paper,mix(paper,accent,.055f)});
  panel.setCornerRadius(dp(18));
  panel.setStroke(dp(1),mix(paper,accent,.2f));
  view.setBackground(panel);
  view.setPadding(dp(17),0,dp(17),0);
 }
 public boolean showing(){return dialog!=null&&dialog.isShowing();}
 public boolean powerMode(){return powerMode;}
 public void show(String account,String message,boolean campus,boolean power){if(showing()){setStatus(message,false);return;}powerMode=power;int bg=UiText.background(activity),ink=UiText.ink(activity),muted=UiText.muted(activity),accent=UiText.accent(activity);dialog=new Dialog(activity,UiText.dark(activity)?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);ScrollView scroll=new ScrollView(activity);scroll.setFillViewport(true);scroll.setBackground(new GradientDrawable(GradientDrawable.Orientation.TR_BL,new int[]{mix(bg,accent,.17f),bg,mix(bg,accent,.045f)}));LinearLayout box=new LinearLayout(activity);box.setOrientation(1);box.setPadding(dp(28),dp(70),dp(28),dp(32));scroll.addView(box,new ScrollView.LayoutParams(-1,-1));TextView brand=text("安大课间",19,accent);brand.setTypeface(null,Typeface.BOLD);box.addView(brand);TextView title=text("登录，把课表接回来。",28,ink);title.setTypeface(null,Typeface.BOLD);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(38);box.addView(title,tp);TextView sub=text(power?"用同一个智慧安大账号连接校园卡。":"用智慧安大账号登录，课表与成绩会自动同步。",13,muted);sub.setPadding(0,dp(12),0,dp(28));box.addView(sub);
  box.addView(text("学号 / 用户名",12,muted));username=new EditText(dialog.getContext());username.setSingleLine(true);username.setText(account);username.setTextSize(16);username.setTextColor(ink);username.setHintTextColor(muted);username.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);username.setHint(UiText.text(activity,"输入智慧安大账号"));field(username,bg,accent);box.addView(username,new LinearLayout.LayoutParams(-1,dp(54)));
  TextView pl=text("密码",12,muted);pl.setPadding(0,dp(22),0,0);box.addView(pl);password=new EditText(dialog.getContext());password.setSingleLine(true);password.setTextSize(16);password.setTextColor(ink);password.setHintTextColor(muted);password.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);password.setHint(UiText.text(activity,"输入密码"));password.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);password.setSaveEnabled(false);field(password,bg,accent);box.addView(password,new LinearLayout.LayoutParams(-1,dp(54)));
  remember=new CheckBox(dialog.getContext());remember.setText(UiText.text(activity,"记住我"));remember.setTextColor(ink);
  remember.setButtonTintList(android.content.res.ColorStateList.valueOf(accent));remember.setSaveEnabled(false);
  remember.setChecked(RememberedLogin.remembered(activity,account));box.addView(remember,new LinearLayout.LayoutParams(-1,dp(44)));
  if(power)username.setEnabled(false);
  username.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){if(!RememberedLogin.normalize(account).equals(RememberedLogin.normalize(s.toString())))remember.setChecked(false);}
   public void afterTextChanged(android.text.Editable value){}
  });
  TextView nl=text("连接方式",12,muted);nl.setPadding(0,dp(22),0,dp(5));box.addView(nl);network=new Spinner(dialog.getContext());ArrayAdapter<String> adapter=new ArrayAdapter<String>(dialog.getContext(),android.R.layout.simple_spinner_dropdown_item,new String[]{UiText.text(activity,"校外 / 学校 WebVPN"),UiText.text(activity,"校园网直连")});network.setAdapter(adapter);network.setSelection(campus?1:0);box.addView(network,new LinearLayout.LayoutParams(-1,dp(48)));if(power){nl.setVisibility(View.GONE);network.setVisibility(View.GONE);}
  status=text(message,12,muted);status.setPadding(0,dp(16),0,dp(16));box.addView(status);login=new Button(activity);login.setText(UiText.text(activity,"登录并自动同步"));login.setAllCaps(false);login.setTextColor(UiText.dark(activity)?bg:Color.WHITE);GradientDrawable shape=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{mix(accent,Color.WHITE,.15f),accent,mix(accent,bg,.08f)});shape.setStroke(dp(1),0x80ffffff);shape.setCornerRadius(dp(26));login.setBackground(shape);box.addView(login,new LinearLayout.LayoutParams(-1,dp(52)));login.setOnClickListener(new View.OnClickListener(){public void onClick(View v){String u=username.getText().toString().trim(),p=password.getText().toString();if(u.length()==0||u.length()>100||p.length()==0||p.length()>256){setStatus("请填写账号与密码",false);return;}password.setText(UiText.text(activity,""));setStatus("正在验证账号并同步…",true);InputMethodManager keyboard=(InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);keyboard.hideSoftInputFromWindow(password.getWindowToken(),0);listener.submit(u,p,network.getSelectedItemPosition()==1,remember.isChecked(),powerMode);}});
  Button later=new Button(activity);later.setText(UiText.text(activity,"稍后，先查看本地内容"));later.setTextColor(muted);later.setBackgroundColor(Color.TRANSPARENT);later.setAllCaps(false);later.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dismiss();listener.cancel();}});box.addView(later,new LinearLayout.LayoutParams(-1,dp(54)));Button diagnostic=new Button(activity);diagnostic.setText(UiText.text(activity,"复制连接诊断"));diagnostic.setTextColor(muted);diagnostic.setBackgroundColor(Color.TRANSPARENT);diagnostic.setAllCaps(false);diagnostic.setOnClickListener(new View.OnClickListener(){public void onClick(View v){listener.diagnostic();}});box.addView(diagnostic,new LinearLayout.LayoutParams(-1,dp(44)));box.addView(text("勾选后，密码只加密保存在本机，供智慧安大和校园卡续登。",11,muted));dialog.setContentView(scroll);dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);dialog.setOnCancelListener(new DialogInterface.OnCancelListener(){public void onCancel(DialogInterface d){if(password!=null)password.setText(UiText.text(activity,""));listener.cancel();}});dialog.show();dialog.getWindow().setLayout(-1,-1);dialog.getWindow().setStatusBarColor(bg);dialog.getWindow().setNavigationBarColor(bg);dialog.getWindow().getDecorView().setSystemUiVisibility(UiText.dark(activity)?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
 }
 public void setStatus(String message,boolean busy){if(status!=null)status.setText(UiText.text(activity,message));if(login!=null){login.setEnabled(!busy);login.setText(UiText.text(activity,busy?"正在登录与同步…":"登录并自动同步"));}if(username!=null)username.setEnabled(!busy&&!powerMode);if(password!=null)password.setEnabled(!busy);if(network!=null)network.setEnabled(!busy);if(remember!=null)remember.setEnabled(!busy);}
 public void dismiss(){if(password!=null)password.setText(UiText.text(activity,""));if(dialog!=null)dialog.dismiss();}
}
