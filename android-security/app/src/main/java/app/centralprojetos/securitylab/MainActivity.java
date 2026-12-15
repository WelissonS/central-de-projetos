package app.centralprojetos.securitylab;

import android.app.Activity;
import android.app.KeyguardManager;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Offline synthetic diagnostic; not a production vault or account login. */
public final class MainActivity extends Activity {
    private static final String ALIAS = "central-security-lab-v1";
    private static final int AUTH = BiometricManager.Authenticators.BIOMETRIC_STRONG
        | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
    private static final byte[] AAD = "central-security-lab-v1:synthetic".getBytes(StandardCharsets.UTF_8);
    private static final byte[] MARKER = "CENTRAL-SYNTHETIC-TEST-ONLY".getBytes(StandardCharsets.UTF_8);
    private AtomicFile file;
    private TextView status;
    private Button action;
    private CancellationSignal signal;
    private long generation;
    private boolean active;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        file = new AtomicFile(new File(getNoBackupFilesDir(), "synthetic.enc"));
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad,pad,pad,pad);
        layout.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars());
            v.setPadding(pad+bars.left,pad+bars.top,pad+bars.right,pad+bars.bottom);
            return insets;
        });
        TextView heading = new TextView(this);
        heading.setText("CENTRAL DE PROJETOS — Segurança");
        heading.setTextSize(24);
        layout.addView(heading);
        TextView detail = new TextView(this);
        detail.setText("Laboratório offline. Apenas um registro fictício. Sem conta Google, Drive ou dados reais.");
        layout.addView(detail);
        status = new TextView(this);
        status.setTextSize(18);
        layout.addView(status);
        action = new Button(this);
        action.setText("Autenticar e testar");
        action.setOnClickListener(v->startTest());
        layout.addView(action);
        Button lock = new Button(this);
        lock.setText("Bloquear");
        lock.setOnClickListener(v->lockNow());
        layout.addView(lock);
        setContentView(layout);
        status.setText("Bloqueado. Nenhum acesso autorizado.");
    }

    private void lockNow() {
        generation++;
        active=false;
        CancellationSignal old=signal;
        signal=null;
        if(old!=null)old.cancel();
        action.setEnabled(true);
        status.setText("Bloqueado. Nenhum acesso autorizado.");
    }
    @Override protected void onStop(){lockNow();super.onStop();}
    @Override protected void onDestroy(){lockNow();super.onDestroy();}

    private SecretKey getKey(boolean existing) throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if(store.containsAlias(ALIAS)) {
            java.security.Key key=store.getKey(ALIAS,null);
            if(!(key instanceof SecretKey))throw new java.security.KeyStoreException();
            return (SecretKey)key;
        }
        if(existing)throw new java.security.KeyStoreException("Existing ciphertext, key missing");
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG|KeyProperties.AUTH_DEVICE_CREDENTIAL)
            .build());
        return gen.generateKey();
    }
    private byte[] readRecord() throws Exception {
        // AtomicFile recovers an interrupted write. Limit reads before allocation.
        try(java.io.FileInputStream in=file.openRead()) {
            byte[] buf=new byte[128];
            int total=0,n;
            while(total<buf.length&&(n=in.read(buf,total,buf.length-total))!=-1)total+=n;
            if(total!=12+MARKER.length+16 || in.read()!=-1)throw new java.io.IOException("Invalid size");
            return Arrays.copyOf(buf,total);
        }
    }
    private void writeRecord(byte[] bytes) throws Exception {
        FileOutputStream out=file.startWrite();
        try {out.write(bytes);file.finishWrite(out);}
        catch(Exception e){file.failWrite(out);throw e;}
    }
    private void startTest() {
        if(active)return;
        KeyguardManager km=getSystemService(KeyguardManager.class);
        BiometricManager bm=getSystemService(BiometricManager.class);
        if(km==null||!km.isDeviceSecure()||bm==null||bm.canAuthenticate(AUTH)!=BiometricManager.BIOMETRIC_SUCCESS){
            status.setText("Indisponível. Configure um bloqueio seguro do Android. Não há acesso alternativo.");
            return;
        }
        try {
            // AtomicFile.exists() is not in the public Android SDK.
            // Treat unfinished/legacy writes as existing so we fail closed.
            File base=file.getBaseFile();
            final boolean existing=base.exists()||new File(base.getPath()+".bak").exists()
                ||new File(base.getPath()+".new").exists();
            final byte[] record=existing?readRecord():null;
            final SecretKey key=getKey(existing);
            final Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            if(existing)cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Arrays.copyOf(record,12)));
            else cipher.init(Cipher.ENCRYPT_MODE,key);
            final long id=++generation;
            active=true;action.setEnabled(false);
            status.setText("Aguardando autenticação do Android.");
            signal=new CancellationSignal();
            new BiometricPrompt.Builder(this)
                .setTitle("Desbloquear a Central — teste")
                .setSubtitle("Use biometria forte ou a credencial do aparelho")
                .setAllowedAuthenticators(AUTH)
                .build().authenticate(new BiometricPrompt.CryptoObject(cipher),signal,getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback(){
                        @Override public void onAuthenticationError(int error,CharSequence message){
                            if(id!=generation||!active)return;
                            lockNow();
                            status.setText("Bloqueado. Autenticação cancelada ou indisponível.");
                        }
                        @Override public void onAuthenticationFailed(){
                            if(id==generation&&active)status.setText("Não autenticado. Tente pelo diálogo do Android.");
                        }
                        @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
                            if(id!=generation||!active||isFinishing()||isDestroyed())return;
                            active=false;signal=null;action.setEnabled(true);
                            byte[] plaintext=null;
                            try {
                                Cipher authorized=result.getCryptoObject()==null?null:result.getCryptoObject().getCipher();
                                if(authorized==null)throw new java.security.GeneralSecurityException();
                                authorized.updateAAD(AAD);
                                if(existing){
                                    plaintext=authorized.doFinal(record,12,record.length-12);
                                    if(!MessageDigest.isEqual(plaintext,MARKER))throw new java.security.GeneralSecurityException();
                                    status.setText("APROVADO: autenticação e leitura do registro cifrado anterior. Bloqueado novamente.");
                                }else{
                                    byte[] ciphertext=authorized.doFinal(MARKER);
                                    byte[] iv=authorized.getIV();
                                    if(iv==null||iv.length!=12)throw new java.security.GeneralSecurityException();
                                    byte[] packed=Arrays.copyOf(iv,iv.length+ciphertext.length);
                                    System.arraycopy(ciphertext,0,packed,iv.length,ciphertext.length);
                                    writeRecord(packed);
                                    status.setText("APROVADO: autenticação e gravação cifrada fictícia. Bloqueado novamente.");
                                }
                            }catch(Exception e){
                                status.setText("Bloqueado. Falha criptográfica; registro preservado. Não recriar chave automaticamente.");
                            }finally{if(plaintext!=null)Arrays.fill(plaintext,(byte)0);}
                        }
                    });
        }catch(Exception e){
            lockNow();
            status.setText("Bloqueado. Chave ou registro indisponível; nenhum dado foi apagado.");
        }
    }
}
