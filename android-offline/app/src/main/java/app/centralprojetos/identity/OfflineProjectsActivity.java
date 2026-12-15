package app.centralprojetos.identity;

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
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Distinct, offline-only fixture. Not a Google sign-in or a production account. */
public final class OfflineProjectsActivity extends Activity {
    private static final String SUBJECT="synthetic-offline-lab";
    private static final String ALIAS="central.offline.fixture.v1";
    private static final int AUTH=BiometricManager.Authenticators.BIOMETRIC_STRONG|BiometricManager.Authenticators.DEVICE_CREDENTIAL;
    private static final byte[] AAD="central.offline.fixture:v1".getBytes(StandardCharsets.US_ASCII);
    private AtomicFile file;
    private LinearLayout root,protectedPanel,projects;
    private TextView status,summary;
    private Button unlock,add;
    private BindingPayload binding;
    private NativeRevisionStore store;
    private TestProjects model;
    private CancellationSignal signal;
    private long generation,revision;
    private boolean active;
    private final String[] stages={"Planejado","Em desenvolvimento","Concluído"};

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        file=new AtomicFile(new File(getNoBackupFilesDir(),"fixture-binding.enc"));
        ScrollView scroll=new ScrollView(this);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(20*getResources().getDisplayMetrics().density);
        root.setPadding(pad,pad,pad,pad);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars());
            root.setPadding(pad+bars.left,pad+bars.top,pad+bars.right,pad+bars.bottom);return insets;
        });
        scroll.addView(root);
        TextView title=text("CENTRAL DE PROJETOS",24);root.addView(title);
        root.addView(text("PRÉVIA NATIVA 0.2.0 • SOMENTE TESTE",16));
        root.addView(text("Modo offline fictício. Sem login Google ou Drive. Nenhum dado real; projetos de exemplo gerados automaticamente.",15));
        status=text("",18);root.addView(status);
        unlock=button("Autenticar",()->authenticate());root.addView(unlock);
        root.addView(button("Bloquear",()->lock("Bloqueado. Nenhum acesso autorizado.")));
        protectedPanel=new LinearLayout(this);protectedPanel.setOrientation(LinearLayout.VERTICAL);
        summary=text("",18);protectedPanel.addView(summary);
        add=button("Adicionar projeto fictício",()->change(-1));protectedPanel.addView(add);
        projects=new LinearLayout(this);projects.setOrientation(LinearLayout.VERTICAL);protectedPanel.addView(projects);
        root.addView(protectedPanel);setContentView(scroll);
        lock("Bloqueado. Nenhum acesso autorizado.");
    }
    private TextView text(String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setPadding(0,8,0,8);t.setSaveEnabled(false);return t;}
    private Button button(String label,Runnable click){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->click.run());b.setSaveEnabled(false);return b;}
    private boolean hasBinding(){
        File f=file.getBaseFile();return f.exists()||new File(f.getPath()+".bak").exists()||new File(f.getPath()+".new").exists();
    }
    private void lock(String message){
        generation++;active=false;
        CancellationSignal old=signal;signal=null;if(old!=null)old.cancel();
        if(store!=null){try{store.close();}catch(RuntimeException ignored){}finally{store=null;}}
        if(binding!=null){binding.close();binding=null;}
        model=null;revision=0;
        projects.removeAllViews();summary.setText("");protectedPanel.setVisibility(android.view.View.GONE);
        unlock.setEnabled(true);unlock.setText(hasBinding()?"Desbloquear com biometria":"Ativar teste com biometria");
        status.setText(message);
    }
    @Override protected void onStop(){lock("Bloqueado. Nenhum acesso autorizado.");super.onStop();}
    @Override protected void onDestroy(){lock("Bloqueado.");super.onDestroy();}
    private SecretKey key(boolean exists)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(ALIAS)){
            java.security.Key k=ks.getKey(ALIAS,null);
            if(!(k instanceof SecretKey))throw new SecurityException("Key type");
            return (SecretKey)k;
        }
        if(exists)throw new SecurityException("Missing key");
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG|KeyProperties.AUTH_DEVICE_CREDENTIAL).build());
        return gen.generateKey();
    }
    private byte[] readBinding()throws Exception{
        try(InputStream in=file.openRead()){
            byte[] buf=new byte[319];int n,size=0;
            while(size<buf.length&&(n=in.read(buf,size,buf.length-size))!=-1)size+=n;
            if(size<64||size>318||in.read()!=-1)throw new SecurityException("Binding size");
            return Arrays.copyOf(buf,size);
        }
    }
    private void writeBinding(byte[] packed)throws Exception{
        if(hasBinding()||NativeRevisionStore.exists(getNoBackupFilesDir()))throw new SecurityException("Existing record");
        FileOutputStream out=file.startWrite();
        try{out.write(packed);file.finishWrite(out);}catch(Exception e){file.failWrite(out);throw e;}
        if(!MessageDigest.isEqual(packed,readBinding()))throw new SecurityException("Binding commit");
    }
    private boolean live(long id){return active&&id==generation&&!isFinishing()&&!isDestroyed();}
    private void authenticate(){
        if(active||store!=null)return;
        KeyguardManager km=getSystemService(KeyguardManager.class);
        BiometricManager bm=getSystemService(BiometricManager.class);
        if(km==null||!km.isDeviceSecure()||bm==null||bm.canAuthenticate(AUTH)!=BiometricManager.BIOMETRIC_SUCCESS){
            status.setText("Configure um bloqueio seguro do Android. Acesso indisponível.");return;
        }
        try{
            final boolean exists=hasBinding();
            if(!exists&&NativeRevisionStore.exists(getNoBackupFilesDir()))throw new SecurityException("Missing binding");
            final byte[] record=exists?readBinding():null;
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            SecretKey k=key(exists);
            if(exists)cipher.init(Cipher.DECRYPT_MODE,k,new GCMParameterSpec(128,Arrays.copyOf(record,12)));
            else cipher.init(Cipher.ENCRYPT_MODE,k);
            long id=++generation;active=true;unlock.setEnabled(false);
            status.setText("Aguardando autenticação.");signal=new CancellationSignal();
            new BiometricPrompt.Builder(this).setTitle("Desbloquear a Central — teste")
                .setSubtitle("Biometria forte ou credencial do aparelho").setAllowedAuthenticators(AUTH).build()
                .authenticate(new BiometricPrompt.CryptoObject(cipher),signal,getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
                    @Override public void onAuthenticationError(int error,CharSequence message){if(live(id))lock("Bloqueado. Autenticação cancelada ou indisponível.");}
                    @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
                        if(!live(id))return;
                        active=false;signal=null;
                        byte[] plain=null;BindingPayload decoded=null;
                        try{
                            Cipher authorized=result.getCryptoObject()==null?null:result.getCryptoObject().getCipher();
                            if(authorized==null)throw new SecurityException("Authentication");
                            authorized.updateAAD(AAD);
                            if(!exists){
                                try(BindingPayload created=BindingPayload.generate(SUBJECT)){
                                    plain=created.encode();byte[] encrypted=authorized.doFinal(plain),iv=authorized.getIV();
                                    if(iv==null||iv.length!=12)throw new SecurityException("IV");
                                    byte[] packed=Arrays.copyOf(iv,iv.length+encrypted.length);
                                    System.arraycopy(encrypted,0,packed,iv.length,encrypted.length);writeBinding(packed);
                                }
                                lock("Proteção de teste criada. Desbloqueie novamente para abrir o painel.");return;
                            }
                            plain=authorized.doFinal(record,12,record.length-12);
                            decoded=BindingPayload.decode(plain);
                            if(!SUBJECT.equals(decoded.subject()))throw new SecurityException("Foreign binding");
                            binding=decoded;decoded=null;
                            store=new NativeRevisionStore(getNoBackupFilesDir(),binding);
                            try(NativeRevisionStore.Row row=store.latest()){
                                model=row==null?TestProjects.empty():TestProjects.decode(row.plain);
                                revision=row==null?0:row.rev;
                            }
                            status.setText("Desbloqueado. Modo offline de teste.");
                            protectedPanel.setVisibility(android.view.View.VISIBLE);render();
                        }catch(Exception e){lock("Bloqueado. Falha de leitura ou proteção. Arquivos preservados.");}
                        finally{if(plain!=null)Arrays.fill(plain,(byte)0);if(decoded!=null)decoded.close();}
                    }
                });
        }catch(Exception e){lock("Bloqueado. Chave ou registro indisponível. Nenhum arquivo apagado.");}
    }
    private void render(){
        if(model==null||store==null)return;
        summary.setText("Projetos: "+model.count()+" | Revisão local: "+revision+"\n"+
            (revision==0?"Sem alterações salvas.":"Salvo localmente • "+revision+" revisões locais não enviadas.")+"\nGoogle Drive: desativado neste teste.");
        add.setEnabled(model.count()<TestProjects.MAX&&revision<RevisionCrypto.MAX_REVISIONS);
        projects.removeAllViews();
        for(int i=0;i<model.count();i++){
            final int index=i;
            projects.addView(text("Projeto TESTE "+(i+1)+" — "+stages[model.stage(i)],17));
            Button b=button("Alterar situação",()->change(index));
            b.setEnabled(revision<RevisionCrypto.MAX_REVISIONS);projects.addView(b);
        }
    }
    private void change(int index){
        if(store==null||model==null)return;
        byte[] payload=null;
        try{
            TestProjects next=index<0?model.add():model.advance(index);
            payload=next.encode();
            long nextRevision=store.append(revision,payload);
            model=next;revision=nextRevision;render();
            status.setText("Alteração salva localmente. Nenhum ZIP necessário.");
        }catch(Exception e){lock("Falha de gravação. Desbloqueie para conferir a última revisão preservada.");}
        finally{if(payload!=null)Arrays.fill(payload,(byte)0);}
    }
}
