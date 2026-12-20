package cn.campus.pocket;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.function.Consumer;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class RememberedLogin {
    static final String ACADEMIC="academic", POWER="power";
    private static final String ACCOUNT="rememberedSchoolAccount", SEALED="rememberedSchoolSecret", INVALID="rememberedSchoolRejected";
    private static final String ALIAS="campus-pocket.remembered-school-login.v1";
    private static final Handler MAIN=new Handler(Looper.getMainLooper());

    static String active(Context c){return Reminders.prefs(c).getString("loginAccount","").trim();}
    static String normalize(String account){return RememberedLoginPolicy.normalize(account);}
    static boolean remembered(Context c,String account){
        SharedPreferences p=Reminders.prefs(c);
        return matches(p,account)&&p.contains(SEALED);
    }
    static boolean usable(Context c,String account){
        return remembered(c,account)&&!Reminders.prefs(c).getBoolean(INVALID,false);
    }
    private static boolean matches(SharedPreferences p,String account){
        return RememberedLoginPolicy.sameAccount(account,p.getString(ACCOUNT,""));
    }
    static Ticket begin(Context c,String account,String channel,boolean manual){
        SharedPreferences p=Reminders.prefs(c);
        if(!RememberedLoginPolicy.mayUse(account,active(c),p.getString(ACCOUNT,""),p.contains(SEALED),p.getBoolean(INVALID,false)))return null;
        String attempt="rememberedSchoolAttempt_"+channel;
        long now=System.currentTimeMillis(),last=p.getLong(attempt,0);
        if(!RememberedLoginPolicy.mayTry(now,last,manual))return null;
        p.edit().putLong(attempt,now).apply();
        return new Ticket(c, p.getString(ACCOUNT,""),p.getString(SEALED,""));
    }
    static final class Ticket {
        final Context context;
        final String account;
        private final String sealed;
        Ticket(Context context,String account,String sealed){
            this.context=context.getApplicationContext();this.account=account;this.sealed=sealed;
        }
        boolean current(){
            return normalize(account).equals(normalize(active(context)))&&usable(context,account)
                &&sealed.equals(Reminders.prefs(context).getString(SEALED,""));
        }
        void rejected(){
            if(current())Reminders.prefs(context).edit().putBoolean(INVALID,true).apply();
        }
        void unlock(Consumer<String> done){
            new Thread(()->{
                String clear=null;
                try{clear=read(account,sealed);}catch(Exception ignored){}
                final String secret=clear;
                MAIN.post(()->done.accept(current()?secret:null));
            },"school-login-unlock").start();
        }
    }
    private static KeyStore keyStore() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return ks;
    }
    private static byte[] aad(String account){return normalize(account).getBytes(StandardCharsets.UTF_8);}
    static boolean save(Context context,String account,String password){
        if(account.isEmpty()||password.isEmpty()||!normalize(account).equals(normalize(active(context))))return false;
        byte[] plain=password.getBytes(StandardCharsets.UTF_8);
        try{
            KeyStore ks=keyStore();String alias=ALIAS;
            SecretKey key=(SecretKey)ks.getKey(alias,null);
            if(key==null){
                KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
                g.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                    .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
                key=g.generateKey();
            }
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key);cipher.updateAAD(aad(account));
            String payload=Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(cipher.doFinal(plain),Base64.NO_WRAP);
            return Reminders.prefs(context).edit().putString(ACCOUNT,account).putString(SEALED,payload).remove(INVALID)
                .remove("rememberedSchoolAttempt_"+ACADEMIC).remove("rememberedSchoolAttempt_"+POWER).commit();
        }catch(Exception e){return false;}
        finally{Arrays.fill(plain,(byte)0);}
    }
    private static String read(String account,String payload) throws Exception{
        String[] parts=payload.split(":",-1);
        if(parts.length!=2)throw new IllegalArgumentException();
        SecretKey key=(SecretKey)keyStore().getKey(ALIAS,null);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.decode(parts[0],Base64.NO_WRAP)));
        cipher.updateAAD(aad(account));
        byte[] plain=cipher.doFinal(Base64.decode(parts[1],Base64.NO_WRAP));
        try{return new String(plain,StandardCharsets.UTF_8);}finally{Arrays.fill(plain,(byte)0);}
    }
    static void forget(Context c){
        Reminders.prefs(c).edit().remove(ACCOUNT).remove(SEALED).remove(INVALID)
            .remove("rememberedSchoolAttempt_"+ACADEMIC).remove("rememberedSchoolAttempt_"+POWER).commit();
        try{keyStore().deleteEntry(ALIAS);}catch(Exception ignored){}
    }
    // The previous option only permitted use for dorm power. Keep its schedule, never promote its password.
    static void removeLegacyPower(PowerStore store){
        if(!store.prefs.contains("autoCipher"))return;
        store.prefs.edit().putBoolean(PowerStore.AUTO,true).remove("autoCipher").remove("autoPasswordAt")
            .remove(PowerStore.PROBLEM).remove(PowerStore.ATTEMPT).commit();
        try{keyStore().deleteEntry("campus-pocket."+store.key+".v1");}catch(Exception ignored){}
    }
}
