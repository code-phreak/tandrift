package games.tandrift.puzzle;

import java.util.Arrays;
import static games.tandrift.puzzle.Board.*;

final class Solver {
    // Reverse directed BFS. A predecessor either stepped in from behind
    // or remained in this cell because the forward direction was blocked.
    static int[] toGoal(Board g){
        int[] dist=new int[4096], q=new int[4096];
        Arrays.fill(dist,-1);
        q[0]=g.goal; dist[g.goal]=0;
        int end=1;
        for(int k=0;k<end;k++){
            int s=q[k],x=a(s),y=b(s);
            for(int d=0;d<4;d++){
                int u=g.step[d^2][x],v=g.step[d][y];
                boolean stayX=g.step[d][x]==x,stayY=g.step[d^2][y]==y;
                if(u!=x && v!=y)end=add(dist,q,end,pair(u,v),dist[s]+1);
                if(stayX && v!=y)end=add(dist,q,end,pair(x,v),dist[s]+1);
                if(stayY && u!=x)end=add(dist,q,end,pair(u,y),dist[s]+1);
            }
        }
        return dist;
    }
    private static int add(int[] dist,int[] q,int end,int t,int length){
        if(dist[t]<0){dist[t]=length;q[end++]=t;}
        return end;
    }

    // Breadth order finalizes the minimum blocking count across all shortest paths.
    final int[] q=new int[4096],depth=new int[4096],blocks=new int[4096];
    int end;
    void explore(Board g){
        Arrays.fill(depth,-1);
        end=1; q[0]=g.start; depth[g.start]=blocks[g.start]=0;
        for(int k=0;k<end;k++){
            int s=q[k];
            for(int d=0;d<4;d++){
                int t=g.move(s,d);
                if(t==s)continue;
                int cost=blocks[s]+(a(s)==a(t)||b(s)==b(t)?1:0);
                if(depth[t]<0){
                    depth[t]=depth[s]+1; blocks[t]=cost; q[end++]=t;
                }else if(depth[t]==depth[s]+1)blocks[t]=Math.min(blocks[t],cost);
            }
        }
    }
    boolean safe(Board g){
        for(int i=0;i<end;i++)if(g.distance[q[i]]<0)return false;
        return true;
    }
}
