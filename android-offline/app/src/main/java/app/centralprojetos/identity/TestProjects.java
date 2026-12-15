package app.centralprojetos.identity;

import java.nio.ByteBuffer;
import java.util.Arrays;

/** Fixed synthetic project catalogue. No free text or real project data. */
final class TestProjects {
    static final int MAX=12;
    private final byte[] stages;
    private TestProjects(byte[] stages){this.stages=stages.clone();}
    static TestProjects empty(){return new TestProjects(new byte[0]);}
    int count(){return stages.length;}
    int stage(int index){return stages[index];}
    TestProjects add(){
        if(count()>=MAX)throw new IllegalStateException("Test project limit");
        return new TestProjects(Arrays.copyOf(stages,count()+1));
    }
    TestProjects advance(int index){
        if(index<0||index>=count())throw new IllegalArgumentException("Project index");
        byte[] next=stages.clone();next[index]=(byte)((next[index]+1)%3);return new TestProjects(next);
    }
    byte[] encode(){return ByteBuffer.allocate(2+count()).put((byte)1).put((byte)count()).put(stages).array();}
    static TestProjects decode(byte[] bytes){
        if(bytes==null||bytes.length<2||bytes.length>MAX+2||bytes[0]!=1||bytes[1]<0||bytes[1]>MAX||bytes.length!=2+bytes[1])
            throw new IllegalArgumentException("Invalid test catalogue");
        byte[] s=Arrays.copyOfRange(bytes,2,bytes.length);
        for(byte stage:s)if(stage<0||stage>2)throw new IllegalArgumentException("Invalid stage");
        return new TestProjects(s);
    }
}
