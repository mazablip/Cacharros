import random, math
from PIL import Image
random.seed(11)
R='/home/claude/voley/src/main/resources/assets/voley/textures/entity/'
W,H=128,64
def base():
    im=Image.new('RGBA',(W,H),(0,0,0,0)); return im, im.load()
def put(px,x,y,g,a=255):
    g=max(0,min(255,int(g))); px[x,y]=(g,g,g,a)
def rod(px):
    for y in range(16):
        for x in range(96,128):
            put(px,x,y,95+random.randint(-10,10)+(14 if (x+y)%4==0 else 0))
# murciélago: cuero con venas
im,px=base()
for y in range(H):
    for x in range(96):
        g=168+random.randint(-7,7)
        if x%6==0 or y%7==0: g-=34
        if (x+y)%13==0: g-=14
        put(px,x,y,g)
rod(px); im.save(R+'pegasus_wing_bat.png')
# mariposa: fondo medio con motas claras y venas radiales
im,px=base()
for y in range(H):
    for x in range(96):
        g=160+random.randint(-5,5)
        cx,cy=(x%12)-6,(y%12)-6
        if cx*cx+cy*cy<=5: g=238
        elif cx*cx+cy*cy<=11: g=122
        if x%16==0 or y%16==0: g-=26
        put(px,x,y,g)
rod(px); im.save(R+'pegasus_wing_butterfly.png')
# libélula: encaje, celdas vacías y venas
im,px=base()
for y in range(H):
    for x in range(96):
        vein = x%5==0 or y%6==0 or (x+y)%11==0
        if vein: put(px,x,y,150+random.randint(-10,10))
        else:
            hole=(x*7+y*3)%9!=0
            put(px,x,y,215,0 if hole else 255)
rod(px); im.save(R+'pegasus_wing_dragonfly.png')
print('ok')
