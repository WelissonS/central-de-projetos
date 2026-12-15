package app.centralprojetos.identity;
import java.util.Arrays;
public final class BindingPayloadTest {
 static int n;
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);n++;System.out.println("OK "+s);}
 interface Run{void run();}
 static void reject(String s,Run r){boolean bad=false;try{r.run();}catch(IllegalArgumentException|IllegalStateException e){bad=true;}ok(bad,s);}
 public static void main(String[] args){
  byte[] a,b;
  try(BindingPayload p=BindingPayload.generate("synthetic-123");BindingPayload q=BindingPayload.generate("synthetic-123")){
   a=p.encode();b=q.encode();
   ok(p.subject().equals("synthetic-123"),"subject bound");
   ok(!Arrays.equals(a,b),"independent random data keys");
   try(BindingPayload restored=BindingPayload.decode(a)){ok(Arrays.equals(restored.encode(),a),"exact round trip");}
  }
  byte[] changed=a.clone();changed[0]=2;reject("unknown format",()->BindingPayload.decode(changed));
  reject("truncated record",()->BindingPayload.decode(Arrays.copyOf(a,a.length-1)));
  reject("trailing data",()->BindingPayload.decode(Arrays.copyOf(a,a.length+1)));
  byte[] bad=a.clone();bad[1]=0;bad[2]=0;reject("zero subject length",()->BindingPayload.decode(bad));
  byte[] bad2=a.clone();bad2[3]=(byte)0xff;reject("invalid subject bytes",()->BindingPayload.decode(bad2));
  reject("email not subject",()->BindingPayload.generate("someone@example.invalid"));
  reject("oversized subject",()->BindingPayload.generate("a".repeat(256)));
  try(BindingPayload p=BindingPayload.generate("a".repeat(255))){ok(p.encode().length==290,"bounded maximal payload");}
  BindingPayload closed=BindingPayload.generate("test");closed.close();reject("closed key cannot encode",closed::encode);reject("closed identity cannot read",closed::subject);
  Arrays.fill(a,(byte)0);Arrays.fill(b,(byte)0);
  System.out.println(n+" binding payload checks passed");
 }
}
