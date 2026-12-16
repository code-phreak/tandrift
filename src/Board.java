package games.tandrift.puzzle;

import java.util.Arrays;

/** State is a pair of cell indices. Each index fits in six bits. */
final class Board {
    static final int[] DX={-1,0,1,0}, DY={0,-1,0,1};
    static final String[] DIR={"left","up","right","down"};
    final int n, start, goal, optimal;
    final long walls;
    final int[][] step;
    final int[] distance;

    Board(int n,long walls,int start,int goal) {
        this.n=n; this.walls=walls; this.start=start; this.goal=goal;
        step=new int[4][n*n];
        for(int d=0;d<4;d++) for(int i=0;i<n*n;i++){
            int x=i%n+DX[d], y=i/n+DY[d], j=x+n*y;
            step[d][i]=x<0||x>=n||y<0||y>=n||wall(j)?i:j;
        }
        distance=goal<0?null:Solver.toGoal(this);
        optimal=goal<0?-1:distance[start];
        if(goal>=0 && optimal<=0)throw new IllegalArgumentException("Invalid puzzle");
    }
    static int pair(int a,int b){return a<<6|b;}
    static int a(int s){return s>>6;}
    static int b(int s){return s&63;}
    boolean wall(int i){return (walls&(1L<<i))!=0;}
    int move(int s,int d){return pair(step[d][a(s)],step[d^2][b(s)]);}
    int hint(int s){
        for(int d=0;d<4;d++) if(distance[move(s,d)]==distance[s]-1)return d;
        return -1;
    }
    int manhattan(int x,int y){return Math.abs(x%n-y%n)+Math.abs(x/n-y/n);}
    boolean connected(int first){
        long seen=1L<<first,prev;
        do{
            prev=seen;
            for(long bits=seen;bits!=0;bits&=bits-1){
                int i=Long.numberOfTrailingZeros(bits);
                for(int d=0;d<4;d++)seen|=1L<<step[d][i];
            }
        }while(seen!=prev);
        return Long.bitCount(seen|walls)==n*n;
    }
}
