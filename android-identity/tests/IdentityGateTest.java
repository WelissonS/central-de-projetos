package app.centralprojetos.identity;
import java.util.Set;
public final class IdentityGateTest {
 static int n;
 static void check(boolean b,String name){if(!b)throw new AssertionError(name);System.out.println("OK "+name);n++;}
 public static void main(String[] args){
  long t=1000000;String a="synthetic-123",b="synthetic-456";
  Set<String> scopes=Set.of(IdentityGate.DRIVE_FILE,IdentityGate.OPENID);
  IdentityGate g=new IdentityGate();
  check(!g.canReadLocal()&&!g.canSync(true),"fresh locked");
  check(!g.unlockAfterVerifiedDeviceCrypto(a),"no bound identity");
  String c=g.beginLogin(t);
  check(c.length()==64,"random challenge");
  check(!g.acceptVerifiedLogin(a,"wrong",t),"wrong nonce");
  check(g.acceptVerifiedLogin(a,c,t),"verified login binds account");
  check(!g.acceptVerifiedLogin(a,c,t),"nonce single use");
  check(!g.canReadLocal(),"login not unlock");
  check(!g.unlockAfterVerifiedDeviceCrypto(b),"wrong subject cannot unlock");
  check(g.unlockAfterVerifiedDeviceCrypto(a)&&g.canReadLocal(),"crypto unlock");
  check(!g.canSync(true),"identity not drive grant");
  String d=g.beginDriveAuthorization(t);
  check(!g.acceptVerifiedDrive(b,d,t,scopes),"foreign drive account");
  d=g.beginDriveAuthorization(t);
  check(!g.acceptVerifiedDrive(a,d,t,Set.of(IdentityGate.OPENID)),"missing Drive scope");
  d=g.beginDriveAuthorization(t);
  check(!g.acceptVerifiedDrive(a,d,t,Set.of(IdentityGate.DRIVE_FILE,IdentityGate.OPENID,"https://www.googleapis.com/auth/drive")),"excessive scope");
  d=g.beginDriveAuthorization(t);
  check(g.acceptVerifiedDrive(a,d,t,scopes)&&g.canSync(true),"matching authorization");
  check(!g.canSync(false)&&g.canReadLocal(),"offline keeps local read only");
  g.revokeDrive();check(!g.canSync(true)&&g.canReadLocal(),"revocation retains local access");
  d=g.beginDriveAuthorization(t);g.lock();
  check(!g.acceptVerifiedDrive(a,d,t,scopes)&&!g.canReadLocal(),"stale callback after lock");
  c=g.beginLogin(t);check(!g.acceptVerifiedLogin(b,c,t),"account switching refused");
  check(g.isBound()&&!g.canReadLocal(),"previous account preserved locked");
  c=g.beginLogin(t);check(!g.acceptVerifiedLogin(a,c,t+300000),"expired challenge");
  c=g.beginLogin(t);check(!g.acceptVerifiedLogin(a,c,t-1),"clock rollback refused");
  c=g.beginLogin(t);String c2=g.beginLogin(t);check(!c.equals(c2)&&!g.acceptVerifiedLogin(a,c,t),"superseded challenge");
  check(g.acceptVerifiedLogin(a,c2,t),"reauth same account");
  IdentityGate reopened=new IdentityGate();
  check(reopened.restoreVerifiedBinding(a)&&!reopened.canReadLocal(),"restore binding remains locked");
  check(!reopened.restoreVerifiedBinding(b),"restore cannot replace binding");
  check(reopened.unlockAfterVerifiedDeviceCrypto(a)&&reopened.canReadLocal()&&!reopened.canSync(true),"offline reopen via verified crypto");
  System.out.println(n+" identity gate checks passed");
 }
}
