package cn.campus.pocket;

import java.time.Instant;

public final class PowerDailyPolicyTest {
    private static long time(String at){return Instant.parse(at).toEpochMilli();}
    private static void check(boolean result,String message){if(!result)throw new AssertionError(message);}
    public static void main(String[] args){
        long afterMidnight=time("2026-11-20T16:05:00Z");
        long previousDay=time("2026-11-20T15:55:00Z");
        long earlierToday=time("2026-11-20T16:02:00Z");
        long hour=PowerDailyPolicy.HOUR;
        check(PowerDailyPolicy.due(afterMidnight,0,0,"",false),"first check");
        check(!PowerDailyPolicy.due(afterMidnight,earlierToday,0,"",false),"skip a second automatic success today");
        check(PowerDailyPolicy.due(afterMidnight,previousDay,0,"",false),"new Beijing day even when UTC day is unchanged");
        check(!PowerDailyPolicy.due(afterMidnight,0,afterMidnight-hour,PowerDailyPolicy.CONNECTION,false),"avoid rapid connection retries");
        check(PowerDailyPolicy.due(afterMidnight,0,afterMidnight-4*hour,PowerDailyPolicy.READINGS,false),"retry a partial read after cooldown");
        check(PowerDailyPolicy.due(afterMidnight,earlierToday,earlierToday,"",true),"explicit manual refresh can bypass daily pacing");
        for(String reason:new String[]{PowerDailyPolicy.VERIFY,PowerDailyPolicy.PASSWORD}){
            check(!PowerDailyPolicy.due(afterMidnight,0,0,reason,false),"pause after authentication block");
            check(!PowerDailyPolicy.due(afterMidnight,0,0,reason,true),"manual action must offer actual reauthentication");
        }
        System.out.println("Power daily policy OK");
    }
}
