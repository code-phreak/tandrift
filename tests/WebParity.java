package games.tandrift.puzzle;

/** Export fingerprints for direct comparisons with the static web implementation. */
public final class WebParity {
    public static void main(String[] args) {
        for(int i=0;i<10000;i++) emit(i%5,i/5+(i%5==4?20000:6),32);
        for(int i=1;i<=5;i++) emit(0,i,32);
        for(int n:new int[]{6,11,20,29,38,47,56,65}) emit(0,n,0);
        for(int n:new int[]{73,999999999,2147483646}) emit(0,n,32);
    }
    static void emit(int mode,int n,int attempts) {
        Board g=attempts==0?Generator.generate(Generator.tier(mode,n),0,0):Generator.get(mode,n);
        Solver solver=new Solver();
        solver.explore(g);
        int hash=0;
        for(int i=0;i<solver.end;i++){
            int s=solver.q[i];
            hash=31*hash+s;
            hash=31*hash+g.distance[s];
            hash=31*hash+g.hint(s);
        }
        System.out.println(mode+" "+n+" "+attempts+" "+g.n+" "+Long.toHexString(g.walls)+" "+g.start+" "+g.goal+" "+g.optimal+" "+solver.end+" "+hash);
    }
}
