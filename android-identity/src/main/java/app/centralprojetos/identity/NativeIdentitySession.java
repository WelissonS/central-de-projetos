package app.centralprojetos.identity;

import android.app.Activity;
import android.app.KeyguardManager;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.os.Looper;
import android.os.SystemClock;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Android foundation, not wired to an Activity yet. All public calls on main thread.
 * Host must use trusted build configuration, FLAG_SECURE, lock on leaving protected UI,
 * and close on destruction. No Drive authorization or token persistence here. */
public final class NativeIdentitySession implements AutoCloseable {
    public enum State { LOCKED, GOOGLE_REQUIRED, VERIFYING, BIOMETRIC_REQUIRED, LOADING_LOCAL, UNLOCKED, UNAVAILABLE, FAILED }
    private static final int AUTH=BiometricManager.Authenticators.BIOMETRIC_STRONG|BiometricManager.Authenticators.DEVICE_CREDENTIAL;
    private static final String ALIAS="central.identity.binding.v1";
    private static final byte[] AAD="central.identity.binding:v1".getBytes(StandardCharsets.US_ASCII);
    private final Activity activity;
    private final String audience;
    private final Set<String> presenters;
    private final AtomicFile file;
    private final Runnable changed;
    private final GooglePublicKeys publicKeys=new GooglePublicKeys();
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private IdentityGate gate=new IdentityGate();
    private State state=State.LOCKED;
    private BindingPayload pending;
    private final ExecutorService ioWorker=Executors.newSingleThreadExecutor();
    private final LocalIoQueue<LocalResources> io;
    private LocalSnapshot visibleSnapshot;
    private static final class LocalResources implements LocalIoQueue.Resource {
        final File dir; final BindingPayload binding; NativeRevisionStore store;
        LocalResources(File dir,BindingPayload binding){this.dir=dir;this.binding=binding;}
        @Override public void open()throws Exception{store=new NativeRevisionStore(dir,binding);}
        @Override public void close(){try{if(store!=null)store.close();}finally{binding.close();}}
    }
    private CancellationSignal signal;
    private Future<?> verification;
    private long generation;
    private boolean closed;

