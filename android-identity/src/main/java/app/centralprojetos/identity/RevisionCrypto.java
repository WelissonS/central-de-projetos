package app.centralprojetos.identity;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Local revision format only. Never use the device PIN or OAuth token as a key. */
final class RevisionCrypto {
    static final int MAX_PLAIN=256*1024;
    static final int MAX_PACKED=MAX_PLAIN+28;
    static final int MAX_REVISIONS=64;
    private static final SecureRandom RANDOM=new SecureRandom();
    private static final byte[] DOMAIN="central.local.revision:v1".getBytes(StandardCharsets.US_ASCII);
    private static byte[] aad(String subject,long rev,byte[] parent){
        if(subject==null||!subject.matches("[A-Za-z0-9_-]{1,255}")||rev<1||rev>MAX_REVISIONS||parent==null||parent.length!=32)
            throw new IllegalArgumentException("Revision identity");
        byte[] id=subject.getBytes(StandardCharsets.US_ASCII);
        return ByteBuffer.allocate(DOMAIN.length+2+id.length+8+32).put(DOMAIN).putShort((short)id.length).put(id).putLong(rev).put(parent).array();
    }
    static byte[] seal(byte[] key,String subject,long rev,byte[] parent,byte[] plain)throws GeneralSecurityException{
        if(key==null||key.length!=32||plain==null||plain.length<1||plain.length>MAX_PLAIN)throw new IllegalArgumentException("Revision size");
        byte[] iv=new byte[12];RANDOM.nextBytes(iv);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        cipher.updateAAD(aad(subject,rev,parent));
        byte[] encrypted=cipher.doFinal(plain);
        return ByteBuffer.allocate(iv.length+encrypted.length).put(iv).put(encrypted).array();
    }
    static byte[] open(byte[] key,String subject,long rev,byte[] parent,byte[] packed)throws GeneralSecurityException{
        if(key==null||key.length!=32||packed==null||packed.length<29||packed.length>MAX_PACKED)throw new IllegalArgumentException("Revision size");
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,Arrays.copyOf(packed,12)));
        cipher.updateAAD(aad(subject,rev,parent));
        return cipher.doFinal(packed,12,packed.length-12);
    }
    static byte[] digest(byte[] packed)throws GeneralSecurityException{return MessageDigest.getInstance("SHA-256").digest(packed);}
}
