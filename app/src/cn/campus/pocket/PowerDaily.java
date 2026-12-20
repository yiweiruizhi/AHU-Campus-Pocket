package cn.campus.pocket;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;

// One read-only run at a time. The scheduler, activity and WebView callbacks share the main thread.
final class PowerDaily {
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final String[] TYPES={PowerPolicy.LIGHT,PowerPolicy.AC};
    private static PowerDaily active;
    private final PowerStore store;
    private final Runnable done;
    private final String room;
    private RememberedLogin.Ticket saved;
    private final Runnable watchdog=()->finish(PowerDailyPolicy.CONNECTION);
    private PowerSession session;
    private boolean credentialTried, retriedSession, readFailed;

    static boolean schedule(PowerStore store){
        JobScheduler scheduler=store.context.getSystemService(JobScheduler.class);
        if(scheduler==null)return false;
        try{
            if(!store.eligible()){scheduler.cancel(PowerStore.JOB_ID);return true;}
            if(scheduler.getPendingJob(PowerStore.JOB_ID)!=null)return true;
            JobInfo job=new JobInfo.Builder(PowerStore.JOB_ID,new ComponentName(store.context,PowerJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).setPeriodic(PowerDailyPolicy.PERIOD).build();
            return scheduler.schedule(job)==JobScheduler.RESULT_SUCCESS;
        }catch(RuntimeException e){return false;}
    }
    static PowerDaily start(PowerStore store,boolean manual,Runnable done){
        long now=System.currentTimeMillis();
        if(active!=null||!store.eligible()||!PowerDailyPolicy.due(now,store.prefs.getLong(PowerStore.SUCCESS,0),
            store.prefs.getLong(PowerStore.ATTEMPT,0),store.problem(),manual))return null;
        PowerDaily run=new PowerDaily(store,done);
        active=run;
        store.prefs.edit().putLong(PowerStore.ATTEMPT,now).apply();
        MAIN.post(run::begin);
        return run;
    }
    static boolean running(PowerStore store){return active!=null&&active.store.account.equals(store.account);}
    static void stop(){if(active!=null)active.cancel(true);}
    void cancel(boolean signal){close(signal);}
    private PowerDaily(PowerStore store,Runnable done){
        this.store=store;this.done=done;
        room=store.prefs.getString("room","");
    }
    private boolean current(){
        if(active!=this)return false;
        if(store.eligible()&&room.equals(store.prefs.getString("room","")))return true;
        close(true);
        return false;
    }
    private void begin(){
        if(!current())return;
        MAIN.postDelayed(watchdog,145_000L);
        try{session=new PowerSession(store.context,null);restore();}
        catch(RuntimeException e){finish(PowerDailyPolicy.CONNECTION);}
    }
    private void restore(){
        session.restore(new PowerSession.Login(){
            public void changed(String s){}
            public void done(String error){
                if(!current())return;
                if(error==null)readAt(0);
                else if(PowerSession.LOGIN_REQUIRED.equals(error)&&!credentialTried)useSavedPassword();
                else loginFailed(error);
            }
        });
    }
    private void useSavedPassword(){
        credentialTried=true;
        String account=RememberedLogin.active(store.context);
        saved=RememberedLogin.begin(store.context,account,RememberedLogin.POWER,false);
        if(saved==null){finish(RememberedLogin.usable(store.context,account)?PowerDailyPolicy.CONNECTION:PowerDailyPolicy.LOGIN);return;}
        saved.unlock(password->{
            if(!current())return;
            if(password==null){saved.rejected();finish(PowerDailyPolicy.PASSWORD);return;}
            session.signIn(saved.account,password,new PowerSession.Login(){
                public void changed(String s){}
                public void done(String error){
                    if(!current())return;
                    if(error==null)readAt(0);else loginFailed(error);
                }
            });
        });
    }
    private void loginFailed(String error){
        if(PowerSession.REJECTED.equals(error)&&saved!=null)saved.rejected();
        finish(PowerSession.VERIFY_REQUIRED.equals(error)?PowerDailyPolicy.VERIFY:
            PowerSession.REJECTED.equals(error)?PowerDailyPolicy.PASSWORD:PowerDailyPolicy.CONNECTION);
    }
    private void readAt(int index){
        if(!current())return;
        if(index==TYPES.length){finish(readFailed?PowerDailyPolicy.READINGS:"");return;}
        JSONObject q=store.meters().optJSONObject(TYPES[index]);
        if(q==null){readAt(index+1);return;}
        session.request(q,r->{
            if(!current())return;
            if(!retriedSession&&!credentialTried&&"auth".equals(r.optString("state"))){
                retriedSession=true;readFailed=false;restore();return;
            }
            String amount=PowerStore.amount(r);
            if(!amount.isEmpty())store.record(TYPES[index],amount);
            else readFailed=true;
            readAt(index+1);
        });
    }
    private void finish(String problem){
        if(!current())return;
        if(problem.isEmpty())store.complete();
        else store.prefs.edit().putString(PowerStore.PROBLEM,problem).apply();
        close(true);
    }
    private void close(boolean signal){
        if(active!=this)return;
        active=null;MAIN.removeCallbacks(watchdog);
        if(session!=null){
            try{session.destroy();}catch(RuntimeException ignored){}finally{session=null;}
        }
        if(signal&&done!=null)done.run();
    }
}
