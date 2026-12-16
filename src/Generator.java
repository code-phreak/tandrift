package games.tandrift.puzzle;

import java.util.Random;
import static games.tandrift.puzzle.Board.*;

final class Generator {
    static final String[] MODES={"Journey","Gentle","Focus","Expert","Daily"};
    // n, minimum, maximum, minimum independent stops, minimum excess over direct travel
    static final int[][] LEVELS={{4,4,7,1,0},{5,6,10,2,1},{5,8,13,3,2},
        {6,10,16,3,3},{6,13,19,4,4},{7,15,22,5,5},{7,18,26,6,7},{8,21,32,7,9}};
    static int tier(int mode,int number){
        switch(mode){
            case 1:return (number-1)%5<2?0:1;
            case 2:return 2+(number-1)%3;
            case 3:return 5+(number-1)%3;
            case 4:return 2+Math.floorMod(number,4);
            default:
                if(number<=10)return 0;
                if(number<=60)return Math.min(6,1+(number-11)/9);
                return new int[]{5,6,7,4,6,5,7}[number%7];
        }
    }
    private static Board intro(int i){
        switch(i){
            case 1:return new Board(4,1L<<1|1L<<14,pair(4,11),pair(6,9));
            case 2:return new Board(4,1L<<2|1L<<12,pair(5,11),pair(7,8));
            case 3:return new Board(4,1L<<6|1L<<8,pair(4,15),pair(1,13));
            case 4:return new Board(4,1L<<2|1L<<12,pair(4,6),pair(11,0));
            default:return new Board(4,1L<<5|1L<<11,pair(12,3),pair(6,8));
        }
    }
    static Board get(int mode,int number){
        if(mode==0 && number<=5)return intro(number);
        int level=tier(mode,number);
        long seed=0x7e91a432562L+0x2d392dbba339L*number+0x46bdc34f821L*mode;
        return generate(level,seed,32);
    }
    static Board generate(int level,long seed,int attempts){
        int[] p=LEVELS[level];
        int n=p[0], count=n*n;
        Random r=new Random(seed);
        Solver solver=new Solver();
        for(int attempt=0;attempt<attempts;attempt++){
            long walls=0;
            int rocks=count/6+r.nextInt(1+count/13);
            // Sampling without replacement also bounds work on an unlucky seed.
            int[] cells=new int[count];
            for(int i=0;i<count;i++)cells[i]=i;
            for(int i=0;i<rocks+2;i++){
                int j=i+r.nextInt(count-i),tmp=cells[j];cells[j]=cells[i];cells[i]=tmp;
                if(i<rocks)walls|=1L<<cells[i];
            }
            int x=cells[rocks],y=cells[rocks+1];
            Board g=new Board(n,walls,pair(x,y),-1);
            if(!g.connected(x)||g.manhattan(x,y)<2)continue;
            solver.explore(g);
            int chosen=-1,choices=0,want=p[1]+r.nextInt(p[2]-p[1]+1),best=100;
            for(int k=1;k<solver.end;k++){
                int t=solver.q[k],a=a(t),b=b(t),len=solver.depth[t];
                if(len<p[1]||len>p[2]||solver.blocks[t]<p[3]||a==b||a==y||b==x)continue;
                int da=g.manhattan(x,a),db=g.manhattan(y,b);
                if(Math.min(da,db)<2||len-Math.max(da,db)<p[4])continue;
                int penalty=Math.abs(len-want);
                if(penalty<best){choices=0;best=penalty;}
                if(penalty==best && r.nextInt(++choices)==0)chosen=t;
            }
            if(chosen<0)continue;
            Board game=new Board(n,walls,g.start,chosen);
            if(solver.safe(game))return game;
        }
        // Fixed, pre-validated instances, one for each difficulty band.
        int[] f=FALLBACK[level];
        return new Board(n,((long)f[1]<<32)|(f[0]&0xffffffffL),f[2],f[3]);
    }
    static final int[][] FALLBACK={{96,0,192,73},{303106,0,1296,664},{99340,0,1174,460},
        {67240257,8,1293,215},{545325088,12,86,1818},{1075052692,768,2895,396},
        {34874432,16514,168,813},{446695496,4264968,1418,3967}};
}


