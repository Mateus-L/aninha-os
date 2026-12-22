"""Gera o icone do Aninha OS (desenho original: estrela sorridente sobre fundo laranja)."""
import math, sys
from PIL import Image, ImageDraw
def star(cx, cy, r_out, r_in, n=5, rot=-90):
    pts=[]
    for i in range(n*2):
        r = r_out if i%2==0 else r_in
        a = math.radians(rot + i*180/n)
        pts.append((cx + r*math.cos(a), cy + r*math.sin(a)))
    return pts
def icon(size):
    S=size*4  # supersampling
    im=Image.new("RGBA",(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    pad=S*0.04; rad=S*0.24
    d.rounded_rectangle([pad,pad+S*0.03,S-pad,S-pad+S*0.0], radius=rad, fill=(232,131,58,255))   # sombra
    d.rounded_rectangle([pad,pad,S-pad,S-pad-S*0.03], radius=rad, fill=(247,163,92,255))        # laranja
    c=S*0.5; d.polygon(star(c, c*0.98, S*0.34, S*0.15), fill=(255,246,236,255))
    e=S*0.035; d.ellipse([c-S*0.09-e,c*0.95-e,c-S*0.09+e,c*0.95+e], fill=(65,65,74,255))
    d.ellipse([c+S*0.09-e,c*0.95-e,c+S*0.09+e,c*0.95+e], fill=(65,65,74,255))
    d.arc([c-S*0.08,c*0.98,c+S*0.08,c*0.98+S*0.10], start=20, end=160, fill=(65,65,74,255), width=int(S*0.025))
    d.ellipse([c-S*0.19,c*1.05,c-S*0.12,c*1.10], fill=(244,201,216,255)); d.ellipse([c+S*0.12,c*1.05,c+S*0.19,c*1.10], fill=(244,201,216,255))
    return im.resize((size,size), Image.LANCZOS)
out=sys.argv[1]
for dens,sz in (("mdpi",48),("hdpi",72),("xhdpi",96)):
    icon(sz).save(f"{out}/drawable-{dens}/ic_launcher.png", optimize=True)
icon(512).save(f"{out}/../../../../resources/ic_launcher_512.png") if len(sys.argv)>2 else None
