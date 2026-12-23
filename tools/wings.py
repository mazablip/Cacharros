import random
from PIL import Image
random.seed(5)
R='/home/claude/voley/src/main/resources/assets/voley/textures/entity/'
W,H=128,32
im=Image.new('RGBA',(W,H),(0,0,0,0)); px=im.load()
def put(x,y,g,a=255):
    g=max(0,min(255,int(g))); px[x,y]=(g,g,g,a)
def feather(u,L,soft=0):
    d=L; w=3
    def g(i,t,j,side=0):
        if i==1: base=200+34*t
        else: base=148+58*t+(8 if i==2 else 0)
        if (j+i*2)%3==0 and i!=1: base-=14
        base*= (0.62+0.38*min(1,t*3.0))
        return base+soft
    for j in range(d):
        tu=(d-1-j)/(d-1)
        for i in range(w):
            a=0 if (tu>0.999 and i!=1) else 255
            put(u+d+i,j,g(i,tu,j),a)
        td=j/(d-1)
        for i in range(w):
            a=0 if (td>0.999 and i!=1) else 255
            put(u+d+w+i,j,g(i,td,j)*0.93,a)
    for i in range(d):
        t=i/(d-1)
        put(u+i,d,110+40*t); put(u+d+w+i,d,110+40*t)
    for i in range(w):
        put(u+d+i,d,95); put(u+2*d+w+i,d,230)
for L,u in ((8,0),(10,22),(12,48),(13,78)): feather(u,L)
feather(110,5,soft=10)
def bone(u,v):
    d=2;w=8;h=2
    rects=[(u+d,v,w,d),(u+d+w,v,w,d),(u,v+d,d,h),(u+d,v+d,w,h),(u+d+w,v+d,d,h),(u+2*d+w,v+d,w,h)]
    for (x0,y0,rw,rh) in rects:
        for yy in range(rh):
            for xx in range(rw):
                n=random.randint(-8,8)
                g=128+n+(18 if (xx+yy)%3==0 else 0)+ (xx/max(1,rw-1))*14
                put(x0+xx,y0+yy,g)
bone(0,16); bone(20,16)
im.save(R+'pegasus_wing.png')
print('wing ok')
