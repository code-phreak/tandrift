package games.tandrift.puzzle;

import android.util.AtomicFile;
import java.io.*;
import java.util.concurrent.*;

final class Storage {
    private final AtomicFile main,mirror;
    private static final ExecutorService WRITER=Executors.newSingleThreadExecutor();
    private Future<?> last;
    Storage(File dir){
        main=new AtomicFile(new File(dir,"journal"));
        mirror=new AtomicFile(new File(dir,"mirror"));
    }
    private static byte[] read(AtomicFile f){
        try{return f.readFully();}catch(IOException e){return null;}
    }
    Journal load(){return Journal.recover(read(main),read(mirror));}
    private static void write(AtomicFile f,byte[] data){
        FileOutputStream stream=null;
        try{stream=f.startWrite();stream.write(data);f.finishWrite(stream);}
        catch(IOException error){if(stream!=null)f.failWrite(stream);}
    }
    void save(Journal journal){
        byte[] data=journal.encode();
        last=WRITER.submit(()->{write(main,data);write(mirror,data);});
    }
    void flush(){
        if(last!=null)try{last.get(500,TimeUnit.MILLISECONDS);}
        catch(InterruptedException e){Thread.currentThread().interrupt();}
        catch(ExecutionException|TimeoutException ignored){}
    }
}
