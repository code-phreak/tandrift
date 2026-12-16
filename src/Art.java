package games.tandrift.puzzle;

import android.graphics.*;
import java.util.Random;

/** All dimensions in this renderer are density independent. */
final class Art {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    final RectF rect=new RectF();
    final Typeface medium=Typeface.create("sans-serif-medium",0);
    final Typeface normal=Typeface.create("sans-serif",0);
    int bg,top,panel,tile,lip,ink,muted,dot,sun,sea,hot,cool,wall,slash,button,shadow;
    boolean light;
    void theme(boolean day){
        light=day;
        bg=day?0xFFECEFF6:0xFF0E1222;
        top=day?0xFFFFF9F0:0xFF1D223B;
        panel=day?0xFFCBD3E2:0xFF101628;
        tile=day?0xFFFAFBFF:0xFF262F49;
        lip=day?0xFFFFFFFF:0xFF36405C;
        ink=day?0xFF192843:0xFFF5F4EF;
        muted=day?0xFF50617C:0xFFB1BDD6;
        dot=day?0xFFCAD1DE:0xFF495470;
        sun=day?0xFFBE441B:0xFFFF996B;
        sea=day?0xFF007978:0xFF69E5DA;
        hot=day?0xFFF5713B:0xFFFF9764;
        cool=day?0xFF11B6B0:0xFF5DE1DA;
        wall=day?0xFF8A98AE:0xFF171D32;
        slash=day?0xFF667793:0xFF323B55;
        button=day?0xFFFFFFFF:0xFF242B43;
        shadow=day?0x28173556:0x50040713;
    }
    static int alpha(int color,int a){return (color&0xFFFFFF)|(a<<24);}
    void fill(int color){
        p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);
    }
    void stroke(int color,float width){
        fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);
        p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
    }
    void box(Canvas c,float x,float y,float w,float h,float r,int color){
        fill(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    void label(Canvas c,String s,float x,float y,float size,int color,boolean bold,Paint.Align align,float limit){
        fill(color);p.setTypeface(bold?medium:normal);p.setTextAlign(align);
        p.setLetterSpacing(bold&&size>19?-.025f:0);p.setTextSize(size);
        float width=p.measureText(s);
        if(width>limit)p.setTextSize(size*limit/width);
        c.drawText(s,x,y-(p.ascent()+p.descent())*.5f,p);
    }
    void center(Canvas c,String s,float x,float y,float size,int color,boolean bold,float limit){
        label(c,s,x,y,size,color,bold,Paint.Align.CENTER,limit);
    }
    void sky(Canvas c,float w,float h){
        fill(bg);
        p.setShader(new LinearGradient(0,0,w*.23f,h,top,bg,Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p);
        glow(c,0,h*.3f,w*.72f,alpha(hot,light?18:14));
        glow(c,w,h*.78f,w*.72f,alpha(cool,light?25:12));
        Random r=new Random(361);
        for(int i=0;i<85;i++){
            float x=r.nextFloat()*w,y=r.nextFloat()*h;
            fill(alpha(muted,light?76:54));
            if(i%16==0)spark(c,x,y,2.8f,p.getColor());else c.drawCircle(x,y,.4f+r.nextFloat()*.6f,p);
        }
    }
    void glow(Canvas c,float x,float y,float r,int color){
        fill(color);p.setShader(new RadialGradient(x,y,r,color,alpha(color,0),Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p);p.setShader(null);
    }
    void spark(Canvas c,float x,float y,float r,int color){
        fill(color);path.reset();path.moveTo(x,y-r);
        path.quadTo(x+r*.12f,y-r*.12f,x+r*.86f,y);
        path.quadTo(x+r*.12f,y+r*.12f,x,y+r);
        path.quadTo(x-r*.12f,y+r*.12f,x-r*.86f,y);
        path.quadTo(x-r*.12f,y-r*.12f,x,y-r);c.drawPath(path,p);
    }
    void diamond(Canvas c,float x,float y,float r){
        c.save();c.rotate(45,x,y);float a=.75f*r;
        c.drawRoundRect(x-a,y-a,x+a,y+a,r*.24f,r*.24f,p);c.restore();
    }
    void logo(Canvas c,float x,float y,float size){
        fill(hot);c.drawCircle(x-size*.17f,y-size*.17f,size*.31f,p);
        fill(bg);diamond(c,x+size*.17f,y+size*.17f,size*.44f);
        fill(cool);diamond(c,x+size*.17f,y+size*.17f,size*.36f);
    }
    void cell(Canvas c,float x,float y,float step,boolean rock){
        float r=step*.464f,k=step*.13f;
        box(c,x-r,y-r,r*2,r*2,k,rock?wall:lip);
        if(!rock){
            box(c,x-r,y-r+1,r*2,r*2-1,k,tile);
            fill(dot);c.drawCircle(x,y,Math.max(1.35f,step*.028f),p);
        }else{
            path.reset();rect.set(x-r+1,y-r+1,x+r-1,y+r-1);
            path.addRoundRect(rect,k,k,Path.Direction.CW);c.save();c.clipPath(path);
            stroke(slash,step*.055f);
            for(int i=-4;i<=4;i++)c.drawLine(x+i*step*.24f-r,y+r,x+i*step*.24f+r,y-r,p);
            c.restore();
        }
    }
    void target(Canvas c,float x,float y,float step,boolean first,boolean home){
        int color=first?sun:sea;
        float r=step*(first?.34f:.387f);
        fill(alpha(color,home?55:22));shape(c,x,y,r,first);
        stroke(color,Math.max(2,step*.043f));shape(c,x,y,r,first);
        spark(c,x,y,step*.09f,color);
    }
    void shape(Canvas c,float x,float y,float r,boolean first){
        if(first)c.drawCircle(x,y,r,p);else diamond(c,x,y,r);
    }
    void token(Canvas c,float x,float y,float step,boolean first,boolean small){
        int color=first?hot:cool;
        float r=step*(first?.28f:.315f)*(small?.62f:1);
        int shine=first?(light?0xFFFFA055:0xFFFFC284):(light?0xFF65E3D6:0xFFA5FFF1);
        int base=first?0xFFD45230:0xFF168E99;
        if(!small)glow(c,x,y,step*.57f,alpha(color,55));
        fill(shadow);shape(c,x,y+r*.12f,r*1.04f,first);
        if(small){fill(panel);shape(c,x,y,r*1.22f,first);}
        fill(base);shape(c,x,y+r*.06f,r,first);
        fill(color);p.setShader(new LinearGradient(x-r*.3f,y-r,x+r*.35f,y+r,shine,color,Shader.TileMode.CLAMP));
        shape(c,x,y-r*.03f,r,first);
        if(light){stroke(alpha(base,190),1.2f);shape(c,x,y,r,first);}
        if(first){
            stroke(0x99FFF9DE,r*.105f);
            c.drawArc(x-r*.76f,y-r*.78f,x+r*.76f,y+r*.74f,207,44,false,p);
        }else spark(c,x,y-r*.025f,r*.38f,0xBDFFFFFF);
    }
    void icon(Canvas c,String name,float x,float y,float size,int color){
        c.save();c.translate(x,y);c.scale(size/24,size/24);stroke(color,1.9f);
        switch(name){
            case "Daily":
                c.drawRoundRect(-9,-8,9,10,3,3,p);c.drawLine(-9,-2,9,-2,p);
                for(int j:new int[]{-5,5})c.drawLine(j,-10,j,-6,p);
                spark(c,0,4,4,color);break;
            case "Settings":
                for(int i=-1;i<=1;i++){
                    int k=i==0?4:-4;
                    c.drawLine(-9,i*7,k-2.4f,i*7,p);c.drawLine(k+2.4f,i*7,9,i*7,p);
                    c.drawCircle(k,i*7,2.35f,p);
                }break;
            case "Random":
                path.reset();path.moveTo(-9,6);path.cubicTo(-1,6,0,-6,7,-6);path.lineTo(9,-6);
                path.moveTo(-9,-6);path.quadTo(-5,-6,-3,-3);
                path.moveTo(2,3);path.quadTo(4,6,7,6);path.lineTo(9,6);
                for(int k:new int[]{-6,6}){
                    path.moveTo(6,k-3);path.lineTo(9,k);path.lineTo(6,k+3);
                }
                c.drawPath(path,p);break;
            case "Undo":
                c.drawLine(-9,-3,-3,-9,p);c.drawLine(-9,-3,-3,3,p);
                c.drawLine(-9,-3,3,-3,p);c.drawArc(-3,-3,9,9,-90,180,false,p);c.drawLine(3,9,-3,9,p);break;
            case "Restart":
                c.drawArc(-8.5f,-8.5f,8.5f,8.5f,-132,290,false,p);
                c.drawLine(-6,-6,-6,-11,p);c.drawLine(-6,-6,-1,-6,p);break;
            case "Hint":
                path.reset();path.moveTo(-3.5f,5);path.cubicTo(-3.5f,2,-7,1,-7,-3);
                path.arcTo(-7,-10,7,4,180,180,false);
                path.cubicTo(7,1,3.5f,2,3.5f,5);path.close();c.drawPath(path,p);c.drawLine(-2,9,2,9,p);break;
            case "Down":c.drawLine(-4,-2,0,2,p);c.drawLine(0,2,4,-2,p);break;
            default:
                c.rotate(Integer.parseInt(name)*90);
                c.drawLine(8,0,-8,0,p);c.drawLine(-1,-7,-8,0,p);c.drawLine(-1,7,-8,0,p);
        }
        c.restore();
    }
}
