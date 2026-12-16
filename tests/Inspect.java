package games.tandrift.puzzle;
class Inspect {
 public static void main(String[] args){
 for(int i=0;i<13;i++){
  Board g=i<5?Generator.get(0,i+1):Generator.generate(i-5,i*7893L,32);
  Solver s=new Solver();s.explore(g);
  System.out.printf("{%d,%d,%d,%d}, // safe %s, moves %d, blocks %d ",(int)g.walls,(int)(g.walls>>32),g.start,g.goal,s.safe(g),g.optimal,s.blocks[g.goal]);
  for(int state=g.start;state!=g.goal;state=g.move(state,g.hint(state)))System.out.print(Board.DIR[g.hint(state)]+" ");
  System.out.println();
 }
 }
}
