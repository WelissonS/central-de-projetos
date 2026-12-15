package app.centralprojetos.identity;
import java.util.Arrays;
import java.security.MessageDigest;
public final class RevisionCryptoTest {
 static int n;
 static void ok(boolean b,String name){if(!b)throw new AssertionError(name);n++;System.out.println("OK "+name);}
 interface Run{void run()throws Exception;}
 static void reject(String name,Run r)throws Exception{boolean bad=false;try{r.run();}catch(java.security.GeneralSecurityException|IllegalArgumentException|IllegalStateException e){bad=true;}ok(bad,name);}
 public static void main(String[] args)throws Exception{
  byte[] parent=new byte[32],plain="SYNTHETIC TEST ONLY".getBytes(java.nio.charset.StandardCharsets.UTF_8);
  try(BindingPayload a=BindingPayload.generate("synthetic-a");BindingPayload b=BindingPayload.generate("synthetic-a");BindingPayload c=BindingPayload.generate("synthetic-b")){
   byte[] packet=a.sealRevision(1,parent,plain), second=a.sealRevision(1,parent,plain);
   ok(Arrays.equals(a.openRevision(1,parent,packet),plain),"revision round trip");
   ok(packet.length==plain.length+28,"bounded format");
   ok(!Arrays.equals(packet,second),"random nonce");
   reject("wrong key",()->b.openRevision(1,parent,packet));
   reject("foreign account",()->c.openRevision(1,parent,packet));
   reject("wrong revision",()->a.openRevision(2,parent,packet));
   byte[] wrongParent=parent.clone();wrongParent[0]=1;
   reject("wrong predecessor",()->a.openRevision(1,wrongParent,packet));
   byte[] tamper=packet.clone();tamper[13]^=1;reject("ciphertext tampering",()->a.openRevision(1,parent,tamper));
   byte[] tag=packet.clone();tag[tag.length-1]^=1;reject("tag tampering",()->a.openRevision(1,parent,tag));
   byte[] iv=packet.clone();iv[0]^=1;reject("nonce tampering",()->a.openRevision(1,parent,iv));
   byte[] encoded=a.encode();
   try(BindingPayload restored=BindingPayload.decode(encoded)){ok(Arrays.equals(restored.openRevision(1,parent,packet),plain),"reopened binding decrypts revision");}
   finally{Arrays.fill(encoded,(byte)0);}
   byte[] digest=RevisionCrypto.digest(packet),r2=a.sealRevision(2,digest,plain);
   ok(Arrays.equals(a.openRevision(2,digest,r2),plain),"linked revision");
   ok(!MessageDigest.isEqual(RevisionCrypto.digest(packet),RevisionCrypto.digest(r2)),"different digest");
   reject("empty snapshot",()->a.sealRevision(1,parent,new byte[0]));
   reject("oversized snapshot",()->a.sealRevision(1,parent,new byte[RevisionCrypto.MAX_PLAIN+1]));
   reject("out of bound revision",()->a.sealRevision(65,parent,plain));
   reject("truncated record",()->a.openRevision(1,parent,new byte[28]));
   a.close();reject("locked binding refuses encryption",()->a.sealRevision(1,parent,plain));
   reject("locked binding refuses decryption",()->a.openRevision(1,parent,packet));
  }
  System.out.println(n+" native revision crypto checks passed");
 }
}