    public NativeIdentitySession(Activity activity,String audience,Set<String> presenters,Runnable changed){
        this.activity=java.util.Objects.requireNonNull(activity);
        this.audience=audience;
        this.presenters=Set.copyOf(presenters);
        this.changed=java.util.Objects.requireNonNull(changed);
        io=new LocalIoQueue<>(ioWorker,activity.getMainExecutor());
        file=new AtomicFile(new File(activity.getNoBackupFilesDir(),"central-binding-v1.enc"));
    }
    private void main(){if(Looper.myLooper()!=Looper.getMainLooper())throw new IllegalStateException("Main thread required");}
    private boolean alive(long id){return !closed&&id==generation&&!activity.isFinishing()&&!activity.isDestroyed();}
    private void show(State next){state=next;changed.run();}
    public State state(){main();return state;}
    public boolean hasBinding(){
        main();File f=file.getBaseFile();
        return f.exists()||new File(f.getPath()+".bak").exists()||new File(f.getPath()+".new").exists();
    }
    public boolean isUnlocked(){main();return !closed&&state==State.UNLOCKED&&io.ready()&&gate.canReadLocal();}
    private boolean configured(){
        return audience!=null&&audience.matches("[A-Za-z0-9_-]{1,200}\\.apps\\.googleusercontent\\.com")
            &&!presenters.isEmpty()&&presenters.size()<=8&&presenters.stream().allMatch(s->s.matches("[A-Za-z0-9_-]{1,200}\\.apps\\.googleusercontent\\.com"));
    }
    private boolean deviceReady(){
        KeyguardManager km=activity.getSystemService(KeyguardManager.class);
        BiometricManager bm=activity.getSystemService(BiometricManager.class);
        return km!=null&&km.isDeviceSecure()&&bm!=null&&bm.canAuthenticate(AUTH)==BiometricManager.BIOMETRIC_SUCCESS;
    }
    private void clear(){
        generation++;
        CancellationSignal s=signal;signal=null;if(s!=null)s.cancel();
        Future<?> f=verification;verification=null;if(f!=null)f.cancel(true);
        if(pending!=null){pending.close();pending=null;}
        clearVisibleSnapshot();
        io.invalidate();
        gate.lock();gate=new IdentityGate();
    }
    public void lock(){main();if(!closed){clear();show(State.LOCKED);}}
    private void fail(State status){clear();show(status);}
    /** Initial binding only. Never replaces an existing account or record. */
    public void beginEnrollment(){
        main();if(closed)return;
        clear();
        if(!io.idle()||hasBinding()||NativeRevisionStore.exists(activity.getNoBackupFilesDir())||!configured()||!deviceReady()){show(State.UNAVAILABLE);return;}
        long id=generation;
        String nonce=gate.beginLogin(SystemClock.elapsedRealtime());
        signal=new CancellationSignal();
        show(State.GOOGLE_REQUIRED);
        if(!alive(id))return;
        try{
            GoogleNativeAdapter.requestIdentity(activity,audience,nonce,signal,token->{
                if(!alive(id))return;
                show(State.VERIFYING);
                if(!alive(id))return;
                verification=worker.submit(()->{
                    String subject=null;
                    try{subject=publicKeys.verify(token,nonce,audience,presenters,Instant.now());}
                    catch(Exception ignored){} // no raw token, account or provider error logged
                    final String verified=subject;
                    activity.getMainExecutor().execute(()->{
                        if(!alive(id))return;
                        verification=null;signal=null;
                        if(verified==null||hasBinding()||NativeRevisionStore.exists(activity.getNoBackupFilesDir())||!gate.acceptVerifiedLogin(verified,nonce,SystemClock.elapsedRealtime())){
                            fail(State.FAILED);return;
                        }
                        try{pending=BindingPayload.generate(verified);prompt(id,true);}
                        catch(Exception e){fail(State.FAILED);}
                    });
                });
            },()->{if(alive(id))fail(State.FAILED);});
        }catch(RuntimeException e){fail(State.FAILED);}
    }
    /** Existing identity: no network or OAuth required to unlock local data. */
    public void unlockLocal(){
        main();if(closed)return;clear();
        if(!io.idle()||!hasBinding()||!deviceReady()){show(State.UNAVAILABLE);return;}
        try{prompt(generation,false);}catch(Exception e){fail(State.FAILED);}
    }
    private SecretKey key(boolean existing)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(ALIAS)){
            java.security.Key k=ks.getKey(ALIAS,null);
            if(!(k instanceof SecretKey))throw new SecurityException("Binding key");
            return (SecretKey)k;
        }
        if(existing)throw new SecurityException("Binding key missing");
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG|KeyProperties.AUTH_DEVICE_CREDENTIAL).build());
        return gen.generateKey();
    }
    private byte[] read()throws Exception{
        try(InputStream in=file.openRead()){
            byte[] b=new byte[319];int size=0,n;
            while(size<b.length&&(n=in.read(b,size,b.length-size))!=-1)size+=n;
            if(size<64||size>318||in.read()!=-1)throw new SecurityException("Binding size");
            return Arrays.copyOf(b,size);
        }
    }
    private void writeNew(byte[] packed)throws Exception{
        if(hasBinding())throw new SecurityException("Binding already exists");
        FileOutputStream out=file.startWrite();
        try{out.write(packed);file.finishWrite(out);}
        catch(Exception e){file.failWrite(out);throw e;}
        if(!MessageDigest.isEqual(packed,read()))throw new SecurityException("Binding commit");
    }
    private void prompt(long id,boolean enroll)throws Exception{
        if(!alive(id)||!deviceReady())throw new SecurityException("Device authentication unavailable");
        byte[] record=enroll?null:read();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        SecretKey k=key(!enroll);
        if(enroll)cipher.init(Cipher.ENCRYPT_MODE,k);
        else cipher.init(Cipher.DECRYPT_MODE,k,new GCMParameterSpec(128,Arrays.copyOf(record,12)));
        signal=new CancellationSignal();show(State.BIOMETRIC_REQUIRED);
        if(!alive(id))return;
        new BiometricPrompt.Builder(activity).setTitle("Desbloquear a Central")
            .setSubtitle("Confirme com a segurança do aparelho").setAllowedAuthenticators(AUTH).build()
            .authenticate(new BiometricPrompt.CryptoObject(cipher),signal,activity.getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
                @Override public void onAuthenticationError(int error,CharSequence message){if(alive(id))fail(State.LOCKED);}
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
                    if(!alive(id))return;
                    signal=null;byte[] plaintext=null;BindingPayload decoded=null;
                    try{
                        Cipher authorized=result.getCryptoObject()==null?null:result.getCryptoObject().getCipher();
                        if(authorized==null)throw new SecurityException("Crypto authentication");
                        authorized.updateAAD(AAD);
                        if(enroll){
                            if(pending==null||hasBinding()||NativeRevisionStore.exists(activity.getNoBackupFilesDir()))throw new SecurityException("Enrollment changed");
                            plaintext=pending.encode();
                            byte[] encrypted=authorized.doFinal(plaintext),iv=authorized.getIV();
                            if(iv==null||iv.length!=12)throw new SecurityException("Binding IV");
                            byte[] packed=Arrays.copyOf(iv,iv.length+encrypted.length);
                            System.arraycopy(encrypted,0,packed,iv.length,encrypted.length);
                            writeNew(packed);
                            // Require the same decrypt/authentication path on first and later unlocks.
                            clear();show(State.LOCKED);return;
                        }
                        plaintext=authorized.doFinal(record,12,record.length-12);
                        decoded=BindingPayload.decode(plaintext);
                        if(!gate.restoreVerifiedBinding(decoded.subject())||!gate.unlockAfterVerifiedDeviceCrypto(decoded.subject()))
                            throw new SecurityException("Binding identity");
                        LocalResources resource=new LocalResources(activity.getNoBackupFilesDir(),decoded);
                        if(!io.begin(resource,(unused,ok)->{
                            if(!alive(id)){io.invalidate();return;}
                            if(!ok){fail(State.FAILED);return;}
                            show(State.UNLOCKED);
                        }))throw new SecurityException("Local worker busy");
                        decoded=null; // Ownership transferred to worker; closes after queued operations.
                        show(State.LOADING_LOCAL);
                    }catch(Exception e){fail(State.FAILED);}
                    finally{if(plaintext!=null)Arrays.fill(plaintext,(byte)0);if(decoded!=null)decoded.close();}
                }
            });
    }
    /** Native-only asynchronous API. Callbacks execute on the main thread.
     * At most one outstanding operation; on lock no stale callback is delivered.
     * A transaction already started may commit; reload its state after unlocking. */
    public interface LocalResult<T>{void completed(T result,boolean success);}
    public static final class LocalSnapshot implements AutoCloseable{
        public final long revision;
        private byte[] bytes;
        private LocalSnapshot(long revision,byte[] bytes){this.revision=revision;this.bytes=bytes;}
        public synchronized byte[] copyBytes(){if(bytes==null)throw new IllegalStateException("Snapshot closed");return bytes.clone();}
        @Override public synchronized void close(){if(bytes!=null){Arrays.fill(bytes,(byte)0);bytes=null;}}
    }
    private void clearVisibleSnapshot(){if(visibleSnapshot!=null){visibleSnapshot.close();visibleSnapshot=null;}}
    public boolean isLocalBusy(){main();return !io.idle()&&!io.available();}
    public boolean readLocalAsync(LocalResult<LocalSnapshot> callback){
        main();java.util.Objects.requireNonNull(callback);
        if(!isUnlocked()||!io.available())return false;
        long id=generation;
        clearVisibleSnapshot();
        return io.submit(resource->{
            try(NativeRevisionStore.Row row=resource.store.latest()){
                return row==null?null:new LocalSnapshot(row.rev,row.plain.clone());
            }
        },()->{},(value,ok)->{
            if(!alive(id)||!isUnlocked()){if(value!=null)value.close();return;}
            visibleSnapshot=value;
            try{callback.completed(value,ok);}catch(RuntimeException e){fail(State.FAILED);}
        });
    }
    /** Authenticated revision count and ciphertext bytes; not free disk space. */
    public boolean storageStatusAsync(LocalResult<LocalStorageStatus> callback){
        main();java.util.Objects.requireNonNull(callback);
        if(!isUnlocked()||!io.available())return false;
        long id=generation;
        return io.submit(resource->resource.store.storageStatus(),()->{},(value,ok)->{
            if(!alive(id)||!isUnlocked())return;
            try{callback.completed(value,ok);}catch(RuntimeException e){fail(State.FAILED);}
        });
    }
    public boolean saveLocalAsync(long expectedRevision,byte[] snapshot,LocalResult<Long> callback){
        main();java.util.Objects.requireNonNull(callback);
        if(!isUnlocked()||!io.available())return false;
        if(expectedRevision<0||expectedRevision>=RevisionCrypto.MAX_REVISIONS||snapshot==null||snapshot.length<1||snapshot.length>RevisionCrypto.MAX_PLAIN)
            throw new IllegalArgumentException("Revision limit");
        long id=generation;
        byte[] owned=snapshot.clone();
        boolean accepted=io.submit(resource->resource.store.append(expectedRevision,owned),
            ()->Arrays.fill(owned,(byte)0),(value,ok)->{
                if(!alive(id)||!isUnlocked())return;
                if(ok)clearVisibleSnapshot();
                try{callback.completed(value,ok);}catch(RuntimeException e){fail(State.FAILED);}
            });
        if(!accepted)Arrays.fill(owned,(byte)0);
        return accepted;
    }
    @Override public void close(){
        main();if(!closed){closed=true;clear();worker.shutdownNow();ioWorker.shutdown();state=State.LOCKED;}
    }
}
