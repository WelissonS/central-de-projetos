package app.centralprojetos.identity;

/** Authenticated local revision accounting, not a filesystem or Drive quota. */
public final class LocalStorageStatus {
    public enum Level { NORMAL, NEAR_LIMIT, FULL }
    public static final int MAX_REVISIONS=RevisionCrypto.MAX_REVISIONS;
    public static final int WARNING_REVISIONS=48;
    public static final int MAX_SNAPSHOT_BYTES=RevisionCrypto.MAX_PLAIN;
    public static final long MAX_CIPHERTEXT_BYTES=(long)MAX_REVISIONS*RevisionCrypto.MAX_PACKED;
    public final int revisions,remainingRevisions;
    public final long ciphertextBytes;
    public final Level level;
    private LocalStorageStatus(int count,long bytes){
        revisions=count;remainingRevisions=MAX_REVISIONS-count;ciphertextBytes=bytes;
        level=count==MAX_REVISIONS?Level.FULL:count>=WARNING_REVISIONS?Level.NEAR_LIMIT:Level.NORMAL;
    }
    static LocalStorageStatus verified(long count,long bytes){
        if(count<0||count>MAX_REVISIONS||bytes<count*29||bytes>count*RevisionCrypto.MAX_PACKED)
            throw new IllegalArgumentException("Invalid storage accounting");
        return new LocalStorageStatus((int)count,bytes);
    }
    public boolean canAppend(){return remainingRevisions>0;}
    public boolean recommendsExport(){return level!=Level.NORMAL;}
}
