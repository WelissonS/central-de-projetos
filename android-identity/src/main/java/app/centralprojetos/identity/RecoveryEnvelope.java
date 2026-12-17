package app.centralprojetos.identity;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Experimental, in-memory only. Dedicated random recovery secret; never a PIN or Google token. */
final class RecoveryEnvelope {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final byte VERSION = 1;
    private static final byte[] DOMAIN = "central.recovery.envelope:v1".getBytes(StandardCharsets.US_ASCII);
    private static final int NONCE = 12, TAG = 16, KEY = 32;
    enum Destination { EMPTY_CONFIRMED, OCCUPIED, UNKNOWN }

    static byte[] newSecret() {
        byte[] secret = new byte[KEY];
        RANDOM.nextBytes(secret);
        return secret;
    }

    private static byte[] id(String value, int max) {
        if (value == null || !value.matches("[A-Za-z0-9_-]{1," + max + "}"))
            throw new IllegalArgumentException("Recovery identity");
        return value.getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] aad(String subject, String vault) {
        byte[] s = id(subject,255), v = id(vault,128);
        return ByteBuffer.allocate(DOMAIN.length+1+2+s.length+2+v.length)
                .put(DOMAIN).put(VERSION).putShort((short)s.length).put(s)
                .putShort((short)v.length).put(v).array();
    }

    private static Cipher cipher(int mode, byte[] secret, byte[] nonce, byte[] aad)
            throws GeneralSecurityException {
        if (secret == null || secret.length != KEY)
            throw new IllegalArgumentException("Recovery secret required");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode,new SecretKeySpec(secret,"AES"),new GCMParameterSpec(128,nonce));
        cipher.updateAAD(aad);
        return cipher;
    }

    // The subject and vault identifier must be independently obtained from trusted context.
    // The format is version || nonce || encrypted BindingPayload || tag.
    static byte[] seal(BindingPayload binding, String vault, byte[] secret)
            throws GeneralSecurityException {
        byte[] header = aad(binding.subject(),vault);
        byte[] nonce = new byte[NONCE]; RANDOM.nextBytes(nonce);
        byte[] plain = binding.encode();
        try {
            byte[] encrypted = cipher(Cipher.ENCRYPT_MODE,secret,nonce,header).doFinal(plain);
            return ByteBuffer.allocate(1+NONCE+encrypted.length)
                    .put(VERSION).put(nonce).put(encrypted).array();
        } finally { Arrays.fill(plain,(byte)0); }
    }

    // Candidate only. No storage or overwrite API. Caller still needs to verify the full
    // revision chain, fresh trusted identity, and empty destination atomically before import.
    static BindingPayload recoverCandidate(byte[] envelope, byte[] secret,
            String expectedSubject, String expectedVault, Destination destination,
            long revision, byte[] parent, byte[] encryptedRevision) throws GeneralSecurityException {
        if (destination != Destination.EMPTY_CONFIRMED)
            throw new IllegalStateException("Destination not confirmed empty");
        byte[] header = aad(expectedSubject,expectedVault);
        if (envelope == null || envelope.length < 1+NONCE+36+TAG ||
                envelope.length > 1+NONCE+290+TAG || envelope[0] != VERSION)
            throw new IllegalArgumentException("Recovery envelope format");
        byte[] nonce = Arrays.copyOfRange(envelope,1,1+NONCE);
        byte[] plain = cipher(Cipher.DECRYPT_MODE,secret,nonce,header)
                .doFinal(envelope,1+NONCE,envelope.length-1-NONCE);
        BindingPayload candidate = null;
        try {
            candidate = BindingPayload.decode(plain);
            if (!expectedSubject.equals(candidate.subject()))
                throw new GeneralSecurityException("Recovery identity mismatch");
            byte[] verified = candidate.openRevision(revision,parent,encryptedRevision);
            Arrays.fill(verified,(byte)0);
            BindingPayload result = candidate; candidate = null;
            return result;
        } finally {
            Arrays.fill(plain,(byte)0);
            if (candidate != null) candidate.close();
        }
    }
}
