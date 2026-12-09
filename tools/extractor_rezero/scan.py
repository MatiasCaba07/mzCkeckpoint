import sys,os,struct,zlib,gzip,pickle,collections
import numpy as np
from multiprocessing import Pool
W,OUT=(sys.argv+['',''])[1:3]
from nbt import load
def py(t):
    if isinstance(t,dict): return {k:py(v) for k,v in t.items()}
    if isinstance(t,list): return [py(v) for v in t]
    if isinstance(t,np.ndarray): return t.tolist()
    return t
def chunks(path,errs):
    if os.path.getsize(path)<8192: return
    data=open(path,'rb').read()
    for i in range(1024):
        loc=struct.unpack('>I',data[i*4:i*4+4])[0]
        if not loc: continue
        off=(loc>>8)*4096
        try:
            n,c=struct.unpack('>IB',data[off:off+5])
            if c&128: errs.append((path,i,'external .mcc')); continue
            body=data[off+5:off+4+n]
            raw=zlib.decompress(body) if c==2 else gzip.decompress(body) if c==1 else body
            yield load(raw)
        except Exception as ex: errs.append((path,i,repr(ex)[:80]))
NAT=set('''air cave_air void_air stone deepslate granite diorite andesite tuff calcite dirt coarse_dirt rooted_dirt grass_block podzol mycelium mud sand red_sand gravel clay sandstone red_sandstone water lava bedrock snow snow_block powder_snow ice packed_ice blue_ice grass tall_grass fern large_fern dead_bush seagrass tall_seagrass kelp kelp_plant lily_pad vine glow_lichen moss_block moss_carpet azalea flowering_azalea big_dripleaf small_dripleaf big_dripleaf_stem spore_blossom hanging_roots cave_vines cave_vines_plant dripstone_block pointed_dripstone amethyst_block budding_amethyst amethyst_cluster small_amethyst_bud medium_amethyst_bud large_amethyst_bud smooth_basalt basalt magma_block obsidian infested_stone infested_deepslate sculk sculk_vein sculk_sensor sculk_shrieker sculk_catalyst dandelion poppy blue_orchid allium azure_bluet red_tulip orange_tulip white_tulip pink_tulip oxeye_daisy cornflower lily_of_the_valley sunflower lilac rose_bush peony brown_mushroom red_mushroom brown_mushroom_block red_mushroom_block mushroom_stem sugar_cane cactus bamboo sweet_berry_bush pumpkin melon cocoa bee_nest netherrack soul_sand soul_soil blackstone glowstone nether_quartz_ore nether_gold_ore ancient_debris crimson_nylium warped_nylium crimson_roots warped_roots crimson_fungus warped_fungus nether_sprouts weeping_vines weeping_vines_plant twisting_vines twisting_vines_plant shroomlight nether_wart_block warped_wart_block fire soul_fire terracotta orange_terracotta yellow_terracotta brown_terracotta red_terracotta white_terracotta light_gray_terracotta bubble_column suspicious_sand suspicious_gravel'''.split())
def natural(n):
    n=n.split(':')[-1]
    return n in NAT or n.endswith('_ore') or n.endswith('_leaves') or (n.endswith('_log') and not n.startswith('stripped')) or n.startswith('raw_') or n.endswith('_sapling') or 'coral' in n or n in('crimson_stem','warped_stem','mangrove_roots','muddy_mangrove_roots','mangrove_propagule')
