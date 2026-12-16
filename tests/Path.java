package games.tandrift.puzzle;
final class Path {
    public static void main(String[] args){
        Session s=new Session(Integer.parseInt(args[0]),Integer.parseInt(args[1]));
        while(!s.won())s.move(s.hint());
        System.out.println(s.path);
    }
}
