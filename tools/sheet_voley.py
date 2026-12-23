import sys, glob
from PIL import Image, ImageDraw
fs=sorted(f for pat in sys.argv[2:] for f in glob.glob('/home/claude/voley/dist/shots/'+pat))
W,H=569,320
s=Image.new('RGB',(W*2,H*((len(fs)+1)//2)))
for i,f in enumerate(fs):
    im=Image.open(f).convert('RGB').resize((W,H)); ImageDraw.Draw(im).text((4,4),f.split('/')[-1],fill=(255,0,0))
    s.paste(im,((i%2)*W,(i//2)*H))
s.save(sys.argv[1])
