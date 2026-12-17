package app.centralprojetos.identity;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.concurrent.Executor;

public final class LocalIoQueueTest {
    private static int count;
    static void ok(boolean b,String label){if(!b)throw new AssertionError(label);count++;System.out.println("OK "+label);}
    static final class Manual implements Executor{
        final ArrayDeque<Runnable> tasks=new ArrayDeque<>();
        public void execute(Runnable r){tasks.add(r);}
        void next(){tasks.remove().run();}
        void all(){while(!tasks.isEmpty())next();}
    }
    static final class Resource implements LocalIoQueue.Resource{
        boolean opened,closed,fail;int writes;
        public void open()throws Exception{if(fail)throw new Exception("synthetic");opened=true;}
        public void close(){closed=true;}
    }
    static final class Result implements AutoCloseable{
        byte[] bytes={1,2,3};
        public void close(){Arrays.fill(bytes,(byte)0);}
        boolean cleared(){return Arrays.equals(bytes,new byte[3]);}
    }
    public static void main(String[] args){
        Manual worker=new Manual(),main=new Manual();
        LocalIoQueue<Resource> q=new LocalIoQueue<>(worker,main);
        Resource first=new Resource();int[] callback={0};
        ok(q.idle(),"initial idle");
        ok(q.begin(first,(v,yes)->{if(!yes)throw new AssertionError();callback[0]++;}),"open accepted");
        ok(!first.opened&&!q.ready(),"opening is queued, not on caller");
        ok(!q.begin(new Resource(),(v,yes)->{}),"second open refused");
        worker.next();ok(first.opened&&!q.ready(),"worker opens before owner delivery");
        main.next();ok(q.available()&&callback[0]==1,"open delivered");
        byte[] input={7};Result late=new Result();
        ok(q.submit(r->{r.writes++;return late;},()->Arrays.fill(input,(byte)0),(v,yes)->callback[0]++),"work accepted");
        ok(!q.submit(r->null,()->{},(v,yes)->{}),"bounded queue rejects concurrent work");
        worker.next();ok(first.writes==1&&input[0]==0,"work ran and input cleared");
        q.invalidate();ok(!q.ready()&&!q.idle()&&!first.closed,"lock immediate, closure queued");
        main.next();ok(late.cleared()&&callback[0]==1,"late result wiped and callback suppressed");
        ok(!q.begin(new Resource(),(v,yes)->{}),"reopen denied until closure completes");
        worker.next();ok(first.closed&&!q.idle(),"worker closes resources");
        main.next();ok(q.idle(),"closure acknowledged");
        Resource second=new Resource();
        q.begin(second,(v,yes)->callback[0]++);q.invalidate();worker.all();main.all();
        ok(!second.opened&&second.closed&&q.idle()&&callback[0]==1,"cancel before opening closes without callback");
        Resource third=new Resource();q.begin(third,(v,yes)->callback[0]++);worker.all();main.all();
        byte[] queued={9};q.submit(r->{r.writes++;return null;},()->Arrays.fill(queued,(byte)0),(v,yes)->callback[0]++);
        q.invalidate();worker.all();main.all();
        ok(third.writes==0&&queued[0]==0&&third.closed&&callback[0]==2,"queued write skipped and input cleared on lock");
        Resource broken=new Resource();broken.fail=true;
        q.begin(broken,(v,yes)->{if(yes)throw new AssertionError();callback[0]++;});worker.all();main.all();worker.all();main.all();
        ok(broken.closed&&q.idle()&&callback[0]==3,"failed open closes and returns failure");
        Resource fourth=new Resource();q.begin(fourth,(v,yes)->{});worker.all();main.all();
        byte[] failed={4};q.submit(r->{throw new Exception("synthetic failure");},()->Arrays.fill(failed,(byte)0),(v,yes)->{if(yes)throw new AssertionError();callback[0]++;});worker.all();main.all();
        ok(failed[0]==0&&q.available()&&callback[0]==4,"failed operation reported and input cleared");
        Result delivered=new Result();q.submit(r->delivered,()->{},(v,yes)->{if(!yes||v!=delivered)throw new AssertionError();callback[0]++;v.close();});worker.all();main.all();
        ok(delivered.cleared()&&callback[0]==5,"valid result delivered and caller can close");
        q.invalidate();q.invalidate();worker.all();main.all();
        ok(q.idle()&&fourth.closed,"repeated lock idempotent");
        System.out.println(count+" local IO queue checks passed");
    }
}
