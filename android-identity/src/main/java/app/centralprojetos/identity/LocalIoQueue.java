package app.centralprojetos.identity;

import java.util.Objects;
import java.util.concurrent.Executor;

/** Owner-thread control, one serial worker. No resource operations on the owner.
 * Invalidated sessions cannot publish results. A started write may still commit.
 * Owner executor must dispatch to the owning thread; worker must be FIFO/serial. */
final class LocalIoQueue<R extends LocalIoQueue.Resource> {
    interface Resource { void open() throws Exception; void close(); }
    interface Work<R,T> { T run(R resource) throws Exception; }
    interface Done<T> { void accept(T value, boolean success); }
    private final Thread owner = Thread.currentThread();
    private final Executor worker, dispatcher;
    private final class Ticket {
        final R resource;
        volatile boolean invalid;
        boolean ready,busy=true;
        Ticket(R r){resource=r;}
    }
    private Ticket current;
    LocalIoQueue(Executor worker,Executor dispatcher){
        this.worker=Objects.requireNonNull(worker);this.dispatcher=Objects.requireNonNull(dispatcher);
    }
    private void main(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Owner thread required");}
    boolean idle(){main();return current==null;}
    boolean ready(){main();return current!=null&&!current.invalid&&current.ready;}
    boolean available(){main();return ready()&&!current.busy;}
    private static void discard(Object result){
        if(result instanceof AutoCloseable)try{((AutoCloseable)result).close();}catch(Exception ignored){}
    }
    boolean begin(R resource,Done<Void> completion){
        main();Objects.requireNonNull(resource);Objects.requireNonNull(completion);
        if(!idle())return false;
        Ticket t=new Ticket(resource);current=t;
        worker.execute(()->{
            boolean ok=false;
            if(!t.invalid)try{t.resource.open();ok=true;}catch(Exception ignored){}
            final boolean success=ok;
            dispatcher.execute(()->{
                main();
                if(current!=t||t.invalid)return;
                t.busy=false;t.ready=success;
                if(!success)invalidate();
                completion.accept(null,success);
            });
        });
        return true;
    }
    <T> boolean submit(Work<R,T> work,Runnable cleanup,Done<T> completion){
        main();Objects.requireNonNull(work);Objects.requireNonNull(cleanup);Objects.requireNonNull(completion);
        if(!available())return false;
        Ticket t=current;t.busy=true;
        worker.execute(()->{
            T result=null;boolean ok=false;
            try{if(!t.invalid){result=work.run(t.resource);ok=true;}}
            catch(Exception ignored){}
            finally{cleanup.run();}
            if(t.invalid){discard(result);return;}
            final T value=result;final boolean success=ok;
            dispatcher.execute(()->{
                main();
                if(current!=t||t.invalid){discard(value);return;}
                t.busy=false;
                try{completion.accept(value,success);}
                catch(RuntimeException e){discard(value);invalidate();throw e;}
            });
        });
        return true;
    }
    void invalidate(){
        main();Ticket t=current;
        if(t==null||t.invalid)return;
        t.invalid=true;t.ready=false;
        // Closure is queued behind any operation already in progress. Never block UI.
        worker.execute(()->{
            try{t.resource.close();}
            finally{dispatcher.execute(()->{main();if(current==t)current=null;});}
        });
    }
}
