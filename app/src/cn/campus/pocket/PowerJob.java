package cn.campus.pocket;

import android.app.job.JobParameters;
import android.app.job.JobService;

public final class PowerJob extends JobService {
    private PowerDaily run;
    @Override public boolean onStartJob(JobParameters params){
        if(MainActivity.powerBackgroundBlocked())return false;
        PowerStore store=new PowerStore(this,PowerStore.account(this));
        store.enforceSeason();
        run=PowerDaily.start(store,false,()->{
            run=null;jobFinished(params,false);
        });
        return run!=null;
    }
    @Override public boolean onStopJob(JobParameters params){
        if(run!=null){run.cancel(false);run=null;}
        return false;
    }
}
