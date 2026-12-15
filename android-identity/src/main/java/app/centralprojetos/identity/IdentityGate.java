package app.centralprojetos.identity;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.Set;

/** Pure state policy. Inputs named verified must come from trusted native verifiers,
 * never from the WebView, a decoded unsigned token, or user-editable preferences. */
public final class IdentityGate {
    public static final String DRIVE_FILE="https://www.googleapis.com/auth/drive.file";
    public static final String OPENID="openid";
    private static final long CHALLENGE_MS=300_000;
    private final SecureRandom random=new SecureRandom();
    private String subject,challenge,driveChallenge;
    private long deadline,driveDeadline;
    private boolean unlocked,driveGranted;
    private static boolean validSubject(String s){return s!=null&&s.matches("[A-Za-z0-9_-]{1,255}");}
    private String nonce(){
        byte[] b=new byte[32];random.nextBytes(b);
        StringBuilder out=new StringBuilder(64);
        for(byte v:b)out.append(Character.forDigit((v>>>4)&15,16)).append(Character.forDigit(v&15,16));
        return out.toString();
    }
    private static long expires(long now){
        if(now<0||now>Long.MAX_VALUE-CHALLENGE_MS)throw new IllegalArgumentException("clock");
        return now+CHALLENGE_MS;
    }
    public synchronized String beginLogin(long now){
        long end=expires(now);
        lock();challenge=nonce();deadline=end;return challenge;
    }
    /** verifiedSubject and verifiedNonce are obtained only after cryptographic ID token verification. */
    public synchronized boolean acceptVerifiedLogin(String verifiedSubject,String verifiedNonce,long now){
        if(challenge==null||!Objects.equals(challenge,verifiedNonce))return false;
        long end=deadline;challenge=null;deadline=0;
        if(now<end-CHALLENGE_MS||now>=end||!validSubject(verifiedSubject))return false;
        if(subject!=null&&!subject.equals(verifiedSubject))return false;
        subject=verifiedSubject;unlocked=false;driveGranted=false;return true;
    }
    /** A native authenticated decrypt must validate the persisted binding before this call. */
    public synchronized boolean restoreVerifiedBinding(String verifiedSubject){
        if(subject!=null||challenge!=null||!validSubject(verifiedSubject))return false;
        subject=verifiedSubject;unlocked=false;driveGranted=false;return true;
    }
    /** Call only after a fresh successful native crypto-authentication for this binding. */
    public synchronized boolean unlockAfterVerifiedDeviceCrypto(String verifiedSubject){
        if(subject==null||challenge!=null||!subject.equals(verifiedSubject))return false;
        unlocked=true;return true;
    }
    public synchronized String beginDriveAuthorization(long now){
        if(subject==null||!unlocked)throw new IllegalStateException("locked");
        long end=expires(now);
        driveGranted=false;driveChallenge=nonce();driveDeadline=end;return driveChallenge;
    }
    /** Provider result must be checked against the same Google sub via authenticated userinfo. */
    public synchronized boolean acceptVerifiedDrive(String verifiedSubject,String request,long now,Set<String> scopes){
        if(driveChallenge==null||!Objects.equals(driveChallenge,request))return false;
        long end=driveDeadline;driveChallenge=null;driveDeadline=0;driveGranted=false;
        if(!unlocked||!Objects.equals(subject,verifiedSubject)||now<end-CHALLENGE_MS||now>=end||scopes==null)return false;
        if(!scopes.contains(DRIVE_FILE)||!scopes.contains(OPENID))return false;
        // No broad Drive permissions in this prototype. Reject unexpected grants.
        if(!Set.of(DRIVE_FILE,OPENID,"email","profile","https://www.googleapis.com/auth/userinfo.email","https://www.googleapis.com/auth/userinfo.profile").containsAll(scopes))return false;
        driveGranted=true;return true;
    }
    public synchronized void revokeDrive(){driveGranted=false;driveChallenge=null;driveDeadline=0;}
    public synchronized void lock(){unlocked=false;challenge=null;deadline=0;revokeDrive();}
    public synchronized boolean canReadLocal(){return subject!=null&&unlocked;}
    public synchronized boolean canSync(boolean online){return online&&canReadLocal()&&driveGranted;}
    public synchronized boolean isBound(){return subject!=null;}
    // No account reset or erase here. Migration/recovery must be a separately reviewed flow.
}
