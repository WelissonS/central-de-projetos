package app.centralprojetos.identity;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** Real threads plus Android SQLite. Synthetic cache files only.
 * The instrumentation thread acts as owner, pumping a controlled dispatcher.
 * Latches establish exact ordering without sleeps or timing guesses. */
final class NativeQueueChecks {
    interface Check {void ok(boolean value,String name);}
    private static final long WAIT=10;
    private static void await(CountDownLatch latch)throws InterruptedException {
        if(!latch.await(WAIT,TimeUnit.SECONDS))throw new AssertionError("queue latch deadline");
    }
    private static void deliver(BlockingQueue<Runnable> mailbox)throws InterruptedException {
        Runnable event=mailbox.poll(WAIT,TimeUnit.SECONDS);
        if(event==null)throw new AssertionError("queue owner callback deadline");
        event.run();
    }
    private static void barrier(ExecutorService worker)throws Exception {
        worker.submit(()->{}).get(WAIT,TimeUnit.SECONDS);
    }
    private static byte[] text(String value){return value.getBytes(StandardCharsets.UTF_8);}
    private static boolean wiped(byte[] value){return Arrays.equals(value,new byte[value.length]);}
    private static final class Resource implements LocalIoQueue.Resource {
        final File dir; final BindingPayload binding; final Thread owner;
        NativeRevisionStore store;
        volatile boolean opened,closed,wrongThread;
        Resource(File dir,BindingPayload binding,Thread owner){this.dir=dir;this.binding=binding;this.owner=owner;}
        void onWorker(){if(Thread.currentThread()==owner){wrongThread=true;throw new AssertionError("I/O on owner");}}
        public void open()throws Exception{onWorker();store=new NativeRevisionStore(dir,binding);opened=true;}
        public void close(){onWorker();try{if(store!=null)store.close();}finally{binding.close();closed=true;}}
        long append(long expected,byte[] data)throws Exception{onWorker();return store.append(expected,data);}
        NativeRevisionStore.Row latest()throws Exception{onWorker();return store.latest();}
    }
    static void run(File dir,Check check)throws Exception {
        Thread owner=Thread.currentThread();
        ExecutorService worker=Executors.newSingleThreadExecutor();
        BlockingQueue<Runnable> mailbox=new LinkedBlockingQueue<>();
        LocalIoQueue<Resource> queue=new LocalIoQueue<>(worker,mailbox::add);
        AtomicInteger callbacks=new AtomicInteger();
        CountDownLatch readEntered=new CountDownLatch(1),releaseRead=new CountDownLatch(1);
        CountDownLatch blockerEntered=new CountDownLatch(1),releaseBlocker=new CountDownLatch(1);
        CountDownLatch writeEntered=new CountDownLatch(1),releaseWrite=new CountDownLatch(1);
        byte[] encoded=null;
        BindingPayload firstBinding=BindingPayload.generate("synthetic-queue-owner");
        try {
            // Retain an independent synthetic copy solely to simulate successful re-authentication.
            encoded=firstBinding.encode();
            Resource first=new Resource(dir,firstBinding,owner);
            check.ok(queue.begin(first,(unused,yes)->{if(!yes)throw new AssertionError("first open");callbacks.incrementAndGet();}),"threaded open accepted");
            deliver(mailbox);
            check.ok(first.opened&&queue.available()&&!first.wrongThread,"SQLite opened off owner");
            byte[] initial=text("initial revision");
            check.ok(queue.submit(r->r.append(0,initial),()->Arrays.fill(initial,(byte)0),(rev,yes)->{
                if(!yes||rev!=1L||Thread.currentThread()!=owner)throw new AssertionError("first append");
                callbacks.incrementAndGet();
            }),"threaded append accepted");
            deliver(mailbox);
            check.ok(wiped(initial)&&callbacks.get()==2,"append callback on owner and input wiped");

            AtomicReference<NativeRevisionStore.Row> discarded=new AtomicReference<>();
            check.ok(queue.submit(r->{
                NativeRevisionStore.Row row=r.latest();discarded.set(row);readEntered.countDown();
                try{await(releaseRead);return row;}catch(Exception e){row.close();throw e;}
            },()->{},(row,yes)->{callbacks.incrementAndGet();if(row!=null)row.close();}),"threaded read accepted");
            await(readEntered);
            check.ok(discarded.get()!=null&&Arrays.equals(discarded.get().plain,text("initial revision")),"read holds real decrypted result on worker");
            queue.invalidate();
            check.ok(!queue.ready()&&!queue.idle()&&!first.closed,"lock revokes access while read in progress");
            check.ok(!queue.submit(r->r.latest(),()->{},(row,yes)->{if(row!=null)row.close();}),"locked queue refuses another read");
            Resource premature=new Resource(dir,BindingPayload.decode(encoded),owner);
            try{check.ok(!queue.begin(premature,(v,yes)->{}),"reopen refused while previous resource active");}
            finally{premature.binding.close();}
            releaseRead.countDown();
            barrier(worker);deliver(mailbox);
            check.ok(first.closed&&queue.idle()&&!first.wrongThread,"worker closes prior resource before new session");
            check.ok(wiped(discarded.get().plain)&&callbacks.get()==2&&mailbox.isEmpty(),"in-flight read wiped without stale callback");

            Resource second=new Resource(dir,BindingPayload.decode(encoded),owner);
            check.ok(queue.begin(second,(v,yes)->{if(!yes)throw new AssertionError("second open");}),"second session accepted");
            deliver(mailbox);
            worker.execute(()->{blockerEntered.countDown();try{await(releaseBlocker);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
            await(blockerEntered);
            byte[] skipped=text("must never commit");
            check.ok(queue.submit(r->r.append(1,skipped),()->Arrays.fill(skipped,(byte)0),(rev,yes)->callbacks.incrementAndGet()),"queued write accepted");
            queue.invalidate();
            releaseBlocker.countDown();
            barrier(worker);deliver(mailbox);
            check.ok(second.closed&&queue.idle()&&wiped(skipped)&&callbacks.get()==2,"queued write cancelled, input wiped, no callback");

            Resource third=new Resource(dir,BindingPayload.decode(encoded),owner);
            check.ok(queue.begin(third,(v,yes)->{if(!yes)throw new AssertionError("third open");}),"third session accepted");
            deliver(mailbox);
            check.ok(queue.submit(Resource::latest,()->{},(row,yes)->{
                if(!yes||row==null)throw new AssertionError("read after skipped write");
                try{if(row.rev!=1||!Arrays.equals(row.plain,text("initial revision")))throw new AssertionError("queued write mutated database");}
                finally{row.close();}
                callbacks.incrementAndGet();
            }),"read after skipped write accepted");
            deliver(mailbox);
            check.ok(callbacks.get()==3,"reopened database excludes cancelled queued write");

            byte[] started=text("started write may commit");
            check.ok(queue.submit(r->{
                writeEntered.countDown();await(releaseWrite);
                return r.append(1,started);
            },()->Arrays.fill(started,(byte)0),(rev,yes)->callbacks.incrementAndGet()),"in-flight write accepted");
            await(writeEntered);queue.invalidate();
            check.ok(!queue.ready()&&!third.closed,"lock invalidates active write without waiting");
            releaseWrite.countDown();barrier(worker);deliver(mailbox);
            check.ok(third.closed&&queue.idle()&&wiped(started)&&callbacks.get()==3,"started write completes silently, input wiped");
            Resource fourth=new Resource(dir,BindingPayload.decode(encoded),owner);
            check.ok(queue.begin(fourth,(v,yes)->{if(!yes)throw new AssertionError("fourth open");}),"fourth session accepted");
            deliver(mailbox);
            check.ok(queue.submit(Resource::latest,()->{},(row,yes)->{
                if(!yes||row==null)throw new AssertionError("read committed in-flight write");
                try{if(row.rev!=2||!Arrays.equals(row.plain,text("started write may commit")))throw new AssertionError("committed revision missing");}
                finally{row.close();}
                callbacks.incrementAndGet();
            }),"read after completed write accepted");
            // Wait until worker has posted the result, then invalidate before owner delivery.
            // Here deliver normally first, to verify persistence of the started write.
            deliver(mailbox);
            check.ok(callbacks.get()==4,"reopen reads committed in-flight write");

            AtomicReference<NativeRevisionStore.Row> late=new AtomicReference<>();
            check.ok(queue.submit(r->{NativeRevisionStore.Row row=r.latest();late.set(row);return row;},()->{},(row,yes)->{
                callbacks.incrementAndGet();if(row!=null)row.close();
            }),"late-dispatch read accepted");
            barrier(worker);
            queue.invalidate();
            deliver(mailbox);barrier(worker);deliver(mailbox);
            check.ok(late.get()!=null&&wiped(late.get().plain)&&callbacks.get()==4&&fourth.closed&&queue.idle(),"posted plaintext discarded and wiped after lock");
            check.ok(mailbox.isEmpty()&&!second.wrongThread&&!third.wrongThread&&!fourth.wrongThread,"all callbacks drained and storage off owner");
        } finally {
            releaseRead.countDown();releaseBlocker.countDown();releaseWrite.countDown();
            queue.invalidate();
            worker.shutdown();
            if(!worker.awaitTermination(WAIT,TimeUnit.SECONDS)){worker.shutdownNow();throw new AssertionError("worker termination deadline");}
            Runnable event;while((event=mailbox.poll())!=null)event.run();
            firstBinding.close();
            if(encoded!=null)Arrays.fill(encoded,(byte)0);
        }
    }
}
