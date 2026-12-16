package games.tandrift.puzzle;

import java.io.*;
import java.util.*;
import java.util.zip.CRC32;

/** Versioned, checksummed snapshots. Sessions persist directions, never trusted positions. */
final class Journal {
    final Session[] runs={new Session(0,1),new Session(1,1),new Session(2,1),new Session(3,1),null};
    final LinkedHashMap<Long,Result> best=new LinkedHashMap<>();
    // Store only move sequences for paused Journey levels. Rebuild a board on demand.
    final TreeMap<Integer,String> paused=new TreeMap<>();
    Session replay;
    int mode,previous;
    boolean light,sound=true,haptics=true,quiet;
    static class Result {
        final int moves,optimal;
        Result(int moves,int optimal){this.moves=moves;this.optimal=optimal;}
        int stars(){return Session.rating(moves,optimal);}
    }
    Session active(){return replay==null?runs[mode]:replay;}
    void select(int m,int day){
        replay=null;
        if(mode!=4)previous=mode;
        mode=m;
        if(m==4 && (runs[4]==null||runs[4].number!=day))runs[4]=new Session(4,day);
    }
    void journey(int number){
        if(number<1||number==Integer.MAX_VALUE)throw new IllegalArgumentException("Invalid level");
        Session current=runs[0];
        select(0,0);
        if(number==current.number&&!current.won())return;
        if(current.moves()>0&&!current.won())paused.put(current.number,current.path.toString());
        Session next=new Session(0,number);
        String path=paused.remove(number);
        if(path!=null)for(int i=0;i<path.length();i++){
            if(!next.move(path.charAt(i)-'0')){next.restart();break;}
        }
        runs[0]=next;
    }
    void restartJourney(){
        select(0,0);
        paused.clear();
        runs[0]=new Session(0,1);
    }
    void record(){
        Session s=active();
        if(!s.won())return;
        Result old=best.get(s.id());
        if(old==null||s.moves()<old.moves)best.put(s.id(),new Result(s.moves(),s.board().optimal));
    }
    boolean canShuffle(){return replay==null && mode>=1 && mode<=3;}

    // Jump forward through the existing seeded sequence. Keep the chosen number
    // so saving, replay and Next puzzle need no separate kind of board.
    boolean shuffle(int jump){
        if(!canShuffle() || jump<1 || jump>999)return false;
        Session current=active();
        Board old=current.board();
        int number=(int)(((long)current.number-1+jump)%(Integer.MAX_VALUE-1))+1;
        for(int i=0;i<best.size()+32;i++){
            if(number!=current.number && !best.containsKey(Session.id(mode,number))){
                Session candidate=new Session(mode,number);
                Board g=candidate.board();
                if(g.n!=old.n || g.walls!=old.walls || g.start!=old.start || g.goal!=old.goal){
                    runs[mode]=candidate;
                    return true;
                }
            }
            number=number>=Integer.MAX_VALUE-1?1:number+1;
        }
        return false;
    }
    void next(){
        if(replay!=null){replay=null;return;}
        if(mode==4){mode=previous;return;}
        if(!active().won())return;
        int number=active().number>=Integer.MAX_VALUE-1?1:active().number+1;
        if(mode==0)journey(number);
        else runs[mode]=new Session(mode,number);
    }
    void revisit(long key){if(best.containsKey(key))replay=new Session((int)(key>>>32),(int)key);}

    byte[] encode(){
        try {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            DataOutputStream out=new DataOutputStream(bytes);
            out.writeInt(0x54440102);
            out.writeInt(mode);out.writeInt(previous);
            out.writeBoolean(light);out.writeBoolean(sound);out.writeBoolean(haptics);out.writeBoolean(quiet);
            for(Session run:runs)write(out,run);
            write(out,replay);
            out.writeInt(best.size());
            for(Map.Entry<Long,Result> e:best.entrySet()){
                out.writeLong(e.getKey());out.writeInt(e.getValue().moves);out.writeInt(e.getValue().optimal);
            }
            out.writeInt(paused.size());
            for(Map.Entry<Integer,String> e:paused.entrySet()){
                out.writeInt(e.getKey());out.writeInt(e.getValue().length());out.writeBytes(e.getValue());
            }
            CRC32 check=new CRC32();check.update(bytes.toByteArray());
            out.writeLong(check.getValue());
            return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    private static void write(DataOutputStream out,Session s)throws IOException{
        out.writeBoolean(s!=null);
        if(s==null)return;
        out.writeInt(s.mode);out.writeInt(s.number);out.writeInt(s.moves());out.writeBytes(s.path.toString());
    }
    private static void require(boolean valid)throws IOException{if(!valid)throw new IOException("Invalid save");}
    private static Session read(DataInputStream in)throws IOException{
        if(!in.readBoolean())return null;
        int m=in.readInt(),n=in.readInt(),count=in.readInt();
        require(m>=0&&m<=4&&n>0&&count>=0&&count<=in.available());
        Session s=new Session(m,n);
        for(int i=0;i<count;i++){
            int d=in.readByte()-'0';require(d>=0&&d<4&&s.move(d));
        }
        return s;
    }
    static Journal decode(byte[] data)throws IOException{
        require(data.length>=8);
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(data));
        CRC32 check=new CRC32();check.update(data,0,data.length-8);
        require(new DataInputStream(new ByteArrayInputStream(data,data.length-8,8)).readLong()==check.getValue());
        int version=in.readInt();
        require(version==0x54440101||version==0x54440102);
        Journal j=new Journal();
        j.mode=in.readInt();j.previous=in.readInt();
        require(j.mode>=0&&j.mode<=4&&j.previous>=0&&j.previous<4);
        j.light=in.readBoolean();j.sound=in.readBoolean();j.haptics=in.readBoolean();j.quiet=in.readBoolean();
        for(int i=0;i<5;i++){
            Session s=read(in);
            require(s!=null?s.mode==i:i==4&&j.mode!=4);
            j.runs[i]=s;
        }
        j.replay=read(in);
        int size=in.readInt();require(size>=0&&size<=((in.available()-8)/16));
        for(int i=0;i<size;i++){
            long id=in.readLong();int moves=in.readInt(),optimal=in.readInt();
            require((id>>>32)<5&&(int)id>0&&moves>=optimal&&optimal>0);
            j.best.put(id,new Result(moves,optimal));
        }
        if(version==0x54440102){
            int count=in.readInt();require(count>=0&&count<=(in.available()-8)/9);
            for(int i=0;i<count;i++){
                int number=in.readInt(),length=in.readInt();
                require(number>0&&number<Integer.MAX_VALUE&&number!=j.runs[0].number&&length>0&&length<=in.available()-8);
                StringBuilder path=new StringBuilder(length);
                for(int k=0;k<length;k++){
                    int d=in.readUnsignedByte();require(d>='0'&&d<='3');path.append((char)d);
                }
                j.paused.put(number,path.toString());
            }
        }
        require(in.available()==8);
        return j;
    }
    static Journal recover(byte[]... candidates){
        for(byte[] data:candidates)if(data!=null){
            try{return decode(data);}catch(IOException|RuntimeException ignored){}
        }
        return new Journal();
    }
}