AIR={'minecraft:air','minecraft:cave_air','minecraft:void_air','minecraft:barrier','minecraft:light','minecraft:structure_void'}
def region(args):
    dim,f=args
    rx,rz=map(int,f.split('.')[1:3])
    errs=[];names=[];nid={}
    def gid(n):
        if n not in nid: nid[n]=len(names);names.append(n)
        return nid[n]
    gid('minecraft:air')
    top=np.zeros((512,512),np.uint16); h=np.full((512,512),-999,np.int16)
    solid=np.zeros((512,512),np.uint16); sh=np.full((512,512),-999,np.int16)  # ground ignoring plants/leaves/logs
    gen=np.zeros((512,512),bool)
    sections=[];bes=[];ents=[];structs=[];counts=collections.Counter();chunkinfo=[]
    base=f'{W}/{dim}'
    for ch in chunks(f'{base}region/{f}',errs):
        cx=ch['xPos']; cz=ch['zPos']
        status=ch['Status'] if 'Status' in ch else '?'
        chunkinfo.append((cx,cz,status,ch['InhabitedTime'] if 'InhabitedTime' in ch else 0))
        ox=(cx-rx*32)*16; oz=(cz-rz*32)*16
        if not(0<=ox<512 and 0<=oz<512): errs.append((f,cx,'misplaced chunk'));continue
        gen[oz:oz+16,ox:ox+16]=status.endswith('full')
        ct=np.zeros((16,16),np.uint16);chh=np.full((16,16),-999,np.int16);cs=ct.copy();csh=chh.copy()
        secs=sorted(ch['sections'],key=lambda s:-s['Y']) if 'sections' in ch else []
        for s in secs:
            if 'block_states' not in s: continue
            bs=s['block_states']; pal=[p['Name'] for p in bs['palette']]
            if all(p in AIR for p in pal): continue
            sy=s['Y']
            if len(pal)==1 or 'data' not in bs: idx=np.zeros(4096,np.int64)
            else:
                b=max(4,(len(pal)-1).bit_length()); per=64//b
                a=bs['data'].astype(np.int64).view(np.uint64)
                idx=((a[:,None]>>(np.arange(per,dtype=np.uint64)*np.uint64(b)))&np.uint64((1<<b)-1)).ravel()[:4096].astype(np.int64)
            g=np.array([gid(p) for p in pal],np.uint16)
            bc=np.bincount(idx,minlength=len(pal))
            for p,c in zip(pal,bc):
                if c and p not in AIR: counts[p]+=int(c)
            vol=idx.reshape(16,16,16)  # y,z,x
            art=np.array([not natural(p) for p in pal])
            if art.any():
                m=art[vol]
                n=int(m.sum())
                if n:
                    yy,zz,xx=np.nonzero(m)
                    c=np.bincount(vol[m],minlength=len(pal))
                    sections.append((cx,sy,cz,n,int(xx.min()),int(xx.max()),int(yy.min()),int(yy.max()),int(zz.min()),int(zz.max()),{pal[i]:int(c[i]) for i in np.nonzero(c)[0]}))
            for arr,arrh,skip in ((ct,chh,lambda p:p in AIR),(cs,csh,lambda p:p in AIR or p.endswith(('_leaves','_log','grass','fern','vine','snow')) and not p.endswith('grass_block') or p.endswith('mushroom_block'))):
                need=chh if False else arrh
                if (need>-999).all(): continue
                ok=np.array([not skip(p) for p in pal])
                m=ok[vol]
                has=m.any(0)&(arrh==-999)
                if has.any():
                    yt=15-np.argmax(m[::-1],axis=0)
                    zz,xx=np.nonzero(has)
                    arr[zz,xx]=g[vol[yt[zz,xx],zz,xx]]
                    arrh[zz,xx]=sy*16+yt[zz,xx]
        top[oz:oz+16,ox:ox+16]=ct;h[oz:oz+16,ox:ox+16]=chh;solid[oz:oz+16,ox:ox+16]=cs;sh[oz:oz+16,ox:ox+16]=csh
        if 'block_entities' in ch:
            for be in ch['block_entities']: bes.append(py(be))
        if 'structures' in ch and 'starts' in ch['structures']:
            for k,v in ch['structures']['starts'].items():
                if v['id']!='INVALID':
                    bb=[py(c['BB']) for c in v['Children'] if 'BB' in c]
                    structs.append((k,v['ChunkX'],v['ChunkZ'],bb))
        if 'entities' in ch:
            for e in ch['entities']: ents.append(py(e))
    ep=f'{base}entities/{f}'
    if os.path.exists(ep):
        for ch in chunks(ep,errs):
            for e in ch['Entities']: ents.append(py(e))
    tag=(dim.strip('/') or 'ow')+'_'+f[:-4]
    np.savez_compressed(f'{OUT}/{tag}.npz',top=top,h=h,solid=solid,sh=sh,gen=gen,names=np.array(names))
    pickle.dump(dict(dim=dim,rx=rx,rz=rz,sections=sections,bes=bes,ents=ents,structs=structs,counts=counts,chunks=chunkinfo,errs=errs),open(f'{OUT}/{tag}.pkl','wb'))
    return tag,len(chunkinfo),len(errs)
if __name__=='__main__':
    jobs=[(d,f) for d in('','DIM-1/') for f in sorted(os.listdir(f'{W}/{d}region')) if os.path.getsize(f'{W}/{d}region/{f}')>0]
    with Pool(os.cpu_count()) as p:
        res=list(p.imap_unordered(region,jobs))
    print(len(res),sum(r[1] for r in res),sum(r[2] for r in res))
