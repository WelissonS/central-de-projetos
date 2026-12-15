package app.centralprojetos.identity;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jwt.SignedJWT;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import javax.net.ssl.HttpsURLConnection;

/** In-memory, bounded JWKS cache. Never accepts a URL from a token.
 * Synchronous: invoke only off the UI thread. No token is sent in this request. */
public final class GooglePublicKeys {
    private static final String ENDPOINT="https://www.googleapis.com/oauth2/v3/certs";
    private static final int MAX_BYTES=65536;
    private static final long MAX_AGE=86400, REFRESH_GAP=60;
    interface Fetcher { Response fetch() throws Exception; }
    static final class Response {
        final byte[] bytes; final String cacheControl,age;
        Response(byte[] b,String c,String a){bytes=b;cacheControl=c;age=a;}
    }
    private final Fetcher fetcher;
    private JWKSet keys;
    private Instant acquired,expires,lastAttempt;
    public GooglePublicKeys(){this(GooglePublicKeys::fetchOfficial);}
    // Test seam, package-private: application code uses the fixed HTTPS endpoint.
    GooglePublicKeys(Fetcher fetcher){this.fetcher=java.util.Objects.requireNonNull(fetcher);}
    private static Response fetchOfficial() throws Exception {
        HttpsURLConnection c=(HttpsURLConnection)new URL(ENDPOINT).openConnection();
        try {
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            c.setConnectTimeout(10000);c.setReadTimeout(10000);
            c.setRequestMethod("GET");
            c.setRequestProperty("Accept","application/json");
            c.setRequestProperty("Accept-Encoding","identity");
            if(c.getResponseCode()!=200)throw rejected();
            String type=c.getContentType();
            if(type==null||!type.split(";",2)[0].trim().equalsIgnoreCase("application/json")
                ||c.getContentLengthLong()>MAX_BYTES)throw rejected();
            String encoding=c.getContentEncoding();
            if(encoding!=null&&!encoding.equalsIgnoreCase("identity"))throw rejected();
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            try(InputStream in=c.getInputStream()){
                byte[] b=new byte[4096];int n;
                long deadline=System.nanoTime()+20_000_000_000L;
                while((n=in.read(b))!=-1){
                    if(System.nanoTime()-deadline>=0||out.size()+n>MAX_BYTES)throw rejected();
                    out.write(b,0,n);
                }
            }
            return new Response(out.toByteArray(),c.getHeaderField("Cache-Control"),c.getHeaderField("Age"));
        }finally{c.disconnect();}
    }
    static long lifetime(String cc,String age){
        if(cc==null||cc.length()>2048)throw rejected();
        Long max=null;
        for(String raw:cc.split(",")){
            String s=raw.trim().toLowerCase(Locale.ROOT);
            if(s.equals("no-store")||s.equals("no-cache")||s.startsWith("no-cache="))throw rejected();
            if(s.startsWith("max-age=")){
                String v=s.substring(8);
                if(max!=null||!v.matches("[0-9]{1,9}"))throw rejected();
                max=Long.parseLong(v);
            }
        }
        if(max==null)throw rejected();
        long elapsed=0;
        if(age!=null){
            if(!age.matches("[0-9]{1,9}"))throw rejected();
            elapsed=Long.parseLong(age);
        }
        long remaining=Math.min(MAX_AGE,max-elapsed);
        if(remaining<=0)throw rejected();
        return remaining;
    }
    private static JWKSet parse(byte[] bytes) throws Exception {
        if(bytes==null||bytes.length==0||bytes.length>MAX_BYTES)throw rejected();
        String json=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        JWKSet set=JWKSet.parse(json);
        if(set.getKeys().isEmpty()||set.getKeys().size()>16)throw rejected();
        Set<String> ids=new HashSet<>();
        for(JWK k:set.getKeys()){
            if(!(k instanceof RSAKey)||k.isPrivate()||k.getKeyID()==null||!k.getKeyID().matches("[A-Za-z0-9_-]{1,128}")
                ||!ids.add(k.getKeyID())||((RSAKey)k).size()<2048||((RSAKey)k).size()>4096
                ||(k.getKeyUse()!=null&&!KeyUse.SIGNATURE.equals(k.getKeyUse()))
                ||(k.getAlgorithm()!=null&&!JWSAlgorithm.RS256.equals(k.getAlgorithm())))throw rejected();
        }
        return set;
    }
    private static SecurityException rejected(){return new SecurityException("Google public keys unavailable or invalid");}
    private boolean valid(Instant now){return keys!=null&&!now.isBefore(acquired)&&now.isBefore(expires);}
    private boolean contains(String kid){return keys.getKeys().stream().anyMatch(k->kid.equals(k.getKeyID()));}
    /** Return verified subject only; freshness and identity policy remain independent. */
    public synchronized String verify(String token,String nonce,String audience,Set<String> presenters,Instant now) throws Exception {
        if(token==null||token.length()>16384||!token.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+")
            ||nonce==null||!nonce.matches("[a-f0-9]{64}")||now==null)throw rejected();
        var h=SignedJWT.parse(token).getHeader();
        String kid=h.getKeyID();
        if(!JWSAlgorithm.RS256.equals(h.getAlgorithm())||kid==null||!kid.matches("[A-Za-z0-9_-]{1,128}")
            ||!Set.of("alg","kid","typ").containsAll(h.getIncludedParams()))throw rejected();
        if(!valid(now)||!contains(kid)){
            if(lastAttempt!=null&&(now.isBefore(lastAttempt)||now.isBefore(lastAttempt.plusSeconds(REFRESH_GAP))))throw rejected();
            lastAttempt=now;
            long start=System.nanoTime();
            Response r=fetcher.fetch();
            long seconds=lifetime(r.cacheControl,r.age);
            JWKSet next=parse(r.bytes);
            long elapsed=Math.max(0,(System.nanoTime()-start+999_999_999L)/1_000_000_000L);
            if(elapsed>=seconds)throw rejected();
            keys=next;acquired=now;expires=now.plusSeconds(seconds-elapsed);
            if(!contains(kid))throw rejected();
        }
        // Bad signature with known kid does not trigger further HTTP requests.
        return new GoogleTokenVerifier(audience,presenters,keys,expires).verify(token,nonce,now);
    }
}
