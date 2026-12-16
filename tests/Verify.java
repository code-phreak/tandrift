package games.tandrift.puzzle;
import java.util.*;
import static games.tandrift.puzzle.Board.*;

public class Verify {
    static void check(boolean x){if(!x)throw new AssertionError();}
    // Reference search uses coordinates and a separate queue, no generator transitions.
    static int walk(Board g,int i,int d){
        int x=i%g.n,y=i/g.n;
        switch(d){case 0:x--;break;case 1:y--;break;case 2:x++;break;case 3:y++;}
        int t=y*g.n+x;
        return x<0||x>=g.n||y<0||y>=g.n||g.wall(t)?i:t;
    }
    static long states=0;
    static void validate(Board g){
        int[] dist=new int[4096],q=new int[4096];
        Arrays.fill(dist,-1); q[0]=g.start;dist[g.start]=0;
        int end=1;
        for(int i=0;i<end;i++){
            int s=q[i];
            check(g.distance[s]>=0);
            int min=9999;
            for(int d=0;d<4;d++){
                int t=pair(walk(g,a(s),d),walk(g,b(s),(d+2)%4));
                check(t==g.move(s,d));
                min=Math.min(min,g.distance[t]);
                if(dist[t]==-1){q[end++]=t;dist[t]=dist[s]+1;}
            }
            if(s!=g.goal){
                int hint=g.hint(s);
                check(hint>=0&&g.distance[g.move(s,hint)]==min&&min==g.distance[s]-1);
            }
        }
        states+=end;
        check(dist[g.goal]==g.optimal&&g.optimal>0);
    }
    static void testShuffle()throws Exception{
        Journal j=new Journal();
        j.active().move(2);
        check(!j.canShuffle()&&!j.shuffle(12));
        j.select(4,20500);
        j.active().move(j.active().hint());
        check(!j.canShuffle()&&!j.shuffle(12));
        for(int mode=1;mode<=3;mode++){
            j.select(mode,20500);
            check(j.canShuffle()&&!j.shuffle(0)&&!j.shuffle(1000));
            Session skipped=j.active();
            skipped.move(skipped.hint());
            int bestCount=j.best.size();
            check(j.shuffle(72));
            Session next=j.active();
            check(next.mode==mode&&next.number==73&&next.moves()==0);
            check(j.best.size()==bestCount&&!j.best.containsKey(skipped.id()));
            check(next.board().optimal>0&&next.current()==next.board().start);
            j=Journal.decode(j.encode());
            check(j.active().id()==next.id()&&j.active().current()==next.current());
            while(!j.active().won())check(j.active().move(j.active().hint()));
            j.record();
            check(j.shuffle(999)&&j.active().number==1072);
            check(j.best.get(next.id()).stars()==3);
            j.revisit(next.id());
            check(!j.canShuffle()&&!j.shuffle(10));
            j.next();
            check(j.active().number==1072);
            j.runs[mode]=new Session(mode,Integer.MAX_VALUE-1);
            check(j.shuffle(73)&&j.active().number==74);
        }
        check(j.runs[0].moves()==1&&j.runs[4].moves()==1);
        check(j.runs[1].number==74&&j.runs[2].number==74&&j.runs[3].number==74);
        System.out.println("Random passed for all difficulties, skip, score, wraparound, replay and save isolation");
    }
    public static void main(String[] args)throws Exception{
        testShuffle();
        Session s=new Session(0,4);
        check(s.move(2)&&a(s.current())==b(s.current()));
        check(s.move(2)&&a(s.current())>b(s.current()));s.undo();check(s.moves()==1);
        s.restart();check(s.moves()==0&&s.current()==s.board().start);
        s=new Session(0,3);s.move(2);int old=s.current();s.move(2);
        check(a(old)==a(s.current())&&b(old)!=b(s.current()));
        Board first=Generator.get(0,1);check(first.move(first.start,0)==first.start);
        Journal j=new Journal();check(!j.active().move(0)&&j.active().moves()==0);
        j.active().move(2);j.light=true;j.select(3,1);j.active().move(j.active().hint());j.select(4,20500);
        while(!j.active().won())check(j.active().move(j.active().hint()));
        j.record();check(j.active().rating()==3);long id=j.active().id();j.next();
        check(j.mode==3);j.revisit(id);j.active().move(j.active().hint());
        byte[] good=j.encode(),bad=good.clone();bad[7]^=1;
        Journal copy=Journal.recover(bad,good);
        check(Arrays.equals(copy.encode(),good)&&copy.light&&copy.active().moves()==1&&copy.best.size()==1);
        check(Journal.recover(bad,Arrays.copyOf(good,20)).active().moves()==0);
        copy.next();check(copy.mode==3&&copy.active().moves()==1);
        copy.select(0,1);check(copy.active().move(2)&&copy.active().won());copy.record();copy.next();
        check(copy.active().number==2);
        Journal levels=new Journal();
        levels.active().move(2);
        levels.journey(73);
        Board selected=levels.active().board();
        levels.active().move(levels.active().hint());
        int saved=levels.active().current();
        levels.journey(1);
        check(levels.active().moves()==1);
        levels.active().move(2);levels.record();
        levels=Journal.decode(levels.encode());
        levels.journey(73);
        check(levels.active().current()==saved&&levels.active().moves()==1);
        levels.journey(72);
        while(!levels.active().won())levels.active().move(levels.active().hint());
        levels.next();
        check(levels.active().current()==saved&&levels.active().number==73);
        levels.select(2,20000);levels.active().move(levels.active().hint());
        levels.restartJourney();
        check(levels.active().number==1&&levels.active().moves()==0&&levels.best.size()==1&&levels.runs[2].moves()==1);
        levels.journey(73);
        check(levels.active().moves()==0&&levels.active().board().walls==selected.walls&&levels.active().board().goal==selected.goal);
        System.out.println("Journey level jumping, auto-resume, persistence, restart, best scores and deterministic replay passed");
        for(int i=1;i<=5;i++)validate(Generator.get(0,i));
        for(int i=0;i<8;i++)validate(Generator.generate(i,0,0));
        for(int i=2;i<=60;i++)check(Generator.tier(0,i)>=Generator.tier(0,i-1));
        System.out.println("Movement, overlap, boundaries, undo, restart, save/recovery, replay, intros and fallbacks passed");
        int[] count=new int[8],sum=new int[8];Set<String> seen=new HashSet<>();
        for(int i=0;i<10000;i++){
            int mode=i%5,num=i/5+(mode==4?20000:6),level=Generator.tier(mode,num);
            Board g=Generator.get(mode,num),again=Generator.get(mode,num);
            check(g.start==again.start&&g.goal==again.goal&&g.walls==again.walls);
            int[] p=Generator.LEVELS[level];
            check(g.n==p[0]&&g.optimal>=p[1]&&g.optimal<=p[2]);
            Solver solver=new Solver();solver.explore(g);
            check(solver.blocks[g.goal]>=p[3]);
            validate(g); count[level]++;sum[level]+=g.optimal;
            seen.add(g.n+"/"+g.walls+"/"+g.start+"/"+g.goal);
        }
        for(int i=0;i<8;i++){
            System.out.printf("tier %d: %d boards, mean %.2f%n",i,count[i],1.0*sum[i]/count[i]);
            if(i>0)check(sum[i]*count[i-1]>sum[i-1]*count[i]);
        }
        System.out.println("10000 generated boards, "+seen.size()+" distinct, "+states+" reachable states checked including intros/fallbacks");
    }
}
