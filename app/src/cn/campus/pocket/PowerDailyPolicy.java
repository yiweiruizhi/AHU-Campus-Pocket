package cn.campus.pocket;

final class PowerDailyPolicy {
    static final long HOUR=3_600_000L, PERIOD=6*HOUR, RETRY=4*HOUR;
    static final String VERIFY="verify", PASSWORD="password", LOGIN="login", CONNECTION="connection", READINGS="readings";
    static boolean paused(String problem){
        return VERIFY.equals(problem)||PASSWORD.equals(problem);
    }
    static boolean due(long now,long lastSuccess,long lastAttempt,String problem,boolean manual){
        if(paused(problem))return false;
        if(manual)return true;
        if(onSameDay(now,lastSuccess))return false;
        return !recent(now,lastAttempt,RETRY);
    }
    private static boolean onSameDay(long now,long then){
        return then>0&&then<=now&&PowerPolicy.local(then).toLocalDate().equals(PowerPolicy.local(now).toLocalDate());
    }
    private static boolean recent(long now,long then,long interval){
        return then>0&&then<=now&&now-then<interval;
    }
}
