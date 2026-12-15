package app.centralprojetos.identity;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.jwt.JWTClaimsSet;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Date;
import java.util.Set;

/** Isolated verifier. Trusted JWKS acquisition and Android integration are separate.
 * Never accept a key set or expected audience supplied by the token or WebView. */
public final class GoogleTokenVerifier {
    private final String audience;
    private final Set<String> presenters;
    private final JWKSet keys;
    private final Instant keysExpire;
    private static boolean clientId(String s){
        return s!=null&&s.length()<=255&&s.matches("[A-Za-z0-9_-]+\\.apps\\.googleusercontent\\.com");
    }
    public GoogleTokenVerifier(String audience, Set<String> presenters, JWKSet keys, Instant keysExpire) {
        if(!clientId(audience)||presenters==null||presenters.isEmpty()||presenters.size()>8
            ||!presenters.stream().allMatch(GoogleTokenVerifier::clientId)||keys==null
            ||keys.getKeys().isEmpty()||keys.getKeys().size()>16||keysExpire==null)throw new IllegalArgumentException("configuration");
        this.audience=audience;this.presenters=Set.copyOf(presenters);this.keys=keys;this.keysExpire=keysExpire;
    }
    public String verify(String token,String nonce,Instant now) throws Exception {
        if(token==null||token.length()>16384||!token.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")
            ||nonce==null||!nonce.matches("[a-f0-9]{64}")||now==null||!now.isBefore(keysExpire))throw rejected();
        SignedJWT jwt=SignedJWT.parse(token);
        var h=jwt.getHeader();
        if(!JWSAlgorithm.RS256.equals(h.getAlgorithm())||h.getKeyID()==null||!h.getKeyID().matches("[A-Za-z0-9_-]{1,128}")
            ||!Set.of("alg","kid","typ").containsAll(h.getIncludedParams())
            ||(h.getType()!=null&&!"JWT".equals(h.getType().toString())))throw rejected();
        RSAKey selected=null;
        for(JWK key:keys.getKeys()){
            if(!h.getKeyID().equals(key.getKeyID()))continue;
            if(selected!=null||!(key instanceof RSAKey)||key.isPrivate())throw rejected();
            selected=(RSAKey)key;
        }
        if(selected==null||selected.size()<2048||selected.size()>4096
            ||(selected.getKeyUse()!=null&&!KeyUse.SIGNATURE.equals(selected.getKeyUse()))
            ||(selected.getAlgorithm()!=null&&!JWSAlgorithm.RS256.equals(selected.getAlgorithm()))
            ||(selected.getKeyOperations()!=null&&!selected.getKeyOperations().contains(com.nimbusds.jose.jwk.KeyOperation.VERIFY))
            ||!jwt.verify(new RSASSAVerifier(selected.toRSAPublicKey())))throw rejected();
        JWTClaimsSet c=jwt.getJWTClaimsSet();
        if(!Set.of("accounts.google.com","https://accounts.google.com").contains(c.getIssuer())
            ||c.getAudience()==null||c.getAudience().size()!=1||!audience.equals(c.getAudience().get(0)))throw rejected();
        String azp=c.getStringClaim("azp");
        if(c.getClaims().containsKey("azp")&&(azp==null||!presenters.contains(azp)))throw rejected();
        Date exp=c.getExpirationTime(),iat=c.getIssueTime(),nbf=c.getNotBeforeTime();
        if(exp==null||iat==null||!now.isBefore(exp.toInstant())||iat.toInstant().isAfter(now.plusSeconds(60))
            ||iat.toInstant().isBefore(now.minusSeconds(600))||!exp.after(iat)
            ||exp.toInstant().isAfter(iat.toInstant().plusSeconds(7200))
            ||(nbf!=null&&nbf.toInstant().isAfter(now)))throw rejected();
        String actual=c.getStringClaim("nonce"),sub=c.getSubject();
        if(actual==null||!MessageDigest.isEqual(nonce.getBytes(StandardCharsets.US_ASCII),actual.getBytes(StandardCharsets.UTF_8))
            ||sub==null||!sub.matches("[A-Za-z0-9_-]{1,255}"))throw rejected();
        return sub;
    }
    private static SecurityException rejected(){return new SecurityException("Identity verification failed");}
}
