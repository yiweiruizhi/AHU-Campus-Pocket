package cn.campus.pocket;

public final class RememberedLoginPolicyTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        check(RememberedLoginPolicy.mayUse(" r001 ","R001","R001",true,false),"recognized case-insensitive account");
        check(!RememberedLoginPolicy.mayUse("R001","R002","R001",true,false),"previous account cannot relogin after switching");
        check(!RememberedLoginPolicy.mayUse("R002","R002","R001",true,false),"another account's password is never loaded");
        check(!RememberedLoginPolicy.mayUse("","","",true,false),"anonymous session cannot reuse secrets");
        check(!RememberedLoginPolicy.mayUse("R001","R001","R001",false,false),"opt-out prevents login");
        check(!RememberedLoginPolicy.mayUse("R001","R001","R001",true,true),"rejection pauses both services");
        long now=1700000000000L;
        check(!RememberedLoginPolicy.mayTry(now,now-60000,false),"no repeated automatic submissions");
        check(RememberedLoginPolicy.mayTry(now,now-60000,true),"user can explicitly retry to confirm the device");
        check(RememberedLoginPolicy.mayTry(now,now-86400000,false),"new automatic retry after the cooldown");
        System.out.println("PASS shared remember-me: account isolation, opt-out, rejection, and retry limits");
    }
}
