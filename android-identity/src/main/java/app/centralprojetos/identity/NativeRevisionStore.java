package app.centralprojetos.identity;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.security.MessageDigest;
import java.util.Arrays;

/** Bounded native SQLite prototype. Each encrypted revision is also an outbox entry.
 * No remote confirmation, deletion, compaction, migration or rollback protection.
 * Only used while the owning NativeIdentitySession is unlocked. */
final class NativeRevisionStore implements AutoCloseable {
    static final String NAME="central-local-v1.sqlite";
    private final SQLiteDatabase db;
    private final BindingPayload binding;
    private boolean closed;
    static boolean exists(File dir){
        File f=new File(dir,NAME);
        return f.exists()||new File(f.getPath()+"-journal").exists()||new File(f.getPath()+"-wal").exists()||new File(f.getPath()+"-shm").exists();
    }
    NativeRevisionStore(File dir,BindingPayload binding)throws Exception{
        this.binding=binding;
        File f=new File(dir,NAME);
        boolean existing=exists(dir);
        if(existing&&!f.isFile())throw new SecurityException("Local database missing");
        // Do not use Android's default corruption handler, which can delete files.
        db=SQLiteDatabase.openDatabase(f.getPath(),null,SQLiteDatabase.OPEN_READWRITE|(existing?0:SQLiteDatabase.CREATE_IF_NECESSARY),
            damaged->{throw new android.database.sqlite.SQLiteDatabaseCorruptException("Local database corrupt; preserve for recovery");});
        try{
            db.execSQL("PRAGMA synchronous=FULL");
            db.beginTransaction();
            try{
                int version=db.getVersion();
                if(!existing&&version==0){
                    db.execSQL("CREATE TABLE revisions (rev INTEGER PRIMARY KEY CHECK(rev BETWEEN 1 AND 64), parent BLOB NOT NULL CHECK(length(parent)=32), digest BLOB NOT NULL CHECK(length(digest)=32), payload BLOB NOT NULL CHECK(length(payload) BETWEEN 29 AND 262172))");
                    db.setVersion(1);
                }else if(version!=1)throw new SecurityException("Local database schema");
                Row row=scan();
                if(row!=null)row.close();
                db.setTransactionSuccessful();
            }finally{db.endTransaction();}
        }catch(Exception e){db.close();throw e;}
    }
    static final class Row implements AutoCloseable {
        final long rev; final byte[] digest,plain;
        Row(long rev,byte[] digest,byte[] plain){this.rev=rev;this.digest=digest;this.plain=plain;}
        @Override public void close(){Arrays.fill(plain,(byte)0);}
    }
    private void check(){if(closed)throw new IllegalStateException("Database locked");}
    /** Authenticate every bounded row, verify contiguous chain and retain only latest plaintext. */
    private Row scan()throws Exception{
        check();long rev=0;byte[] prev=new byte[32];Row last=null;
        try(Cursor c=db.rawQuery("SELECT rev,parent,digest,length(payload) FROM revisions ORDER BY rev LIMIT 65",null)){
            while(c.moveToNext()){
                long next=c.getLong(0);byte[] parent=c.getBlob(1),digest=c.getBlob(2);long size=c.getLong(3);
                if(next!=rev+1||next>RevisionCrypto.MAX_REVISIONS||parent.length!=32||digest.length!=32||size<29||size>RevisionCrypto.MAX_PACKED||!MessageDigest.isEqual(prev,parent))
                    throw new SecurityException("Revision chain");
                byte[] packed;
                try(Cursor blob=db.rawQuery("SELECT payload FROM revisions WHERE rev=?",new String[]{Long.toString(next)})){
                    if(!blob.moveToFirst())throw new SecurityException("Missing revision");
                    packed=blob.getBlob(0);
                }
                if(packed.length!=size||!MessageDigest.isEqual(digest,RevisionCrypto.digest(packed)))throw new SecurityException("Revision digest");
                byte[] plain=binding.openRevision(next,parent,packed);
                if(last!=null)last.close();
                last=new Row(next,digest,plain);rev=next;prev=digest;
            }
            return last;
        }catch(Exception e){if(last!=null)last.close();throw e;}
    }
    Row latest()throws Exception{
        check();Row row=null;
        db.beginTransaction();
        try{row=scan();db.setTransactionSuccessful();}
        catch(Exception e){if(row!=null)row.close();throw e;}
        finally{try{db.endTransaction();}catch(RuntimeException e){if(row!=null)row.close();throw e;}}
        return row;
    }
    long append(long expected,byte[] plain)throws Exception{
        check();if(expected<0||expected>=RevisionCrypto.MAX_REVISIONS||plain==null||plain.length<1||plain.length>RevisionCrypto.MAX_PLAIN)throw new IllegalArgumentException("Revision limit");
        db.beginTransaction();
        Row head=null;
        try{
            head=scan();long current=head==null?0:head.rev;
            if(current!=expected)throw new IllegalStateException("Local revision conflict");
            long next=current+1;byte[] parent=head==null?new byte[32]:head.digest;
            byte[] packed=binding.sealRevision(next,parent,plain);
            ContentValues v=new ContentValues();v.put("rev",next);v.put("parent",parent);v.put("digest",RevisionCrypto.digest(packed));v.put("payload",packed);
            db.insertOrThrow("revisions",null,v);
            db.setTransactionSuccessful();return next;
        }finally{if(head!=null)head.close();db.endTransaction();}
    }
    @Override public void close(){if(!closed){closed=true;db.close();}}
}
