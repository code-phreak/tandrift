package games.tandrift.puzzle;

import android.view.*;
import android.graphics.*;
import android.os.SystemClock;
import android.widget.Button;
import android.view.accessibility.AccessibilityNodeInfo;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static games.tandrift.puzzle.Board.*;

final class Playfield extends ViewGroup {
    final Main host;
    final Art art=new Art();
    final float scale;
    final Pad[] keys=new Pad[16];
    final Grid grid;
    float font;
    int hint=-1,from,blocked=-1;
    long started;
    boolean animate;
    int safeLeft,safeTop,safeRight,safeBottom;
    float bx,by,bw,sideX,sideW,bandY,messageY;
    static final int CAL=0,OPTIONS=1,MODE=2,UNDO=3,RESET=4,RANDOM=5,HINT=6,ARROW=7,NEXT=11,RETRY=12,STATUS=13,NOTE=14,BRAND=15;
    static final int[] STANDARD_TOOLS={UNDO,RESET,HINT},DIFFICULTY_TOOLS={UNDO,RESET,RANDOM,HINT};
    Playfield(Main activity){
        super(activity);host=activity;
        scale=getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        setOnApplyWindowInsetsListener((v,i)->{
            safeLeft=i.getSystemWindowInsetLeft();safeRight=i.getSystemWindowInsetRight();
            safeTop=i.getSystemWindowInsetTop();safeBottom=i.getSystemWindowInsetBottom();
            requestLayout();return i;
        });
        grid=new Grid();addView(grid);
        for(int i=0;i<keys.length;i++){keys[i]=new Pad(i);addView(keys[i]);}
        update(true);
    }
    Session session(){return host.j.active();}
    float time(){return animate?SystemClock.uptimeMillis()-started:2000;}
    void transition(int old,int d){
        from=old;blocked=d;hint=-1;
        started=SystemClock.uptimeMillis();animate=host.animations();
        update(false);
        if(session().won())announceForAccessibility("Solved in "+session().moves()+" moves. "+stars()+".");
        else if(old==session().current())announceForAccessibility("Blocked");
        else grid.announceForAccessibility(positions());
    }
    void showHint(){
        hint=session().hint();
        update(false);
        announceForAccessibility(message()[0]);
    }
    void update(boolean reset){
        if(reset){animate=false;hint=-1;blocked=-1;from=session().current();}
        art.theme(host.j.light);
        boolean win=session().won();
        for(Pad k:keys){
            int id=k.key;
            boolean show=id==RANDOM?host.j.canShuffle():(id<UNDO||id>=STATUS||((id==NEXT||id==RETRY)==win));
            k.setVisibility(show?VISIBLE:GONE);
            k.setEnabled((id!=UNDO&&id!=RESET)||session().moves()>0);
            k.setContentDescription(description(id));k.invalidate();
        }
        grid.setContentDescription(describeGrid());
        invalidate();grid.invalidate();requestLayout();
    }
    String modeName(){return host.j.replay!=null?"Replay":Generator.MODES[session().mode];}
    boolean showingToday(){return host.j.replay==null&&session().mode==4&&session().number==Main.today();}
    String title(){
        Session s=session();
        if(s.mode==4)return LocalDate.ofEpochDay(s.number).format(DateTimeFormatter.ofPattern("MMM d",Locale.ENGLISH));
        return "Puzzle "+(s.number<10?"0":"")+s.number;
    }
    String stars(){return new String[]{"","Solved","Well played","Perfect"}[session().rating()];}
    String nextText(){return host.j.replay!=null?"Return to game":session().mode==4?"Back to "+Generator.MODES[host.j.previous]:"Next puzzle";}
    String[] message(){
        Session s=session();
        if(s.won())return new String[]{stars(),s.rating()+" of 3 stars"};
        if(hint>=0){
            int left=s.board().distance[s.current()];
            return new String[]{"Move "+DIR[hint],left==1?"One move to solve":left+" moves to solve from here"};
        }
        if(s.mode==0)switch(s.number){
            case 1:
                if(s.moves()==0)return new String[]{"Swipe right twice","Circle follows your swipe. Diamond moves opposite."};
                return new String[]{"Move "+DIR[s.hint()],"Land both shapes on their outlines."};
            case 2:return new String[]{"Use the edge","One shape can stop while the other keeps going."};
            case 3:return new String[]{"Lean on a wall","Striped tiles stop a shape, too."};
            case 4:return new String[]{"Cross paths","The shapes can share a tile and pass through."};
            case 5:return new String[]{"Find your route","Undo freely, or tap Hint for the next move."};
        }
        if(host.j.replay!=null)return new String[]{Generator.MODES[s.mode]+"  ·  Personal best "+host.j.best.get(s.id()).moves,""};
        if(s.moves()==0)return new String[]{"Match both shapes to their outlines",""};
        return new String[]{a(s.current())==a(s.board().goal)?"Circle aligned":b(s.current())==b(s.board().goal)?"Diamond aligned":"", ""};
    }
    String loc(int i){int n=session().board().n;return "row "+(i/n+1)+", column "+(i%n+1);}
    String positions(){
        int s=session().current();
        return "Circle "+loc(a(s))+", diamond "+loc(b(s))+".";
    }
    String describeGrid(){
        Board g=session().board();
        StringBuilder text=new StringBuilder(g.n+" by "+g.n+". "+positions()+" Circle target "+loc(a(g.goal))+", diamond target "+loc(b(g.goal))+". Walls at ");
        for(int i=0;i<g.n*g.n;i++)if(g.wall(i))text.append(loc(i)).append(". ");
        return text.toString();
    }
    String description(int k){
        switch(k){
            case CAL:return showingToday()?"Back to "+Generator.MODES[host.j.previous]:"Daily puzzle";
            case OPTIONS:return "Settings, statistics and history";
            case MODE:return modeName()+", choose puzzles";
            case UNDO:return "Undo";
            case RESET:return "Restart";
            case RANDOM:return "Random";
            case HINT:return "Hint";
            case RETRY:return "Play again";
            case NEXT:return nextText();
            case STATUS:return title()+", "+session().moves()+" moves, optimal "+session().board().optimal;
            case NOTE:
                if(message()[0].isEmpty())return "Recent moves. "+recentMoves();
                return String.join(". ",message());
            case BRAND:return "Tandrift";
            default:return "Move "+DIR[k-ARROW];
        }
    }
    String recentMoves(){
        StringBuilder out=new StringBuilder();
        for(int i=Math.max(0,session().moves()-7);i<session().moves();i++)out.append(DIR[session().path.charAt(i)-'0']).append(". ");
        return out.toString();
    }
    void tap(int k){
        if((k==NEXT||k==RETRY||(k==RANDOM&&session().won()))&&time()<250)return;
        switch(k){
            case CAL:host.daily();break;
            case OPTIONS:host.menu();break;
            case MODE:host.modes();break;
            case UNDO:host.revert(false);break;
            case RESET:case RETRY:host.revert(true);break;
            case RANDOM:host.shuffle();break;
            case HINT:showHint();break;
            case NEXT:host.next();break;
            default:host.move(k-ARROW);
        }
    }
    private int px(float dp){return Math.round(dp*scale);}
    void place(View v,float left,float top,float width,float height){
        int w=px(width),h=px(height),x=px(left)+safeLeft,y=px(top)+safeTop;
        v.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));
        v.layout(x,y,x+w,y+h);
    }
    protected void onMeasure(int w,int h){setMeasuredDimension(MeasureSpec.getSize(w),MeasureSpec.getSize(h));}
    protected void onLayout(boolean changed,int l,int t,int r,int b){
        float w=Math.max(1,(r-l-safeLeft-safeRight)/scale),h=Math.max(1,(b-t-safeTop-safeBottom)/scale);
        font=Math.min(1.35f,getResources().getConfiguration().fontScale);
        boolean wide=w>h*1.16f;
        float margin=Math.min(24,w*.056f);
        float head, row, action, controls, noteH;
        if(wide){
            bw=Math.min(540,Math.min(h-24,w*.5f-10));
            by=(h-bw)/2;bx=(w*.5f-bw)/2;
            sideW=Math.min(418,w*.5f-margin*1.5f);sideX=w*.75f-sideW*.5f;
            float ht=Math.min(520,h-8);
            head=(h-ht)/2;row=head+ht*.19f;
            noteH=Math.min(62,ht*.20f);messageY=head+ht*.47f;
            controls=head+ht-51;action=Math.min(head+ht*.67f,controls-51);
            messageY=Math.min(messageY,action-noteH);
        }else{
            sideW=Math.min(500,w-2*margin);sideX=(w-sideW)/2;
            float ht=Math.min(h,944);
            float unit=Math.max(.88f,Math.min(1.15f,ht/706));
            noteH=60*unit;
            bw=Math.max(80,Math.min(sideW+6,ht-308*unit));
            bx=(w-bw)/2;
            float gap=(ht-bw-284*unit)/5;
            head=(h-ht)/2+gap*.55f;row=head+52*unit+gap;
            by=row+68*unit+gap;
            messageY=by+bw+gap*.55f;
            action=messageY+noteH+gap*.15f;
            controls=Math.min(action+56*unit+gap,h-55);
            action=Math.min(action,controls-52);
        }
        bandY=row;
        float end=sideX+sideW;
        float dailyWidth=Math.min(104,sideW*.33f);
        place(keys[BRAND],sideX,head,sideW-dailyWidth-54,48);
        place(keys[CAL],end-50-dailyWidth,head,dailyWidth,48);place(keys[OPTIONS],end-48,head,48,48);
        float band=wide?Math.min(78,h*.255f):by-row;
        place(keys[STATUS],sideX,row,sideW,band);
        place(keys[MODE],sideX,row+band*.24f-24,sideW*.48f,48);
        place(grid,bx,by,bw,bw);
        place(keys[NOTE],sideX-6,messageY,sideW+12,noteH);
        float mid=sideX+sideW*.5f;
        boolean shuffle=host.j.canShuffle();
        int[] tools=shuffle?DIFFICULTY_TOOLS:STANDARD_TOOLS;
        float spacing=sideW*(shuffle?.25f:.314f),size=Math.min(78,spacing);
        float line=Math.min(352,sideW),step=line/4;
        if(!session().won()){
            for(int i=0;i<tools.length;i++){
                float center=mid+(i-(tools.length-1)*.5f)*spacing;
                place(keys[tools[i]],center-size*.5f,action,size,Math.max(46,Math.min(58,controls-action)));
            }
        }else if(shuffle){
            place(keys[RANDOM],mid,action+5,line/2,48);
        }
        for(int i=0;i<4;i++)place(keys[ARROW+i],mid-line/2+i*step+3,controls,step-6,48);
        place(keys[RETRY],mid-line/2,action+5,shuffle?line/2:line,48);
        place(keys[NEXT],mid-line/2,controls,line,48);
    }
    protected void onDraw(Canvas c){
        c.save();c.scale(scale,scale);art.sky(c,getWidth()/scale,getHeight()/scale);c.restore();
    }

    final class Pad extends View {
        final int key;
        Pad(int k){
            super(host);key=k;
            if(k<STATUS){
                setFocusable(true);setClickable(true);setSoundEffectsEnabled(false);
                setOnClickListener(v->tap(key));
            }else setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
            super.onInitializeAccessibilityNodeInfo(info);
            if(key<STATUS)info.setClassName(Button.class.getName());
        }
        protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
        protected void onDraw(Canvas c){
            c.save();c.scale(scale,scale);
            float w=getWidth()/scale,h=getHeight()/scale,x=w/2,y=h/2;
            int ink=art.ink,muted=art.muted;
            if(!isEnabled()){ink=muted=art.dot;}
            if(isFocused()||isPressed())art.box(c,0,0,w,h,14,Art.alpha(art.sea,46));
            if(isPressed())c.scale(.94f,.94f,x,y);
            Session s=session();
            switch(key){
                case BRAND:
                    art.logo(c,15,y,30);
                    if(w>84)art.label(c,"Tandrift",38,y,22*font,ink,true,Paint.Align.LEFT,w-39);break;
                case OPTIONS:art.icon(c,"Settings",x,y,22,ink);break;
                case CAL:
                    boolean back=showingToday();
                    art.box(c,1,6,w-2,36,18,Art.alpha(art.sun,back?48:29));
                    art.icon(c,back?"0":"Daily",w*.234f,y,18,art.sun);
                    art.center(c,back?"Back":"Daily",w*.633f,y,15*font,ink,true,w*.49f);break;
                case STATUS:
                    art.label(c,title(),1,h*.69f,Math.min(30*font,h*.41f),ink,true,Paint.Align.LEFT,w*.48f);
                    for(int i=0;i<2;i++){
                        float cx=w*(i==0?.635f:.883f);
                        art.center(c,i==0?"Moves":"Optimal",cx,h*.24f,13*font,muted,false,w*.226f);
                        art.center(c,""+(i==0?s.moves():s.board().optimal),cx,h*.65f,Math.min(26*font,h*.42f),ink,true,w*.21f);
                    }
                    art.stroke(Art.alpha(muted,65),1);c.drawLine(w*.755f,h*.21f,w*.755f,h*.81f,art.p);
                    break;
                case MODE:
                    float width=Math.min(w,140*font);
                    float chip=Math.min(30,bandY>0?keys[STATUS].getHeight()/scale*.42f:30);
                    art.box(c,0,y-chip/2,width,chip,chip/2,Art.alpha(art.sea,34));
                    art.center(c,"Mode · "+modeName(),(width-15)/2,y,14*font,art.sea,true,width-34);
                    art.icon(c,"Down",width-15,y,20,art.sea);break;
                case RANDOM:
                    if(s.won()){
                        art.center(c,"Random",x+14,y,16*font,ink,true,w-36);
                        art.icon(c,"Random",x-6-art.p.measureText("Random")/2,y,21,ink);
                    }else{
                        art.icon(c,"Random",x,y-10,23,art.sea);
                        art.center(c,"Random",x,y+13,13*font,art.sea,true,w-2);
                    }
                    break;
                case UNDO:case RESET:case HINT:
                    art.icon(c,description(key),x,y-10,23,key==HINT?art.sun:ink);
                    art.center(c,description(key),x,y+13,13*font,key==HINT?art.sun:muted,true,w-2);break;
                case RETRY:
                    art.center(c,"Play again",x+15,y,16*font,ink,true,w-42);
                    art.icon(c,"Restart",x-6-art.p.measureText("Play again")/2,y,21,ink);break;
                case NEXT:
                    art.box(c,1,0,w-2,h,17,art.sea);
                    art.center(c,description(key),x,y,16*font,art.light?Color.WHITE:art.bg,true,w-8);break;
                case NOTE:
                    if(s.won()){
                        for(int i=-1;i<=1;i++)art.spark(c,x+i*25,y-12,i==0?13:10,i+2<=s.rating()?art.sun:art.dot);
                        art.center(c,stars(),x,y+11,19*font,ink,true,w);
                    }else {
                        String[] lines=message();boolean one=lines[1].isEmpty();
                        if(lines[0].isEmpty()){
                            int count=Math.min(7,s.moves());
                            for(int i=0;i<count;i++){
                                String dir=String.valueOf(s.path.charAt(s.moves()-count+i));
                                int color=Art.alpha(muted,220-20*(count-i-1));
                                art.icon(c,dir,x+(i-(count-1)*.5f)*26,y,16,color);
                            }
                        }else art.center(c,lines[0],x,one?y:y-h*.2f,(one?15:18)*font,one?muted:ink,!one,w-4);
                        if(!one)art.center(c,lines[1],x,y+h*.21f,14*font,muted,false,w-4);
                    }
                    break;
                default:
                    boolean chosen=key==ARROW+hint;
                    art.box(c,1,1,w-2,h-2,16,chosen?art.sea:art.button);
                    art.icon(c,""+(key-ARROW),x,y,23,chosen?(art.light?Color.WHITE:art.bg):ink);
                    if(isFocused()){art.stroke(art.sun,2);c.drawRoundRect(1,1,w-1,h-1,16,16,art.p);}
            }
            c.restore();
        }
    }
    final class Grid extends View {
        float downX,downY;
        boolean sent;
        Grid(){super(host);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
        public boolean onTouchEvent(MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();sent=false;break;
                case MotionEvent.ACTION_MOVE:case MotionEvent.ACTION_UP:
                    float dx=e.getX()-downX,dy=e.getY()-downY;
                    if(!sent&&Math.max(Math.abs(dx),Math.abs(dy))>=22*scale){
                        sent=true;host.move(Math.abs(dx)>Math.abs(dy)?dx>0?2:0:dy>0?3:1);
                    }break;
                case MotionEvent.ACTION_CANCEL:sent=true;break;
            }
            return true;
        }
        protected void onDraw(Canvas c){
            c.save();c.scale(scale,scale);
            Session s=session();Board g=s.board();float t=time(),w=getWidth()/scale;
            float rim=w*.023f,step=(w-2*rim)/g.n;
            art.box(c,0,2,w,w-2,w*.052f,art.shadow);
            art.box(c,0,0,w,w-3,w*.052f,art.panel);
            c.translate(rim,rim-1.5f);
            for(int i=0;i<g.n*g.n;i++){
                float x=(i%g.n+.5f)*step,y=(i/g.n+.5f)*step;
                art.cell(c,x,y,step,g.wall(i));
                if(i==a(g.goal)||i==b(g.goal)){
                    boolean first=i==a(g.goal);
                    art.target(c,x,y,step,first,i==(first?a(s.current()):b(s.current())));
                }
            }
            float u=Math.min(1,t/148),v=1-(1-u)*(1-u)*(1-u);
            float[] x=new float[2],y=new float[2];
            for(int i=0;i<2;i++){
                int start=i==0?a(from):b(from),end=i==0?a(s.current()):b(s.current());
                float spring=start==end&&blocked>=0&&t<160?(float)Math.sin(Math.PI*t/160)*.085f:0;
                int d=blocked<0?0:blocked^(2*i);
                x[i]=step*(.5f+(start%g.n)*(1-v)+(end%g.n)*v+spring*DX[d]);
                y[i]=step*(.5f+(start/g.n)*(1-v)+(end/g.n)*v+spring*DY[d]);
            }
            boolean close=Math.hypot(x[0]-x[1],y[0]-y[1])<step*.42f;
            for(int i=0;i<2;i++){
                boolean home=s.won()&&t>150&&t<790;
                float f=home?(t-150)/640:0;
                float size=step*(1+.10f*(float)Math.sin(2*Math.PI*f));
                art.token(c,x[i],y[i],size,i==0,close&&i==1);
                if(home)for(int j=0;j<9;j++){
                    double theta=j*Math.PI*2/9+.5*i;
                    float radius=step*(.31f+.55f*f);
                    art.spark(c,x[i]+radius*(float)Math.cos(theta),y[i]+radius*(float)Math.sin(theta),step*.09f*(1-f),Art.alpha(i==0?art.sun:art.sea,(int)(240*(1-f))));
                }
            }
            c.restore();
            if(t<(s.won()?800:166))postInvalidateOnAnimation();
        }
    }
}
