package app.centralprojetos.identity;

public final class LocalStorageStatusTest {
    static int count;
    static void ok(boolean value,String name){if(!value)throw new AssertionError(name);count++;System.out.println("OK "+name);}
    static void reject(long n,long bytes,String name){
        boolean refused=false;try{LocalStorageStatus.verified(n,bytes);}catch(IllegalArgumentException e){refused=true;}
        ok(refused,name);
    }
    public static void main(String[] args){
        LocalStorageStatus empty=LocalStorageStatus.verified(0,0);
        ok(empty.level==LocalStorageStatus.Level.NORMAL&&empty.remainingRevisions==64&&empty.canAppend(),"empty storage");
        ok(!empty.recommendsExport(),"no warning at empty");
        LocalStorageStatus below=LocalStorageStatus.verified(47,47*29);
        ok(below.level==LocalStorageStatus.Level.NORMAL&&below.remainingRevisions==17,"below warning");
        LocalStorageStatus warning=LocalStorageStatus.verified(48,48*29);
        ok(warning.level==LocalStorageStatus.Level.NEAR_LIMIT&&warning.remainingRevisions==16&&warning.recommendsExport()&&warning.canAppend(),"warning threshold");
        LocalStorageStatus last=LocalStorageStatus.verified(63,63*29);
        ok(last.canAppend()&&last.remainingRevisions==1,"last slot remains usable");
        LocalStorageStatus full=LocalStorageStatus.verified(64,64*29);
        ok(full.level==LocalStorageStatus.Level.FULL&&!full.canAppend()&&full.remainingRevisions==0&&full.recommendsExport(),"full read-only policy");
        ok(LocalStorageStatus.MAX_SNAPSHOT_BYTES==262144,"snapshot limit unchanged");
        ok(LocalStorageStatus.MAX_CIPHERTEXT_BYTES==16779008L,"maximum ciphertext payload bytes");
        ok(LocalStorageStatus.verified(64,LocalStorageStatus.MAX_CIPHERTEXT_BYTES).ciphertextBytes==LocalStorageStatus.MAX_CIPHERTEXT_BYTES,"maximum size accepted");
        reject(-1,0,"negative count");
        reject(65,65*29,"excess count");
        reject(0,1,"empty inconsistent bytes");
        reject(1,28,"short payload accounting");
        reject(1,RevisionCrypto.MAX_PACKED+1L,"oversized payload accounting");
        reject(64,Long.MAX_VALUE,"overflow sized accounting");
        System.out.println(count+" local storage status checks passed");
    }
}
