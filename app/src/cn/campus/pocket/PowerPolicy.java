package cn.campus.pocket;

import java.math.BigDecimal;
import java.time.*;

final class PowerPolicy {
    static final String LIGHT="general", AC="ac";
    static final String DEFAULT="5";
    static final ZoneId ZONE=ZoneId.of("Asia/Shanghai");

    static ZonedDateTime local(long at){return Instant.ofEpochMilli(at).atZone(ZONE);}
    static boolean enabled(String meter,long now){
        int month=local(now).getMonthValue();
        return LIGHT.equals(meter)||AC.equals(meter)&&month>=6&&month<=9;
    }
    static String season(String meter,long now){
        return !enabled(meter,now)?"":AC.equals(meter)?Integer.toString(local(now).getYear()):"always";
    }
    static String number(String raw,boolean limit){
        if(raw==null||!raw.matches(limit?"[0-9]{1,5}(?:\\.[0-9]{1,2})?":"[+-]?[0-9]{1,10}(?:\\.[0-9]{1,7})?"))return "";
        BigDecimal n=new BigDecimal(raw);
        if(limit&&(n.signum()<0||n.compareTo(BigDecimal.valueOf(9999))>0))return "";
        return limit?n.stripTrailingZeros().toPlainString():raw;
    }
    static boolean below(String usage,String threshold){
        return !number(usage,false).isEmpty()&&!number(threshold,true).isEmpty()&&new BigDecimal(usage).compareTo(new BigDecimal(threshold))<0;
    }
    static boolean notifyOnReading(String meter,String reading,String threshold,long now,String sentSeason){
        String season=season(meter,now);
        return !season.isEmpty()&&!season.equals(sentSeason)&&below(reading,threshold);
    }
}
