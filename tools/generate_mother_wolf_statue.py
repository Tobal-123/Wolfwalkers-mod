"""Generates the model (pack_totem.json) and the extra textures (plinth, pup, snout) of the Mother Wolf statue.
Run from the repo root: python tools/generate_mother_wolf_statue.py (needs Pillow and numpy)."""
import json, numpy as np, random
from PIL import Image
import os
ROOT=os.path.dirname(os.path.abspath(__file__))
SRC=os.path.join(ROOT,'../src/main/resources/assets/wolfwalkers/textures/block/')
OUT=os.path.join(ROOT,'../src/main/resources/assets/wolfwalkers/')
# ---------- textures ----------
stone=np.array(Image.open(SRC+'pack_totem.png').convert('RGBA'))
base =np.array(Image.open(SRC+'pack_totem_base.png').convert('RGBA'))
wolf =np.array(Image.open(SRC+'pack_totem_wolf.png').convert('RGBA'))
# 1) plinth side: stone+moss background with 3 nested rectangles in a 16x8 region (face is 14x7)
pl=stone.copy()
dark=base[1,5].copy(); mid=base[4,6].copy(); cen=base[7,7].copy()
reg=pl[0:8].copy()
reg[:]=base[4,6]  # flat mid tone
for y in range(8):
    for x in range(16):
        if y in(0,7) or x in(0,15): reg[y,x]=dark
for y in range(2,6):
    for x in range(3,13):
        if y in(2,5) or x in(3,12): reg[y,x]=dark
for y in (3,4):
    for x in range(6,10): reg[y,x]=cen
# moss specks copied from stone texture
for y in range(8):
    for x in range(16):
        r,g,b,_=stone[y,x]
        if g>r+25 and reg[y,x].tolist()!=dark.tolist(): reg[y,x]=stone[y,x]
pl[0:8]=reg
Image.fromarray(pl).save(SRC+'pack_totem_plinth.png')
# 2) pup fur: wolf texture with facial features removed
fur=wolf.copy().astype(int)
lum=fur[...,:3].mean(axis=2)
light=np.array([176,178,168,255])
for y in range(16):
    for x in range(16):
        if lum[y,x]<150 and not (fur[y,x,1]>fur[y,x,0]+25): fur[y,x]=light
        elif lum[y,x]>=150 and abs(fur[y,x,0]-fur[y,x,1])<10 and lum[y,x]<180: pass
fur=fur.astype(np.uint8)
Image.fromarray(fur).save(SRC+'pack_totem_pup.png')
# 3) snout: light fur with a dark nose patch (cols 14-15, rows 0-1) and a mouth line
sn=fur.copy()
for y in range(16):
    for x in range(16):
        if sn[y,x,1]>sn[y,x,0]+25: sn[y,x]=[176,178,168,255]
sn[0:2,14:16]=[52,52,56,255]
sn[5,2:6]=[128,130,122,255]
Image.fromarray(sn).save(SRC+'pack_totem_snout.png')
# ---------- model ----------
def face_all(tex,**kw):
    d={k:{'texture':tex} for k in ('north','south','east','west','up','down')}
    for k,v in kw.items(): d[k]=v
    return d
els=[]
def box(f,t,faces,rot=None):
    e={'from':f,'to':t,'faces':faces}
    if rot: e['rotation']=rot
    els.append(e)
ST='#stone'; HR='#hair'; PF='#pup'
# pedestal (same footprint/height as the collision box: 1..15 x 0..7)
side={'texture':'#plinth','uv':[0,0,16,8]}
box([1,0,1],[15,7,15],{'north':side,'south':side,'east':side,'west':side,
    'up':{'texture':'#base','uv':[1,1,15,15]},'down':{'texture':'#base','uv':[1,1,15,15]}})
