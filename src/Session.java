package games.tandrift.puzzle;

import java.util.Arrays;

final class Session {
    final int mode,number;
    private Board board;
    private int[] states=new int[64];
    final StringBuilder path=new StringBuilder();
    Session(int mode,int number){this.mode=mode;this.number=number;}
    Board board(){
        if(board==null){
            board=Generator.get(mode,number);
            states[0]=board.start;
        }
        return board;
    }
    int moves(){return path.length();}
    int current(){board();return states[moves()];}
    boolean won(){return current()==board.goal;}
    int hint(){return board().hint(current());}
    boolean move(int d){
        if(won())return false;
        int next=board.move(current(),d);
        if(next==current())return false;
        path.append((char)('0'+d));
        if(moves()>=states.length)states=Arrays.copyOf(states,states.length*2);
        states[moves()]=next;
        return true;
    }
    void undo(){if(moves()>0)path.setLength(moves()-1);}
    void restart(){path.setLength(0);}
    long id(){return id(mode,number);}
    static long id(int mode,int number){return ((long)mode<<32)|number;}
    int rating(){return rating(moves(),board().optimal);}
    static int rating(int moves,int optimal){return moves==optimal?3:moves<=optimal+Math.max(2,optimal/3)?2:1;}
}
