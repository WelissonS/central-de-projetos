package app.centralprojetos.identity;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class GooglePublicKeysTest {
 static final Instant NOW=Instant.parse("2026-12-15T04:00:00Z");
 static final String AUD="synthetic-web.apps.googleusercontent.com", NONCE="a".repeat(64);
 static int n;
 static void ok(boolean yes,String name){if(!yes)throw new AssertionError(name);n++;System.out.println("OK "+name);}
 interface Run{void run()throws Exception;}
 static void reject(String name,Run r)throws Exception{boolean bad=false;try{r.run();}catch(Exception e){bad=true;}ok(bad,name);}
 static String token(RSAKey key,String kid)throws Exception{
  JWTClaimsSet c=new JWTClaimsSet.Builder().issuer("https://accounts.google.com").audience(AUD).subject("123456789").issueTime(Date.from(NOW)).expirationTime(Date.from(NOW.plusSeconds(3600))).claim("nonce",NONCE).build();
  SignedJWT j=new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(kid).build(),c);j.sign(new RSASSASigner(key));return j.serialize();
 }
 static GooglePublicKeys.Response response(JWKSet set,String cc,String age){return new GooglePublicKeys.Response(set.toString(false).getBytes(StandardCharsets.UTF_8),cc,age);}
 static class Mock implements GooglePublicKeys.Fetcher{
  int calls;GooglePublicKeys.Response response;boolean fail;
  public GooglePublicKeys.Response fetch()throws Exception{calls++;if(fail)throw new java.io.IOException("offline");return response;}
 }
 static String verify(GooglePublicKeys c,String token,Instant when)throws Exception{return c.verify(token,NONCE,AUD,Set.of(AUD),when);}
 public static void main(String[] args)throws Exception{
  RSAKey a=new RSAKeyGenerator(2048).keyID("a").generate(),b=new RSAKeyGenerator(2048).keyID("b").generate();
  String t=token(a,"a"),other=token(b,"b"),forged=token(b,"a");
  Mock m=new Mock();m.response=response(new JWKSet(a.toPublicJWK()),"public, max-age=300","10");
  GooglePublicKeys c=new GooglePublicKeys(m);
  ok(verify(c,t,NOW).equals("123456789")&&m.calls==1,"first trusted fetch");
  ok(verify(c,t,NOW.plusSeconds(20)).equals("123456789")&&m.calls==1,"reuse cache");
  reject("known kid invalid signature",()->verify(c,forged,NOW.plusSeconds(21)));ok(m.calls==1,"no refresh for invalid signature");
  reject("unknown key inside cooldown",()->verify(c,other,NOW.plusSeconds(30)));ok(m.calls==1,"cooldown enforced");
  m.response=response(new JWKSet(b.toPublicJWK()),"max-age=300",null);
  ok(verify(c,other,NOW.plusSeconds(60)).equals("123456789")&&m.calls==2,"rotated key after cooldown");
  reject("old key not accepted",()->verify(c,t,NOW.plusSeconds(61)));
  m.fail=true;reject("expired cache fails offline",()->verify(c,other,NOW.plusSeconds(360)));
  reject("failed fetch cooldown",()->verify(c,other,NOW.plusSeconds(361)));ok(m.calls==3,"bounded retry");
  reject("clock rollback",()->verify(c,other,NOW.minusSeconds(1)));
  ok(GooglePublicKeys.lifetime("public, max-age=120","10")==110,"age subtracted");
  ok(GooglePublicKeys.lifetime("max-age=999999",null)==86400,"cache limit");
  reject("no-store",()->GooglePublicKeys.lifetime("no-store, max-age=120",null));
  reject("duplicate max-age",()->GooglePublicKeys.lifetime("max-age=120,max-age=120",null));
  reject("missing expiry",()->GooglePublicKeys.lifetime("public",null));
  reject("expired age",()->GooglePublicKeys.lifetime("max-age=120","120"));
  reject("malformed age",()->GooglePublicKeys.lifetime("max-age=120","-1"));
  Mock bad=new Mock();bad.response=new GooglePublicKeys.Response(new byte[65537],"max-age=300",null);
  reject("oversized response",()->verify(new GooglePublicKeys(bad),t,NOW));
  bad.response=response(new JWKSet(List.of(a.toPublicJWK(),a.toPublicJWK())),"max-age=300",null);
  reject("duplicate key ID",()->verify(new GooglePublicKeys(bad),t,NOW));
  bad.response=response(new JWKSet(a),"max-age=300",null);
  reject("private key response",()->verify(new GooglePublicKeys(bad),t,NOW));
  bad.response=new GooglePublicKeys.Response(new byte[]{(byte)0xff},"max-age=300",null);
  reject("invalid UTF-8",()->verify(new GooglePublicKeys(bad),t,NOW));
  System.out.println(n+" Google public key cache checks passed");
 }
}
