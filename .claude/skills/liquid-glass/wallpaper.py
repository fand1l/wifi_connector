"""Draws both wallpapers of the glass theme into the current directory. Needs numpy and Pillow."""
import numpy as np
from PIL import Image
W,H=1080,2340
yy,xx=np.mgrid[0:H,0:W].astype(np.float32); x=xx/W; y=yy/W   # y up to 2.17
hexc=lambda s: (np.array([int(s[i:i+2],16) for i in(0,2,4)],np.float32)/255)
def mix(a,b,t): t=np.clip(t,0,1)[...,None]; return a*(1-t)+b*t
def smooth(t): t=np.clip(t,0,1); return t*t*(3-2*t)
def make(name,base,petals,rim,shade):
    img=mix(hexc(base[0]),hexc(base[1]),y/2.17)
    for cx,cy,rx,ry,ang,c0,c1,c2 in petals:
        a=np.deg2rad(ang); u=(x-cx)*np.cos(a)+(y-cy)*np.sin(a); v=-(x-cx)*np.sin(a)+(y-cy)*np.cos(a)
        k=np.sqrt((u/rx)**2+(v/ry)**2)+1e-6
        d=(k-1)*k/np.sqrt((u/rx**2)**2+(v/ry**2)**2)      # approx signed distance
        # shadow cast on what is below
        img=img*(1-(shade*np.exp(-np.clip(d,0,None)/0.05)*(d>0))[...,None])
        inside=smooth(-d/0.0016)
        t=(v/ry+1)/2; col=mix(mix(hexc(c0),hexc(c1),smooth(t*1.6)),hexc(c2),smooth(t*1.6-.6))
        # folded glass: light gathers towards the rim, with a soft crease inside
        glow=np.exp(-np.clip(-d,0,None)/0.10)*0.34+np.exp(-((-d-0.17)/0.07)**2)*0.10
        side=np.clip(.55+.45*(-(u/rx)*.6-(v/ry)*.8),0,1)
        col=col+(1-col)*(glow*side*rim[0])[...,None]
        line=np.exp(-((-d-0.0035)/0.003)**2)*(.35+.65*side)*rim[1]
        col=col+(1-col)*np.clip(line,0,1)[...,None]
        img=img*(1-inside[...,None]*.96)+col*inside[...,None]*.96
    rng=np.random.default_rng(1); img=img+rng.normal(0,.0035,img.shape[:2])[...,None]
    im=Image.fromarray((np.clip(img,0,1)*255+.5).astype('uint8')); im.save(f'{name}.webp',quality=88,method=6)
    return im
light=make('glass_wallpaper',('B9B2FF','8FD3FF'),[
 (1.02,.18,.62,.95,28,'3F8CFF','6DB6FF','B6E3FF'),
 (.05,.62,.55,.80,-32,'A78BFF','D7B8FF','FFC7E6'),
 (1.05,1.18,.70,.62,-20,'FF9DBE','FFC3A8','FFE3B8'),
 (.10,1.62,.86,.62,24,'35C9C9','7FE6D2','C9F7E2'),
 (1.00,2.05,.62,.50,-28,'4C9BFF','86BEFF','CFE4FF'),
 (.32,2.28,.52,.38,8,'8E7BFF','B7A6FF','E3D6FF')],(1,.95),.16)
dark=make('glass_wallpaper_dark',('0A0B22','06202B'),[
 (1.02,.18,.62,.95,28,'0B2E86','1556B8','1E86C9'),
 (.05,.62,.55,.80,-32,'33188A','5A2BA8','8A3A9A'),
 (1.05,1.18,.70,.62,-20,'7A1F55','9A3A4E','A8603C'),
 (.10,1.62,.86,.62,24,'06525E','0B7F7E','1FA08C'),
 (1.00,2.05,.62,.50,-28,'0D3391','1C5CC0','2F86D6'),
 (.32,2.28,.52,.38,8,'2A1E86','4A38B0','6D5AD0')],(.45,.6),.45)
