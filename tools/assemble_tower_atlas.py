"""Build a 7×4 row-major atlas from approved transparent 2×2 reference sheets.

Run with exact reference files in roster order; outputs lossless WebP. No gameplay data changes.
"""
import sys
from pathlib import Path
from PIL import Image
import numpy as np
from scipy import ndimage

CELL=160
if len(sys.argv) != 9:
    raise SystemExit("usage: assemble_tower_atlas.py BASIC SOLAR COSTUREIRA BOITATA CAIPORA CARCARA IMPIEDOSO OUTPUT")
out=Image.new("RGBA",(4*CELL,7*CELL))
for row,file in enumerate(sys.argv[1:8]):
    src=Image.open(file).convert("RGBA")
    w,h=src.size
    if src.getchannel("A").getextrema() == (255,255):
        raise ValueError(f"Missing transparency: {file}")
    support = row in (3,4,5)
    if support:
        # Support spirits have hovering objects and luminous particles;
        # split using the actual transparent gutters rather than cutting
        # at the geometric midpoint, which may crop a floating flame.
        opa=np.asarray(src.getchannel("A"))>24
        def split_at_gap(profile,length):
            lo,hi=int(length*.36),int(length*.62)
            candidates=np.arange(lo,hi)
            min_count=profile[lo:hi].min()
            best=candidates[profile[candidates]<=min_count+2]
            return int(best[np.argmin(abs(best-length/2))])
        xm=split_at_gap(opa.sum(axis=0),w)
        ym=split_at_gap(opa.sum(axis=1),h)
        xs,ys=[0,xm,w],[0,ym,h]
        print("support gutters",Path(file).name,xm,ym)
    for n in range(4):
        x,y=n%2,n//2
        if support:
            tile=src.crop((xs[x],ys[y],xs[x+1],ys[y+1]))
            alpha=tile.getchannel("A")
            box=alpha.point(lambda a:255 if a>24 else 0).getbbox()
            if not box:
                raise ValueError(f"Empty support sprite: {file} level {n+1}")
            l,t,r,b=box
            tile=tile.crop((max(l-7,0),max(t-7,0),min(r+7,tile.width),min(b+7,tile.height)))
            tile.thumbnail((CELL-8,CELL-8),Image.Resampling.LANCZOS)
            out.alpha_composite(tile,(n*CELL+(CELL-tile.width)//2,row*CELL+CELL-4-tile.height))
            print(Path(file).name,n+1,box,tile.size)
            continue
        # A few original poses overhang the nominal quadrant by a few pixels.
        # Include a tiny gutter, then isolate the dominant connected silhouette
        # so a neighboring sprite cannot add a stray fragment to this frame.
        gutter=max(12,min(w,h)//45)
        tile=src.crop((max(0,x*w//2-gutter),max(0,y*h//2-gutter),
            min(w,(x+1)*w//2+gutter),min(h,(y+1)*h//2+gutter)))
        alpha=np.asarray(tile.getchannel("A"))
        labels,count=ndimage.label(alpha>(24 if row in (3,4,5) else 90))
        if count:
            counts=np.bincount(labels.ravel())
            counts[0]=0
            main=int(np.argmax(counts))
            coords=np.argwhere(labels==main)
            top,left=coords.min(axis=0);bottom,right=coords.max(axis=0)+1
            box=(int(left),int(top),int(right),int(bottom))
        else:
            box=None
        if not box:
            raise ValueError(f"Empty sprite: {file} level {n+1}")
        l,t,r,b=box
        tile=tile.crop((max(l-7,0),max(t-7,0),min(r+7,tile.width),min(b+7,tile.height)))
        tile.thumbnail((CELL-8,CELL-8),Image.Resampling.LANCZOS)
        out.alpha_composite(tile,(n*CELL+(CELL-tile.width)//2,row*CELL+CELL-4-tile.height))
        print(Path(file).name,n+1,box,tile.size)
out.save(sys.argv[8],lossless=True,method=6)
print("Output",out.size,Path(sys.argv[8]).stat().st_size)
