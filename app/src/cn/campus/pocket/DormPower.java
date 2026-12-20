package cn.campus.pocket;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import static cn.campus.pocket.PowerStore.json;
import java.text.Normalizer;
import java.util.*;
import java.util.function.Consumer;

final class DormPower {
    private static final String LIGHT=PowerPolicy.LIGHT, AC=PowerPolicy.AC;
    private static final long HOUR=3_600_000L;
    private final MainActivity activity;
    private final FrameLayout host;
    private final Runnable changed;
    private final Handler clock=new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private PowerStore store;
    private PowerSession session;
    private String scope, status="";
    private boolean busy, dead;
    private long epoch;
    private JSONArray catalog;
    private List<Path> buildings;
    private AlertDialog dialog;
    private Runnable afterPowerLogin;

    DormPower(MainActivity a,FrameLayout host,Runnable changed){
        activity=a;this.host=host;this.changed=changed;scope();
    }
    private void scope(){
        String now=PowerStore.account(activity);
        if(now.equals(scope))return;
        if(store!=null){
            PowerDaily.stop();
            prefs.unregisterOnSharedPreferenceChangeListener(autoUpdates);
            store.clearAlerts();
        }
        scope=now;epoch++;busy=false;status="";catalog=null;buildings=null;afterPowerLogin=null;
        if(dialog!=null){dialog.dismiss();dialog=null;}
        if(session!=null){host.removeView(session.web);session.destroy();session=null;}
        store=new PowerStore(activity,scope);prefs=store.prefs;
        prefs.registerOnSharedPreferenceChangeListener(autoUpdates);
        PowerDaily.schedule(store);
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener autoUpdates=(p,k)->{
        if(!dead&&(k==null||k.startsWith("auto")||k.startsWith("reading_")))queueChanged();
    };
    private void queueChanged(){clock.removeCallbacks(changed);clock.post(changed);}
    boolean interacting(){return busy||dialog!=null;}
    private PowerSession engine(){
        if(session==null){
            session=new PowerSession(activity,activity);
            host.addView(session.web,0,new FrameLayout.LayoutParams(-1,-1));
        }
        return session;
    }
    private JSONObject binding(){return store.binding();}
    private boolean hasRoom(){return binding().has("meters");}
    JSONObject snapshot(){
        scope();long now=System.currentTimeMillis();JSONObject b=binding(),meters=new JSONObject();
        JSONObject tracks=b.optJSONObject("meters");
        for(String t:new String[]{LIGHT,AC}){
            JSONObject read=store.get("reading_"+t);String amount=read.optString("remaining");
            boolean enabled=PowerPolicy.enabled(t,now);
            try{meters.put(t,json("bound",tracks!=null&&tracks.has(t),"remaining",amount,"checkedAt",read.optLong("checkedAt"),
                "threshold",store.limit(t),"enabled",enabled,"low",enabled&&PowerPolicy.below(amount,store.limit(t))));}catch(JSONException ignored){}
        }
        return json("room",b.optString("label"),"meters",meters,"busy",busy,"status",status,
            "notifications",store.canNotify(),"signedIn",session!=null&&session.ready(),
            "autoAvailable",!scope.isEmpty(),"autoEnabled",store.enabled(),"autoProblem",store.problem(),
            "autoRunning",PowerDaily.running(store));
    }
    private void update(boolean value,String message){
        if(dead)return;busy=value;status=message;changed.run();
    }
    private void request(JSONObject command,Consumer<JSONObject> next){
        long id=epoch;
        engine().request(command,r->{if(!dead&&id==epoch)next.accept(r);});
    }
    private boolean ok(JSONObject r){return "ok".equals(r.optString("state"));}
    private String error(JSONObject r){
        String e=r.optString("state");
        switch(e){
            case "auth":case "no-session":case "wrong-page":return "请重新登录校园卡";
            case "network":case "timeout":return "校园卡连接超时";
            case "catalog":return "未找到电控目录";
            case "levels":case "choices":return "无法读取寝室列表";
            case "reading":return "未返回剩余电量";
            default:return "查询失败";
        }
    }
    private boolean ready(){return session!=null&&session.ready();}
    private void connect(boolean interactive,Runnable action){
        if(!activity.powerMayRefresh()){if(interactive)update(false,"正在同步教务，请稍后再试");return;}
        if(ready()){action.run();return;}
        update(true,"正在连接校园卡");
        final long id=epoch;
        engine().restore(new PowerSession.Login(){
            public void changed(String s){}
            public void done(String err){
                if(dead||id!=epoch)return;
                if(err==null){action.run();return;}
                if(!PowerSession.LOGIN_REQUIRED.equals(err)){update(false,err);return;}
                String current=RememberedLogin.active(activity);
                RememberedLogin.Ticket ticket=RememberedLogin.begin(activity,current,RememberedLogin.POWER,interactive);
                if(ticket==null){offerLogin(interactive,action,err);return;}
                if(!interactive&&!activity.powerMayRefresh()){update(false,err);return;}
                ticket.unlock(password->{
                    if(dead||id!=epoch)return;
                    if(password==null){ticket.rejected();offerLogin(interactive,action,err);return;}
                    if(!activity.powerMayRefresh()){update(false,"");return;}
                    engine().signIn(ticket.account,password,interactive,new PowerSession.Login(){
                        public void changed(String progress){if(id==epoch)update(true,progress);}
                        public void done(String failure){
                            if(dead||id!=epoch)return;
                            if(failure==null){action.run();return;}
                            if(PowerSession.REJECTED.equals(failure)){
                                ticket.rejected();offerLogin(interactive,action,failure);
                            }else update(false,failure);
                        }
                    });
                });
            }
        });
    }
    private void offerLogin(boolean interactive,Runnable after,String message){
        update(false,message);
        if(!interactive||dead)return;
        if(scope.isEmpty()){activity.openSchoolLogin();return;}
        afterPowerLogin=after;
        if(!activity.openPowerLogin(message))afterPowerLogin=null;
    }
    void loginOnly(){
        scope();if(busy||dialog!=null)return;
        PowerDaily.stop();
        connect(true,()->{if(hasRoom())refreshReadings();else update(false,"");});
    }
    void enterPassword(String account,String password,boolean remember){
        scope();
        if(dead||afterPowerLogin==null||!scope.equals(RememberedLogin.normalize(account))){
            activity.powerLoginFinished("请使用当前智慧安大账号",false);
            return;
        }
        final long id=epoch;
        final Runnable action=afterPowerLogin;
        update(true,"正在连接校园卡");
        engine().signIn(account,password,new PowerSession.Login(){
            public void changed(String progress){if(id==epoch){update(true,progress);activity.powerLoginProgress(progress);}}
            public void done(String error){
                if(dead||id!=epoch||afterPowerLogin!=action)return;
                if(error!=null){update(false,error);activity.powerLoginFinished(error,false);return;}
                if(engine().usedPassword()){
                    if(remember){
                        if(!RememberedLogin.save(activity,account,password))activity.rememberFailed();
                    }else if(RememberedLogin.remembered(activity,account))RememberedLogin.forget(activity);
                }else if(remember&&!RememberedLogin.usable(activity,account))activity.rememberFailed();
                afterPowerLogin=null;
                credentialsChanged();
                activity.powerLoginFinished("",true);
                action.run();
            }
        });
    }
    void cancelLogin(){
        if(afterPowerLogin==null)return;
        afterPowerLogin=null;
        if(session!=null&&busy)session.cancel();
        update(false,"");
    }
    void credentialsChanged(){
        scope();
        PowerDaily.stop();
        prefs.edit().remove(PowerStore.PROBLEM).remove(PowerStore.ATTEMPT).apply();
        PowerDaily.schedule(store);
        queueChanged();
    }
    void configureAuto(){
        scope();if(busy||dialog!=null||!hasRoom()||scope.isEmpty())return;
        prefs.edit().putBoolean(PowerStore.AUTO,true).remove(PowerStore.PROBLEM).remove(PowerStore.ATTEMPT).apply();
        if(!PowerDaily.schedule(store)){
            prefs.edit().putBoolean(PowerStore.AUTO,false).apply();
            update(false,"无法启用电量自动刷新");return;
        }
        update(false,"");
        refresh(false);
    }
    void disableAuto(){
        scope();if(busy||dialog!=null||!store.enabled())return;
        PowerDaily.stop();
        prefs.edit().remove(PowerStore.AUTO).remove(PowerStore.PROBLEM).remove(PowerStore.ATTEMPT).apply();
        PowerDaily.schedule(store);
        update(false,"");
    }

    private static final class Path {
        final String id,group; final JSONArray steps,trail;
        Path(String id,String group,JSONArray steps,JSONArray trail){this.id=id;this.group=group;this.steps=steps;this.trail=trail;}
        Path child(JSONObject opt){
            JSONArray next=new JSONArray();
            for(int i=0;i<trail.length();i++)next.put(trail.optJSONObject(i));
            next.put(json("key",steps.optJSONObject(trail.length()).optString("key"),"value",opt.optString("value"),"label",opt.optString("label")));
            return new Path(id,group,steps,next);
        }
        Path steps(JSONArray next){return new Path(id,group,next,trail);}
        JSONObject command(String op){return json("op",op,"entry",id,"levels",steps,"trail",trail);}
        String part(int index){JSONObject j=trail.optJSONObject(index);return j==null?"":j.optString("label");}
        String campus(){return steps.length()==4?part(0):"";}
        String building(){return part(steps.length()-3);}
        String floor(){return part(steps.length()-2);}
        String room(){return part(steps.length()-1);}
        String type(){String b=norm(building());return b.endsWith("照明")?LIGHT:b.endsWith("空调")?AC:"";}
        String buildingName(){return building().trim().replaceFirst("(?:照明|空调)\\s*$","").trim();}
        String key(){return norm(campus())+"\u0000"+norm(buildingName());}
        String roomKey(){return DormPower.roomKey(building(),floor(),room());}
        String roomLabel(){
            String r=roomKey();
            return (campus().isEmpty()?"":campus()+" · ")+buildingName()+" · "+floor()+" · "+(r.isEmpty()?room():r);
        }
    }
    private interface DirectoryReply{void done(Path path,JSONArray opts,boolean failed);}
    private void options(Path path,DirectoryReply next){
        request(path.command("choices"),r->{
            JSONObject data=r.optJSONObject("data");
            JSONArray levels=data==null?null:data.optJSONArray("levels"),list=data==null?null:data.optJSONArray("options");
            if(!ok(r)||levels==null||list==null){next.done(path,new JSONArray(),true);return;}
            next.done(path.steps(levels),list,false);
        });
    }
    void bind(){
        scope();if(busy||dialog!=null)return;
        PowerDaily.stop();
        connect(true,()->{
            if(buildings!=null){showBuildings(buildings);return;}
            update(true,"正在读取寝室目录");
            if(catalog!=null){loadBuildings();return;}
            request(json("op","catalog"),r->{
                catalog=r.optJSONArray("data");
                if(!ok(r)||catalog==null){update(false,error(r));return;}
                loadBuildings();
            });
        });
    }
    void unbind(){
        scope();if(busy||dialog!=null||!hasRoom())return;
        long id=epoch;
        show(builder().setTitle(tr("解绑寝室"))
            .setMessage(tr("解绑后将清除该寝室的电量读数，并停止该寝室的电量预警。"))
            .setNegativeButton(tr("取消"),null)
            .setPositiveButton(tr("解绑"),(a,w)->{
                if(dead||id!=epoch)return;
                PowerDaily.stop();
                prefs.edit().remove("room").remove("reading_"+LIGHT).remove("reading_"+AC)
                    .remove("sent_"+LIGHT).remove("sent_"+AC).remove("attempt").remove(PowerStore.AUTO)
                    .remove(PowerStore.PROBLEM).remove(PowerStore.ATTEMPT).remove(PowerStore.SUCCESS).apply();
                store.clearAlerts();
                PowerDaily.schedule(store);
                update(false,"");
            }).create());
    }
    private void loadBuildings(){
        List<Path> items=new ArrayList<>();
        readGroups(0,items,false,failure->{
            if(items.isEmpty()){update(false,ready()?"未找到宿舍楼":"请重新登录校园卡");return;}
            if(!failure)buildings=items;
            update(false,failure?"部分寝室目录未加载":"");
            showBuildings(items);
        });
    }
    private void readGroups(int at,List<Path> result,boolean error,Consumer<Boolean> done){
        if(at>=catalog.length()||!ready()){done.accept(error||!ready());return;}
        JSONObject group=catalog.optJSONObject(at);
        Path start=new Path(group.optString("id"),group.optString("group"),new JSONArray(),new JSONArray());
        options(start,(p,opts,fail)->{
            if(fail){readGroups(at+1,result,true,done);return;}
            if(p.steps.length()==3){
                collectBuildings(p,opts,result);readGroups(at+1,result,error,done);
            }else readCampuses(p,opts,0,result,error,f->readGroups(at+1,result,f,done));
        });
    }
    private void readCampuses(Path start,JSONArray campuses,int n,List<Path> result,boolean error,Consumer<Boolean> done){
        if(n>=campuses.length()||n>=20||!ready()){done.accept(error||n<campuses.length());return;}
        options(start.child(campuses.optJSONObject(n)),(p,opts,fail)->{
            if(!fail)collectBuildings(p,opts,result);
            readCampuses(start,campuses,n+1,result,error||fail,done);
        });
    }
    private static void collectBuildings(Path p,JSONArray opts,List<Path> result){
        for(int i=0;i<opts.length();i++){
            Path b=p.child(opts.optJSONObject(i));
            if(!b.type().isEmpty()&&!b.buildingName().isEmpty())result.add(b);
        }
    }
    private void showBuildings(List<Path> items){
        Map<String,List<Path>> joined=new TreeMap<>();
        for(Path b:items)joined.computeIfAbsent(b.key(),k->new ArrayList<>()).add(b);
        List<List<Path>> paths=new ArrayList<>(joined.values());
        pick("选择宿舍楼",paths,p->{
            Path b=p.get(0);
            return (b.campus().isEmpty()?"":b.campus()+" · ")+b.buildingName();
        },this::showFloors);
    }
    private void showFloors(List<Path> paths){
        update(true,"正在读取楼层");
        expand(paths,0,new ArrayList<>(),(floors,failed)->{
            if(failed||floors.isEmpty()){update(false,ready()?"无法读取楼层":"请重新登录校园卡");return;}
            update(false,"");
            Map<String,List<Path>> byFloor=new TreeMap<>();
            for(Path p:floors)byFloor.computeIfAbsent(floorKey(p.floor()),k->new ArrayList<>()).add(p);
            pick("选择楼层",new ArrayList<>(byFloor.values()),p->p.get(0).floor(),this::showRooms);
        });
    }
    private void showRooms(List<Path> paths){
        update(true,"正在读取房间");
        expand(paths,0,new ArrayList<>(),(rooms,failed)->{
            if(failed||rooms.isEmpty()){update(false,ready()?"无法读取房间":"请重新登录校园卡");return;}
            update(false,"");
            Map<String,List<Path>> byRoom=new TreeMap<>();
            for(Path r:rooms){
                String key=r.roomKey();
                if(key.isEmpty())key=norm(r.room());
                byRoom.computeIfAbsent(key,k->new ArrayList<>()).add(r);
            }
            pick("选择房间",new ArrayList<>(byRoom.values()),p->{
                Path r=p.get(0);return r.roomKey().isEmpty()?r.room():r.roomKey();
            },this::storeRoom);
        });
    }
    private interface PathsReply {void done(List<Path> paths,boolean failed);}
    private void expand(List<Path> paths,int at,List<Path> out,PathsReply done){
        if(at>=paths.size()){done.done(out,false);return;}
        options(paths.get(at),(p,opts,fail)->{
            if(fail){done.done(out,true);return;}
            Set<String> known=new HashSet<>();
            for(Path prev:out)known.add(prev.command("reading").toString());
            for(int i=0;i<opts.length();i++){
                Path item=p.child(opts.optJSONObject(i));
                if(known.add(item.command("reading").toString()))out.add(item);
            }
            expand(paths,at+1,out,done);
        });
    }
    private void storeRoom(List<Path> matches){
        Map<String,Map<String,Path>> choices=new HashMap<>();
        for(Path p:matches)choices.computeIfAbsent(p.type(),k->new LinkedHashMap<>())
            .putIfAbsent(PowerCandidates.route(p.command("reading")),p);
        chooseMeter(matches.get(0),choices,0,new JSONObject());
    }
    private void chooseMeter(Path room,Map<String,Map<String,Path>> choices,int index,JSONObject selected){
        if(index==2){confirmRoom(room,selected);return;}
        String type=index==0?LIGHT:AC;
        List<Path> candidates=new ArrayList<>(choices.getOrDefault(type,Collections.emptyMap()).values());
        Consumer<Path> choose=p->{
            if(p!=null)try{selected.put(type,p.command("reading"));}catch(JSONException ignored){}
            chooseMeter(room,choices,index+1,selected);
        };
        if(candidates.size()<2){choose.accept(candidates.isEmpty()?null:candidates.get(0));return;}
        JSONObject[] checks=new JSONObject[candidates.size()];
        // Keep the check limited to the room the user just picked.
        if(candidates.size()>6||!ready()){showMeterChoices(type,candidates,checks,choose);return;}
        update(true,"正在核对电表");
        int[] pending={candidates.size()};
        for(int i=0;i<candidates.size();i++){
            final int at=i;
            request(candidates.get(i).command("reading"),result->{
                checks[at]=result;
                if(--pending[0]!=0)return;
                int resolved=PowerCandidates.onlyReadable(checks);
                update(false,"");
                if(resolved>=0)choose.accept(candidates.get(resolved));
                else showMeterChoices(type,candidates,checks,choose);
            });
        }
    }
    private void showMeterChoices(String type,List<Path> candidates,JSONObject[] checks,Consumer<Path> choose){
        long id=epoch;
        List<Integer> order=new ArrayList<>();
        for(int i=0;i<candidates.size();i++)order.add(i);
        order.sort(Comparator.comparing(i->!PowerCandidates.hasReading(checks[i])));
        String[] rows=new String[candidates.size()];
        for(int i=0;i<order.size();i++){
            int at=order.get(i);Path p=candidates.get(at);JSONObject r=checks[at];
            String reading=PowerCandidates.hasReading(r)?r.optJSONObject("data").optString("remaining")+
                (UiText.english(activity)?" kWh":" 度"):tr(r==null?"未查询":"暂未读到电量");
            rows[i]=tr("缴费项目")+" "+p.group+"  ·  "+reading+"\n"+p.building()+" · "+p.floor()+" · "+p.room();
        }
        show(builder().setTitle(tr(LIGHT.equals(type)?"选择寝室用电电表":"选择空调用电电表"))
            .setItems(rows,(d,w)->{if(!dead&&id==epoch){d.dismiss();choose.accept(candidates.get(order.get(w)));}})
            .setNegativeButton(tr("取消"),null).create());
    }
    private void confirmRoom(Path p,JSONObject m){
        JSONObject value=json("label",p.roomLabel(),"meters",m);
        // Confirm a single combined location; never choose lighting and AC separately.
        long id=epoch;
        AlertDialog d=builder().setTitle(tr("绑定寝室")).setMessage(p.roomLabel())
            .setNegativeButton(tr("取消"),null).setPositiveButton(tr("绑定"),(a,w)->{
                if(dead||id!=epoch)return;
                JSONObject prev=binding();
                if(!sameBinding(prev,value)){
                    prefs.edit().putString("room",value.toString()).remove("reading_"+LIGHT).remove("reading_"+AC)
                        .remove("sent_"+LIGHT).remove("sent_"+AC).remove("attempt")
                        .remove(PowerStore.SUCCESS).remove(PowerStore.ATTEMPT).apply();
                    store.clearAlerts();
                }
                PowerDaily.schedule(store);
                refreshReadings();
            }).create();
        show(d);
    }
    private static boolean sameBinding(JSONObject a,JSONObject b){
        if(!a.optString("label").equals(b.optString("label")))return false;
        JSONObject x=a.optJSONObject("meters"),y=b.optJSONObject("meters");
        if(x==null||y==null||x.length()!=y.length())return false;
        for(String k:new String[]{LIGHT,AC}){
            JSONObject before=x.optJSONObject(k),after=y.optJSONObject(k);
            if((before==null)!=(after==null))return false;
            if(before!=null&&!PowerCandidates.route(before).equals(PowerCandidates.route(after)))return false;
        }
        return true;
    }

    void refresh(boolean manual){
        scope();if(busy||dialog!=null)return;
        if(!activity.powerMayRefresh()){if(manual)update(false,"正在同步教务，请稍后再试");return;}
        if(!hasRoom()){if(manual)bind();return;}
        if(!manual&&store.enabled()){
            if(PowerDaily.start(store,false,changed)!=null)update(false,"");
            return;
        }
        if(manual)PowerDaily.stop();
        long now=System.currentTimeMillis(), last=prefs.getLong("attempt",0);
        if(!manual&&last<=now&&now-last<4*HOUR)return;
        prefs.edit().putLong("attempt",now).apply();
        connect(manual,this::refreshReadings);
    }
    private void refreshReadings(){
        JSONObject tracks=binding().optJSONObject("meters");
        if(tracks==null){update(false,"未绑定寝室");return;}
        prefs.edit().putLong("attempt",System.currentTimeMillis()).apply();
        update(true,"正在刷新电量");readAt(tracks,0,new ArrayList<>());
    }
    private void readAt(JSONObject tracks,int n,List<String> errors){
        if(n==2){
            if(errors.isEmpty())store.complete();
            update(false,errors.isEmpty()?"":TextUtils.join(" · ",errors));return;
        }
        String type=n==0?LIGHT:AC;
        JSONObject q=tracks.optJSONObject(type);
        if(q==null){readAt(tracks,n+1,errors);return;}
        request(q,r->{
            String amount=PowerStore.amount(r);
            if(!amount.isEmpty())store.record(type,amount);
            else errors.add(tr(PowerStore.title(type))+"："+tr(error(r)));
            readAt(tracks,n+1,errors);
        });
    }
    void thresholds(String general,String ac){
        scope();String a=PowerPolicy.number(general,true),b=PowerPolicy.number(ac,true);
        if(a.isEmpty()||b.isEmpty()){update(busy,"请输入 0–9999 之间的电量，最多两位小数");return;}
        prefs.edit().putString("limit_"+LIGHT,a).putString("limit_"+AC,b).apply();
        for(String k:new String[]{LIGHT,AC})store.evaluateAlert(k,store.get("reading_"+k));
        update(busy,"已保存");
    }
    void resumed(){
        scope();store.enforceSeason();PowerDaily.schedule(store);
        for(String k:new String[]{LIGHT,AC})store.evaluateAlert(k,store.get("reading_"+k));
        clock.removeCallbacks(passive);
        clock.postDelayed(passive,2300);
    }
    void paused(){clock.removeCallbacks(passive);}
    private final Runnable passive=this::maybeRefresh;
    private void maybeRefresh(){if(!dead&&activity.powerMayRefresh())refresh(false);}
    void permissionChanged(){scope();for(String k:new String[]{LIGHT,AC})store.evaluateAlert(k,store.get("reading_"+k));changed.run();}
    void requestPermission(){
        if(Build.VERSION.SDK_INT>=33&&activity.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED){
            activity.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},44);
            return;
        }
        try{
            boolean appEnabled=store.manager().areNotificationsEnabled();
            Intent open=new Intent(appEnabled?Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS:Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE,activity.getPackageName());
            if(appEnabled){store.channel();open.putExtra(Settings.EXTRA_CHANNEL_ID,PowerStore.CHANNEL);}
            activity.startActivity(open);
        }catch(ActivityNotFoundException e){update(busy,"请在系统设置中开启通知");}
    }
    static String norm(String s){return Normalizer.normalize(s,Normalizer.Form.NFKC).replaceAll("\\s+","");}
    static String floorKey(String raw){
        String v=norm(raw);
        String nums="零一二三四五六七八九";
        if(v.length()==2&&v.charAt(1)=='层'&&nums.indexOf(v.charAt(0))>=0)return nums.indexOf(v.charAt(0))+"层";
        return v.replaceFirst("^(\\d+)[Ff楼]$","$1层");
    }
    static String roomKey(String building,String floor,String raw){
        String v=norm(raw);
        if(v.matches("[0-9]+"))return v;
        String p=norm(building)+"-"+floorKey(floor).replaceFirst("层$","")+"-";
        return v.startsWith(p)&&v.substring(p.length()).matches("[0-9]+")?v.substring(p.length()):"";
    }

    private String tr(String s){return UiText.text(activity,s);}
    private AlertDialog.Builder builder(){return new AlertDialog.Builder(activity,UiText.dark(activity)?AlertDialog.THEME_DEVICE_DEFAULT_DARK:AlertDialog.THEME_DEVICE_DEFAULT_LIGHT);}
    private void show(AlertDialog d){
        dialog=d;d.setOnDismissListener(ignored->{if(dialog==d)dialog=null;});d.show();
        for(int button:new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE})if(d.getButton(button)!=null)d.getButton(button).setTextColor(UiText.accent(activity));
    }
    private int dp(int n){return Math.round(n*activity.getResources().getDisplayMetrics().density);}
    private LinearLayout column(){LinearLayout c=new LinearLayout(activity);c.setOrientation(LinearLayout.VERTICAL);return c;}
    private <T> void pick(String title,List<T> items,java.util.function.Function<T,String> label,Consumer<T> choose){
        if(dead||activity.isFinishing())return;
        long id=epoch;
        LinearLayout wrap=column();wrap.setPadding(dp(18),0,dp(18),0);
        EditText query=new EditText(activity);query.setHint(tr("搜索"));query.setSingleLine(true);wrap.addView(query);
        ListView rows=new ListView(activity);wrap.addView(rows,new LinearLayout.LayoutParams(-1,dp(310)));
        List<T> filtered=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
        ArrayAdapter<String> adapter=new ArrayAdapter<String>(activity,android.R.layout.simple_list_item_1,names){
            @Override public View getView(int at,View convert,ViewGroup parent){
                TextView text=(TextView)super.getView(at,convert,parent);text.setTextColor(UiText.ink(activity));return text;
            }
        }; rows.setAdapter(adapter);
        Runnable search=()->{
            String q=norm(query.getText().toString()).toLowerCase(Locale.ROOT);
            filtered.clear();names.clear();
            for(T x:items){String s=label.apply(x);if(norm(s).toLowerCase(Locale.ROOT).contains(q)){filtered.add(x);names.add(s);}}
            adapter.notifyDataSetChanged();
        };
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence t,int st,int c,int a){}
            public void onTextChanged(CharSequence t,int st,int old,int c){search.run();}
            public void afterTextChanged(Editable t){}
        });
        search.run();
        AlertDialog d=builder().setTitle(tr(title)).setView(wrap).setNegativeButton(tr("取消"),null).create();
        rows.setOnItemClickListener((p,v,i,ignored)->{T item=filtered.get(i);d.dismiss();if(id==epoch&&!dead)choose.accept(item);});
        show(d);d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    void destroy(){
        dead=true;epoch++;clock.removeCallbacksAndMessages(null);
        if(prefs!=null)prefs.unregisterOnSharedPreferenceChangeListener(autoUpdates);
        if(dialog!=null)dialog.dismiss();
        if(session!=null){host.removeView(session.web);session.destroy();session=null;}
    }
}