# legs / lap
box([5,7,4],[7.9,9,10.5],face_all(ST))
box([8.1,7,4],[11,9,10.5],face_all(ST))
box([4.8,9,5],[11.2,12.8,11],face_all(ST))
# torso + shoulders
box([5.2,12.8,5.5],[10.8,17.5,10.5],face_all(ST))
box([4.2,16,5.6],[11.8,17.9,10],face_all(ST))
# arms: upper arms down the sides, forearms wrapped across the front
box([3.6,12.3,6],[5.3,16.6,9.4],face_all(ST))
box([10.7,12.3,6],[12.4,16.6,9.4],face_all(ST))
box([3.9,11.4,3.6],[5.5,14.2,6.3],face_all(ST))
box([10.5,11.4,3.6],[12.1,14.2,6.3],face_all(ST))
box([4.6,10.9,2.7],[11.4,12.9,4.7],face_all(ST))           # crossed forearms
box([9.6,11.7,2.2],[11.4,13.4,3.6],face_all(ST))           # hand
# head (bowed toward the pup), face texture shown whole

faceN={'texture':'#face','uv':[0,0,16,16]}
# head (bowed slightly forward by shifting it toward the pup; no rotation so it renders identically everywhere)
box([5.5,18.4,4.4],[10.5,23.4,9.4],face_all(ST,north=faceN))
# hair: crown, fringe, side locks framing the face, long back curtain (east = viewer's left falls longer)
box([5.1,22.7,4.0],[10.9,24.5,10.4],face_all(HR))
box([5.3,22.0,3.8],[10.7,23.0,4.6],face_all(HR))
box([4.3,12.5,4.6],[5.5,23.0,10.4],face_all(HR))
box([10.5,9.5,4.6],[11.7,23.0,10.4],face_all(HR))
box([4.5,10,9.8],[11.5,23.0,12.2],face_all(HR))
box([10.2,6.5,9.0],[12.6,16,12.6],face_all(HR))
box([4.3,8,10.6],[6.3,14,12.9],face_all(HR))
# wolf pup held against her chest
box([6.6,11.4,3],[10.6,15.2,6],face_all(PF))
box([7.1,14.2,2],[10.1,17.2,5],face_all(PF,north={'texture':'#wolf','uv':[0,0,16,16]}))
# snout: longer muzzle with a small dark nose on the tip and a mouth line
SN={'texture':'#snout'}
box([7.9,14.4,0.6],[9.3,15.8,2.0],face_all('#snout',north={'texture':'#snout','uv':[2,2,6,6]}))
NS={'texture':'#snout','uv':[14,0,16,2]}
box([8.2,15.1,0.3],[9.0,15.8,0.65],{k:NS for k in ('north','south','east','west','up','down')})
box([7.2,17.2,3],[8.4,18.8,4.2],face_all(PF))
box([8.8,17.2,3],[10.0,18.8,4.2],face_all(PF))
box([7.4,10.0,2.4],[8.4,11.8,3.4],face_all(PF))
box([9.0,10.0,2.4],[10.0,11.8,3.4],face_all(PF))
box([3,10.6,3.6],[4.8,12.0,4.9],face_all(PF))
box([3,12.0,3.6],[4.1,13.6,4.9],face_all(PF))

model={
 'textures':{'stone':'wolfwalkers:block/pack_totem','base':'wolfwalkers:block/pack_totem_base',
  'plinth':'wolfwalkers:block/pack_totem_plinth','hair':'wolfwalkers:block/pack_totem_hair',
  'face':'wolfwalkers:block/pack_totem_face','wolf':'wolfwalkers:block/pack_totem_wolf',
  'pup':'wolfwalkers:block/pack_totem_pup','snout':'wolfwalkers:block/pack_totem_snout','particle':'wolfwalkers:block/pack_totem'},
 'elements':els,
 'display':{
  'gui':{'rotation':[28,205,0],'scale':0.42,'translation':[0,-2.5,0]},
  'fixed':{'rotation':[0,180,0],'scale':0.42,'translation':[0,-2.5,0]},
  'thirdperson_righthand':{'scale':0.28},'firstperson_righthand':{'scale':0.28},
  'ground':{'scale':0.4}}}
json.dump(model,open(OUT+'models/block/pack_totem.json','w'),indent=1)
print(len(els),'elements')
