package app.centralprojetos.identity;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import static app.centralprojetos.identity.RecoveryEnvelope.Destination.*;

public final class RecoveryEnvelopeTest {
    static int n;
    interface Run { void run() throws Exception; }
    static void ok(boolean b,String name) { if(!b) throw new AssertionError(name); n++; System.out.println("OK "+name); }
    static void reject(String name, Run r) throws Exception {
        boolean bad=false;
        try { r.run(); } catch(GeneralSecurityException|IllegalArgumentException|IllegalStateException e) { bad=true; }
        ok(bad,name);
    }
    static void restore(byte[] env,byte[] secret,String subject,String vault,
            RecoveryEnvelope.Destination dest,byte[] packet) throws Exception {
        try(BindingPayload candidate=RecoveryEnvelope.recoverCandidate(env,secret,subject,vault,dest,1,new byte[32],packet)) {}
    }
    public static void main(String[] args) throws Exception {
        String subject="synthetic-subject",vault="synthetic-vault";
        byte[] secret=RecoveryEnvelope.newSecret(),wrong=RecoveryEnvelope.newSecret(),parent=new byte[32];
        byte[] plain="SYNTHETIC RECOVERY TEST ONLY".getBytes(StandardCharsets.UTF_8);
        byte[] env,packet,second,foreignPacket;
        try(BindingPayload source=BindingPayload.generate(subject); BindingPayload foreign=BindingPayload.generate(subject)) {
            env=RecoveryEnvelope.seal(source,vault,secret);
            second=RecoveryEnvelope.seal(source,vault,secret);
            packet=source.sealRevision(1,parent,plain);
            foreignPacket=foreign.sealRevision(1,parent,plain);
        }
        try {
            ok(secret.length==32,"256-bit independent recovery material");
            ok(!Arrays.equals(secret,wrong),"independent generated secrets");
            ok(!Arrays.equals(env,second),"random envelope nonce");
            byte[] original=env.clone(),originalPacket=packet.clone();
            try(BindingPayload target=RecoveryEnvelope.recoverCandidate(env,secret,subject,vault,EMPTY_CONFIRMED,1,parent,packet)) {
                ok(Arrays.equals(target.openRevision(1,parent,packet),plain),"fresh in-memory target decrypts source after source closed");
                byte[] next=target.sealRevision(2,RevisionCrypto.digest(packet),plain);
                ok(Arrays.equals(target.openRevision(2,RevisionCrypto.digest(packet),next),plain),"recovered binding can seal next revision");
            }
            reject("wrong secret",()->restore(env,wrong,subject,vault,EMPTY_CONFIRMED,packet));
            reject("missing secret",()->restore(env,null,subject,vault,EMPTY_CONFIRMED,packet));
            reject("short secret",()->restore(env,new byte[8],subject,vault,EMPTY_CONFIRMED,packet));
            reject("foreign subject",()->restore(env,secret,"other",vault,EMPTY_CONFIRMED,packet));
            reject("foreign vault",()->restore(env,secret,subject,"other-vault",EMPTY_CONFIRMED,packet));
            reject("missing vault",()->restore(env,secret,subject,null,EMPTY_CONFIRMED,packet));
            reject("occupied destination",()->restore(env,secret,subject,vault,OCCUPIED,packet));
            reject("unknown destination",()->restore(env,secret,subject,vault,UNKNOWN,packet));
            reject("missing destination",()->restore(env,secret,subject,vault,null,packet));
            reject("missing envelope",()->restore(null,secret,subject,vault,EMPTY_CONFIRMED,packet));
            reject("truncated envelope",()->restore(Arrays.copyOf(env,20),secret,subject,vault,EMPTY_CONFIRMED,packet));
            reject("trailing bytes",()->restore(Arrays.copyOf(env,env.length+1),secret,subject,vault,EMPTY_CONFIRMED,packet));
            byte[] version=env.clone();version[0]=2;
            reject("unsupported version",()->restore(version,secret,subject,vault,EMPTY_CONFIRMED,packet));
            byte[] nonce=env.clone();nonce[1]^=1;
            reject("nonce tampering",()->restore(nonce,secret,subject,vault,EMPTY_CONFIRMED,packet));
            byte[] ct=env.clone();ct[14]^=1;
            reject("ciphertext tampering",()->restore(ct,secret,subject,vault,EMPTY_CONFIRMED,packet));
            byte[] tag=env.clone();tag[tag.length-1]^=1;
            reject("tag tampering",()->restore(tag,secret,subject,vault,EMPTY_CONFIRMED,packet));
            reject("different snapshot key",()->restore(env,secret,subject,vault,EMPTY_CONFIRMED,foreignPacket));
            reject("missing snapshot",()->restore(env,secret,subject,vault,EMPTY_CONFIRMED,null));
            byte[] damaged=packet.clone();damaged[damaged.length-1]^=1;
            reject("corrupt snapshot",()->restore(env,secret,subject,vault,EMPTY_CONFIRMED,damaged));
            reject("wrong revision",()->RecoveryEnvelope.recoverCandidate(env,secret,subject,vault,EMPTY_CONFIRMED,2,parent,packet).close());
            byte[] otherParent=parent.clone();otherParent[0]=1;
            reject("wrong predecessor",()->RecoveryEnvelope.recoverCandidate(env,secret,subject,vault,EMPTY_CONFIRMED,1,otherParent,packet).close());
            ok(Arrays.equals(env,original)&&Arrays.equals(packet,originalPacket),"source bytes unchanged");
        } finally { Arrays.fill(secret,(byte)0);Arrays.fill(wrong,(byte)0);Arrays.fill(plain,(byte)0); }
        System.out.println(n+" recovery envelope checks passed");
    }
}
