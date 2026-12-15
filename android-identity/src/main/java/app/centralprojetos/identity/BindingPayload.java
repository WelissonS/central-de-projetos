package app.centralprojetos.identity;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;

/** Internal authenticated plaintext format. Never write these bytes directly to disk. */
final class BindingPayload implements AutoCloseable {
    private final String subject;
    private final byte[] key;
    private boolean closed;
    private BindingPayload(String subject,byte[] key){
        if(subject==null||!subject.matches("[A-Za-z0-9_-]{1,255}")||key==null||key.length!=32)
            throw new IllegalArgumentException("Binding format");
        this.subject=subject;this.key=key.clone();
    }
    static BindingPayload generate(String subject){
        byte[] key=new byte[32];new SecureRandom().nextBytes(key);
        try{return new BindingPayload(subject,key);}finally{Arrays.fill(key,(byte)0);}
    }
    String subject(){check();return subject;}
    byte[] encode(){
        check();
        byte[] id=subject.getBytes(StandardCharsets.US_ASCII);
        return ByteBuffer.allocate(3+id.length+32).put((byte)1).putShort((short)id.length).put(id).put(key).array();
    }
    static BindingPayload decode(byte[] bytes){
        if(bytes==null||bytes.length<36||bytes.length>290)throw new IllegalArgumentException("Binding format");
        ByteBuffer in=ByteBuffer.wrap(bytes);
        if(in.get()!=1)throw new IllegalArgumentException("Binding version");
        int size=Short.toUnsignedInt(in.getShort());
        if(size<1||size>255||in.remaining()!=size+32)throw new IllegalArgumentException("Binding length");
        byte[] id=new byte[size],key=new byte[32];in.get(id);in.get(key);
        try{return new BindingPayload(new String(id,StandardCharsets.US_ASCII),key);}
        finally{Arrays.fill(key,(byte)0);}
    }
    byte[] sealRevision(long revision,byte[] parent,byte[] plain)throws java.security.GeneralSecurityException{
        check();return RevisionCrypto.seal(key,subject,revision,parent,plain);
    }
    byte[] openRevision(long revision,byte[] parent,byte[] packed)throws java.security.GeneralSecurityException{
        check();return RevisionCrypto.open(key,subject,revision,parent,packed);
    }
    private void check(){if(closed)throw new IllegalStateException("Binding closed");}
    @Override public void close(){Arrays.fill(key,(byte)0);closed=true;}
}
