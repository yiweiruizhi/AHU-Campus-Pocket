package cn.campus.pocket;

import java.util.Locale;

final class RememberedLoginPolicy {
    private static final long RETRY_MS=24*60*60_000L;
    static String normalize(String account){return account.trim().toLowerCase(Locale.ROOT);}
    static boolean sameAccount(String a,String b){
        String key=normalize(a);
        return !key.isEmpty()&&key.equals(normalize(b));
    }
    static boolean mayUse(String requested,String active,String saved,boolean hasCipher,boolean rejected){
        return hasCipher&&!rejected&&sameAccount(requested,saved)&&sameAccount(requested,active);
    }
    static boolean mayTry(long now,long last,boolean manual){
        return manual||last<=0||last>now||now-last>=RETRY_MS;
    }
}
