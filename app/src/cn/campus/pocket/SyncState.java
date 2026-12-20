package cn.campus.pocket;
public final class SyncState {
 public String status="idle",message="";public boolean active=false,needsLogin=false;public int phase=0;private long token=0;
 public long begin(){token++;active=true;needsLogin=false;phase=1;status="syncing";message="正在更新课表…";return token;}
 public boolean current(long id){return active&&token==id;}
 public void requireLogin(String text){active=false;needsLogin=true;phase=0;status="login";message=text;token++;}
 public void grades(){phase=2;status="syncing";message="正在更新成绩…";}
 public void exams(){phase=3;status="syncing";message="正在查询考试安排…";}
 public void finish(){active=false;needsLogin=false;phase=0;status="success";message="课表、成绩和考试安排已更新";token++;}
 public void fail(String text){active=false;needsLogin=false;phase=0;status="error";message=text;token++;}
 public void cancel(){active=false;needsLogin=false;phase=0;status="idle";message="";token++;}
}
