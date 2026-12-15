package app.centralprojetos.identity;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import java.time.Instant;
import java.util.*;
public final class GoogleTokenVerifierTest {
 static final Instant NOW=Instant.parse("2026-12-15T04:00:00Z");
 static final String AUD="synthetic-web.apps.googleusercontent.com", PRES="synthetic-android.apps.googleusercontent.com", SUB="123456789", NONCE="a".repeat(64);
 static RSAKey key,other;
 static int n;
 static JWTClaimsSet.Builder claims(){return new JWTClaimsSet.Builder().issuer("https://accounts.google.com").audience(AUD).subject(SUB)
  .issueTime(Date.from(NOW.minusSeconds(30))).expirationTime(Date.from(NOW.plusSeconds(3600))).claim("nonce",NONCE).claim("azp",PRES);}
 static String signed(JWTClaimsSet c,RSAKey signer,JWSHeader h)throws Exception{SignedJWT jwt=new SignedJWT(h,c);jwt.sign(new RSASSASigner(signer));return jwt.serialize();}
 static String token(JWTClaimsSet.Builder c)throws Exception{return signed(c.build(),key,new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").type(JOSEObjectType.JWT).build());}
 static GoogleTokenVerifier verifier(JWKSet k,Instant expiry){return new GoogleTokenVerifier(AUD,Set.of(PRES,AUD),k,expiry);}
 static void ok(boolean b,String name){if(!b)throw new AssertionError(name);n++;System.out.println("OK "+name);}
 interface Run{void run()throws Exception;}
 static void reject(String name,Run r)throws Exception{boolean rejected=false;try{r.run();}catch(Exception e){rejected=true;}ok(rejected,name);}
 public static void main(String[] args)throws Exception{
  key=new RSAKeyGenerator(2048).keyID("test-key").generate();
  other=new RSAKeyGenerator(2048).keyID("other-key").generate();
  JWKSet jwks=new JWKSet(key.toPublicJWK());
  GoogleTokenVerifier v=verifier(jwks,NOW.plusSeconds(300));
  String good=token(claims());
  ok(SUB.equals(v.verify(good,NONCE,NOW)),"valid signature and claims");
  ok(SUB.equals(v.verify(token(claims().issuer("accounts.google.com")),NONCE,NOW)),"legacy Google issuer");
  reject("wrong nonce",()->v.verify(good,"b".repeat(64),NOW));
  reject("wrong audience",()->v.verify(token(claims().audience("foreign.apps.googleusercontent.com")),NONCE,NOW));
  reject("multiple audiences",()->v.verify(token(claims().audience(List.of(AUD,"foreign.apps.googleusercontent.com"))),NONCE,NOW));
  reject("wrong presenter",()->v.verify(token(claims().claim("azp","foreign.apps.googleusercontent.com")),NONCE,NOW));
  reject("wrong issuer",()->v.verify(token(claims().issuer("https://example.invalid")),NONCE,NOW));
  reject("expired",()->v.verify(token(claims().expirationTime(Date.from(NOW))),NONCE,NOW));
  reject("future issue time",()->v.verify(token(claims().issueTime(Date.from(NOW.plusSeconds(61)))),NONCE,NOW));
  reject("old token",()->v.verify(token(claims().issueTime(Date.from(NOW.minusSeconds(601)))),NONCE,NOW));
  reject("future not-before",()->v.verify(token(claims().notBeforeTime(Date.from(NOW.plusSeconds(1)))),NONCE,NOW));
  reject("long lifetime",()->v.verify(token(claims().expirationTime(Date.from(NOW.plusSeconds(8000)))),NONCE,NOW));
  reject("missing subject",()->v.verify(token(claims().subject(null)),NONCE,NOW));
  reject("invalid subject",()->v.verify(token(claims().subject("a@b.invalid")),NONCE,NOW));
  reject("stale keys",()->verifier(jwks,NOW).verify(good,NONCE,NOW));
  reject("unknown key",()->verifier(new JWKSet(other.toPublicJWK()),NOW.plusSeconds(300)).verify(good,NONCE,NOW));
  reject("wrong signature",()->v.verify(signed(claims().build(),other,new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build()),NONCE,NOW));
  reject("unexpected algorithm",()->v.verify(signed(claims().build(),key,new JWSHeader.Builder(JWSAlgorithm.RS512).keyID("test-key").build()),NONCE,NOW));
  reject("token-provided key URL",()->v.verify(signed(claims().build(),key,new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").jwkURL(java.net.URI.create("https://example.invalid/jwks")).build()),NONCE,NOW));
  reject("duplicate key id",()->verifier(new JWKSet(List.of(key.toPublicJWK(),key.toPublicJWK())),NOW.plusSeconds(300)).verify(good,NONCE,NOW));
  reject("private key set",()->verifier(new JWKSet(key),NOW.plusSeconds(300)).verify(good,NONCE,NOW));
  reject("malformed token",()->v.verify("not.a.token",NONCE,NOW));
  reject("oversize token",()->v.verify("a".repeat(16385),NONCE,NOW));
  IdentityGate gate=new IdentityGate();String challenge=gate.beginLogin(NOW.toEpochMilli());
  String actual=v.verify(token(claims().claim("nonce",challenge)),challenge,NOW);
  ok(gate.acceptVerifiedLogin(actual,challenge,NOW.toEpochMilli())&&!gate.canReadLocal(),"verified identity still locked");
  ok(!gate.acceptVerifiedLogin(actual,challenge,NOW.toEpochMilli()),"replay rejected by gate");
  System.out.println(n+" Google token verification checks passed");
 }
}
