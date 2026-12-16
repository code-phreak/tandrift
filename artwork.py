"""Original vector geometry rendered at 4x. No image or font inputs."""
from pathlib import Path
import math,sys,random
sys.path.insert(0,'.tools/py')
from PIL import Image,ImageDraw
out=Path('release/store')
out.mkdir(exist_ok=True,parents=True)
S=4
ink='#101427'
def xy(points):return [(round(a*S),round(b*S)) for a,b in points]
def bounds(x,y,w,h):return (round(x*S),round(y*S),round((x+w)*S),round((y+h)*S))
def disc(x,y,r,color):
    draw.ellipse(bounds(x-r,y-r,r*2,r*2),fill=color)
def path(points,weight,color):
    draw.line(xy(points),color,round(S*weight),joint='curve')
    for x,y in [points[0],points[-1]]:disc(x,y,weight/2,color)
def arc(x,y,rx,ry,start,end,stroke,color,rotation=0):
    a=math.radians(rotation)
    points=[]
    for i in range(361):
        angle=math.radians(start+(end-start)*i/360)
        u,v=rx*math.cos(angle),ry*math.sin(angle)
        points.append((x+u*math.cos(a)-v*math.sin(a),y+u*math.sin(a)+v*math.cos(a)))
    path(points,stroke,color)
def spark(x,y,r,color):
    points=[]
    for i in range(121):
        a=2*math.pi*i/120
        points.append((x+.85*r*math.cos(a)**3,y+r*math.sin(a)**3))
    draw.polygon(xy(points),fill=color)
def gem(x,y,r,color):
    points=[]
    for i in range(4):
        a=math.pi/2*i
        for k in range(31):
            t=math.pi/2*(k/30-.5)
            u=r*(.77+.23*math.cos(t));v=.23*r*math.sin(t)
            points.append((x+u*math.cos(a)-v*math.sin(a),y+u*math.sin(a)+v*math.cos(a)))
    draw.polygon(xy(points),color)
def pieces(cx,cy,k):
    x,y=cx-10*k,cy-10*k
    disc(x,y+1.1*k,18*k,'#DF603E')
    disc(x,y,18*k,'#FF9C69')
    arc(x,y,13.5*k,13.5*k,209,251,1.8*k,'#FFDCAD')
    x,y=cx+10*k,cy+10*k
    gem(x,y,24.2*k,ink)
    gem(x,y+1.1*k,21*k,'#129996')
    gem(x,y,21*k,'#66E8DB')
    spark(x,y,8*k,'#DAFFF7')
def word(x,y):
    white='#FCF9F0'
    def line(*points):path([(x+a,y+b) for a,b in points],10,white)
    def curve(cx,cy,r,start,end):arc(cx+x,cy+y,r,r,start,end,10,white)
    line((0,0),(52,0));line((26,0),(26,74))
    curve(78,48,26,0,360);line((104,23),(104,74))
    line((127,23),(127,74));curve(149,44,22,180,360);line((171,44),(171,74))
    curve(220,48,26,0,360);line((246,-3),(246,74))
    line((269,23),(269,74));curve(292,46,23,180,270)
    line((313,23),(313,74));spark(x+313,y,11,'#FFAC78')
    line((343,74),(343,13));curve(359,13,16,180,270);line((359,-3),(364,-3))
    line((332,24),(361,24))
    line((384,5),(384,58));curve(400,58,16,90,180);line((400,74),(405,74))
    line((374,24),(403,24))
def canvas(w,h):
    global im,draw
    im=Image.new('RGB',(w*S,h*S),ink);draw=ImageDraw.Draw(im)
def export(name,alpha=False):
    result=im.resize((im.width//S,im.height//S),Image.Resampling.LANCZOS)
    if alpha:result=result.convert('RGBA')
    result.save(out/(name+'.png'),optimize=True)
canvas(512,512)
pieces(245,245,6.4)
export('icon-512',True)
canvas(1024,500)
for r in range(640,0,-1):
    q=(1-r/640)**1.5
    disc(758,246,r,(16+int(25*q),20+int(35*q),39+int(45*q)))
rng=random.Random(10)
for i in range(155):
    x,y=rng.randrange(1024),rng.randrange(500)
    if 52<x<563 and 178<y<323:continue
    disc(x,y,rng.uniform(.6,1.6),rng.choice(['#58627C','#343F59','#7888A1']))
for i in range(3):
    arc(770,251,243+40*i,112+24*i,0,360,1.3,['#53607F','#3D4964','#303B55'][i],-34)
for x,y,r,c in [(563,254,9,'#FFF1DF'),(872,115,12,'#FFE5D0'),(679,409,7,'#83F2E6'),(937,280,5,'#FFB085'),(306,96,6,'#687999'),(145,379,5,'#A6B7CB'),(621,133,4,'#9BADCA')]:
    spark(x,y,r,c)
pieces(758,241,4.75)
word(89,213)
export('feature-1024x500')
