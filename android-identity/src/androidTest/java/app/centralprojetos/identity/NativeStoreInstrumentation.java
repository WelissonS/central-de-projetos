package app.centralprojetos.identity;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** Real Android SQLite tests; no account, network, biometric enrollment or production data. */
public final class NativeStoreInstrumentation extends Instrumentation {
    private int checks;
    interface Task { void run() throws Exception; }
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
    private void ok(boolean condition,String name) {
        if(!condition)throw new AssertionError(name);
        checks++;
        Bundle status=new Bundle();status.putString("stream","\nOK "+name+"\n");sendStatus(0,status);
    }
    private void reject(String name,Task task)throws Exception {
        boolean rejected=false;
        try{task.run();}catch(Exception expected){rejected=true;}
        ok(rejected,name);
    }
    private File fresh()throws Exception {
        File f=File.createTempFile("cp-sqlite-test-",".tmp",getTargetContext().getCacheDir());
        if(!f.delete()||!f.mkdir())throw new IllegalStateException("Test directory");
        return f;
    }
    private static void cleanup(File f) {
        File[] children=f.listFiles();
        if(children!=null)for(File c:children)cleanup(c);
        f.delete();
    }
    private static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    private static File dbFile(File dir){return new File(dir,NativeRevisionStore.NAME);}
    private static SQLiteDatabase raw(File dir){
        return SQLiteDatabase.openDatabase(dbFile(dir).getPath(),null,SQLiteDatabase.OPEN_READWRITE,
            damaged->{throw new android.database.sqlite.SQLiteDatabaseCorruptException("Synthetic corrupt file");});
    }
    private void head(NativeRevisionStore s,long rev,byte[] plain,String name)throws Exception {
        try(NativeRevisionStore.Row row=s.latest()){
            ok(row!=null&&row.rev==rev&&Arrays.equals(row.plain,plain),name);
        }
    }
    private void persistence()throws Exception {
        File dir=fresh();byte[] one=bytes("synthetic one"),two=bytes("synthetic two");
        try(BindingPayload binding=BindingPayload.generate("synthetic-owner")){
            try(NativeRevisionStore a=new NativeRevisionStore(dir,binding)){
                ok(a.latest()==null,"empty initial database");
                ok(a.append(0,one)==1,"first transaction committed");
                try(NativeRevisionStore b=new NativeRevisionStore(dir,binding)){
                    head(b,1,one,"second connection reads committed data");
                    ok(b.append(1,two)==2,"second connection writes next revision");
                    reject("stale expected revision rejected",()->a.append(1,one));
                    head(a,2,two,"conflict did not overwrite head");
                }
                reject("empty snapshot rejected",()->a.append(2,new byte[0]));
                reject("oversize snapshot rejected",()->a.append(2,new byte[RevisionCrypto.MAX_PLAIN+1]));
                try(NativeRevisionStore.Row row=a.latest()){
                    byte[] held=row.plain;row.close();
                    ok(Arrays.equals(held,new byte[held.length]),"row close clears plaintext buffer");
                }
            }
            try(NativeRevisionStore reopened=new NativeRevisionStore(dir,binding)){
                head(reopened,2,two,"reopen retains latest committed revision");
                try(SQLiteDatabase db=raw(dir)){
                    db.execSQL("CREATE TRIGGER reject_test_insert BEFORE INSERT ON revisions BEGIN SELECT RAISE(ABORT, 'synthetic failure'); END");
                }
                reject("forced insert failure rejects append",()->reopened.append(2,one));
                head(reopened,2,two,"failed insert preserves committed head");
                try(SQLiteDatabase db=raw(dir)){db.execSQL("DROP TRIGGER reject_test_insert");}
                ok(reopened.append(2,one)==3,"retry after failed insert works");
                reopened.close();
                reject("closed store refuses read",()->reopened.latest());
                reject("closed store refuses write",()->reopened.append(3,two));
            }
            try(NativeRevisionStore reopened=new NativeRevisionStore(dir,binding)){
                head(reopened,3,one,"reopen after retry");
            }
            try(BindingPayload wrong=BindingPayload.generate("synthetic-owner")){
                reject("wrong data key refuses existing database",()->{try(NativeRevisionStore ignored=new NativeRevisionStore(dir,wrong)){}});
            }
            try(NativeRevisionStore reopened=new NativeRevisionStore(dir,binding)){
                head(reopened,3,one,"failed unlock preserves legitimate data");
            }
        }finally{cleanup(dir);}
    }
    private void rollback()throws Exception {
        File dir=fresh();byte[] one=bytes("first"),two=bytes("not committed");
        try(BindingPayload binding=BindingPayload.generate("synthetic-owner")){
            byte[] parent;
            try(NativeRevisionStore s=new NativeRevisionStore(dir,binding)){
                s.append(0,one);try(NativeRevisionStore.Row row=s.latest()){parent=row.digest.clone();}
            }
            byte[] packed=binding.sealRevision(2,parent,two);
            try(SQLiteDatabase db=raw(dir)){
                db.beginTransaction();
                try{
                    ContentValues values=new ContentValues();
                    values.put("rev",2);values.put("parent",parent);values.put("digest",RevisionCrypto.digest(packed));values.put("payload",packed);
                    db.insertOrThrow("revisions",null,values);
                    // Deliberately omit setTransactionSuccessful().
                }finally{db.endTransaction();}
            }
            try(NativeRevisionStore s=new NativeRevisionStore(dir,binding)){
                head(s,1,one,"uncommitted SQLite transaction rolled back");
                ok(s.append(1,two)==2,"revision after rollback succeeds");
            }
        }finally{cleanup(dir);}
    }
    private void corruption()throws Exception {
        final File dir=fresh();
        try(BindingPayload binding=BindingPayload.generate("synthetic-owner")){
            try(NativeRevisionStore s=new NativeRevisionStore(dir,binding)){s.append(0,bytes("one"));s.append(1,bytes("two"));}
            try(SQLiteDatabase db=raw(dir)){db.execSQL("UPDATE revisions SET digest=zeroblob(32) WHERE rev=2");}
            reject("tampered digest refuses reopen",()->{try(NativeRevisionStore ignored=new NativeRevisionStore(dir,binding)){}});
            ok(dbFile(dir).isFile(),"tampered database not deleted");
            try(SQLiteDatabase db=raw(dir);android.database.Cursor c=db.rawQuery("SELECT count(*) FROM revisions",null)){
                ok(c.moveToFirst()&&c.getInt(0)==2,"tampered records preserved");
            }
        }finally{cleanup(dir);}
        final File malformed=fresh();
        try(BindingPayload binding=BindingPayload.generate("synthetic-owner")){
            byte[] junk=bytes("synthetic non-SQLite file");Files.write(dbFile(malformed).toPath(),junk);
            reject("malformed SQLite file fails closed",()->{try(NativeRevisionStore ignored=new NativeRevisionStore(malformed,binding)){}});
            ok(dbFile(malformed).isFile()&&Arrays.equals(junk,Files.readAllBytes(dbFile(malformed).toPath())),"malformed file preserved byte-for-byte");
        }finally{cleanup(malformed);}
    }
    private void boundaries()throws Exception {
        File dir=fresh();
        try(BindingPayload binding=BindingPayload.generate("synthetic-owner")){
            File sidecar=new File(dbFile(dir).getPath()+"-wal");Files.write(sidecar.toPath(),bytes("synthetic orphan"));
            ok(NativeRevisionStore.exists(dir),"orphan sidecar counts as existing storage");
            reject("missing main database with sidecar rejected",()->{try(NativeRevisionStore ignored=new NativeRevisionStore(dir,binding)){}});
            ok(!dbFile(dir).exists()&&sidecar.isFile(),"orphan sidecar preserved without replacement");
        }finally{cleanup(dir);}
        File empty=fresh();
        try(BindingPayload closed=BindingPayload.generate("synthetic-owner")){
            closed.close();
            reject("closed binding refused before file creation",()->{try(NativeRevisionStore ignored=new NativeRevisionStore(empty,closed)){}});
            ok(!NativeRevisionStore.exists(empty),"no storage created for closed binding");
        }finally{cleanup(empty);}
        File invalid=fresh();
        try(BindingPayload binding=BindingPayload.generate("synthetic-owner")){
            try(NativeRevisionStore s=new NativeRevisionStore(invalid,binding)){s.append(0,bytes("one"));}
            // SQLite BLOB affinity accepts text; a same-length value must still be rejected.
            try(SQLiteDatabase db=raw(invalid)){db.execSQL("UPDATE revisions SET digest='12345678901234567890123456789012' WHERE rev=1");}
            reject("non-BLOB metadata rejected",()->{try(NativeRevisionStore ignored=new NativeRevisionStore(invalid,binding)){}});
            ok(dbFile(invalid).isFile(),"invalid metadata file preserved");
        }finally{cleanup(invalid);}
    }
    private void retention()throws Exception {
        File dir=fresh();byte[] one=bytes("x");
        try(BindingPayload binding=BindingPayload.generate("synthetic-retention")){
            try(NativeRevisionStore s=new NativeRevisionStore(dir,binding)){
                LocalStorageStatus empty=s.storageStatus();
                ok(empty.revisions==0&&empty.ciphertextBytes==0&&empty.canAppend(),"empty authenticated storage status");
                // Seed 47 valid encrypted revisions in one transaction, avoiding quadratic setup.
                byte[] parent=new byte[32];
                try(SQLiteDatabase db=raw(dir)){
                    db.beginTransaction();
                    try{
                        for(int i=1;i<=47;i++){
                            byte[] packed=binding.sealRevision(i,parent,one),digest=RevisionCrypto.digest(packed);
                            ContentValues values=new ContentValues();values.put("rev",i);values.put("parent",parent);values.put("digest",digest);values.put("payload",packed);
                            db.insertOrThrow("revisions",null,values);parent=digest;
                        }
                        db.setTransactionSuccessful();
                    }finally{db.endTransaction();}
                }
                LocalStorageStatus below=s.storageStatus();
                ok(below.revisions==47&&below.ciphertextBytes==47*29&&below.level==LocalStorageStatus.Level.NORMAL,"authenticated byte count below warning");
                ok(s.append(47,one)==48,"append to warning threshold");
                LocalStorageStatus warning=s.storageStatus();
                ok(warning.level==LocalStorageStatus.Level.NEAR_LIMIT&&warning.remainingRevisions==16&&warning.recommendsExport(),"warning recommends export before full");
                for(int i=48;i<64;i++)s.append(i,one);
                LocalStorageStatus full=s.storageStatus();
                ok(full.level==LocalStorageStatus.Level.FULL&&full.revisions==64&&full.ciphertextBytes==64*29&&!full.canAppend(),"full status preserves all revisions");
                reject("full store refuses another append",()->s.append(64,one));
                head(s,64,one,"full store remains readable");
            }
            try(NativeRevisionStore reopened=new NativeRevisionStore(dir,binding)){
                ok(reopened.storageStatus().revisions==64,"full status persists after reopen");
                head(reopened,64,one,"full database latest preserved after reopen");
            }
            try(SQLiteDatabase db=raw(dir);android.database.Cursor c=db.rawQuery("SELECT count(*) FROM revisions",null)){
                ok(c.moveToFirst()&&c.getInt(0)==64,"retention never deletes history");
            }
            try(SQLiteDatabase db=raw(dir)){db.execSQL("UPDATE revisions SET digest=zeroblob(32) WHERE rev=1");}
            reject("storage status refuses tampered chain",()->{try(NativeRevisionStore ignored=new NativeRevisionStore(dir,binding)){ignored.storageStatus();}});
        }finally{cleanup(dir);}
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            persistence();rollback();corruption();boundaries();
            int baseline=checks;
            File threaded=fresh();
            try{NativeQueueChecks.run(threaded,this::ok);}finally{cleanup(threaded);}
            Bundle queueStatus=new Bundle();queueStatus.putString("stream","\nCP_QUEUE_PASS="+(checks-baseline)+"\n");sendStatus(0,queueStatus);
            int retentionBase=checks;retention();
            Bundle retentionStatus=new Bundle();retentionStatus.putString("stream","\nCP_RETENTION_PASS="+(checks-retentionBase)+"\n");sendStatus(0,retentionStatus);
            result.putString("stream","\nCP_SQLITE_PASS="+checks+"\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable error){
            result.putString("stream","\nCP_SQLITE_FAIL="+error.getClass().getSimpleName()+": "+error.getMessage()+"\n");
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}
