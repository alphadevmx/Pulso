import numpy as np,glob,soundfile as sf,os,sys,zlib,yaml
from scipy.signal import resample_poly,lfilter,butter,sosfilt,fftconvolve
SR=44100; R='datos/Dirt-Samples/'; M='datos/MDBDrums/MDB Drums/audio/multi-tracks/'
TEST_MDB=['Reggae','Disco','Grunge','FunkJazz','Britpop','Shadows']
def rd(f):
    x,sr=sf.read(f,always_2d=True); x=x.mean(1).astype(np.float64)
    if sr!=SR:
        from math import gcd; g=gcd(sr,SR); x=resample_poly(x,SR//g,sr//g)
    return x
def trim(x):
    p=np.abs(x).max()+1e-9; i=np.argmax(np.abs(x)>.04*p); x=x[max(0,i-20):]; return x/p
def cen(x): n=min(len(x),8192); X=np.abs(np.fft.rfft(x[:n]*np.hanning(2*n)[n:]))**2; return (X*np.fft.rfftfreq(n,1/SR)).sum()/(X.sum()+1e-12)
def bank(spec,lo=0,hi=1e9,maxd=1.6):
    o=[]
    for s in spec.split():
        g,_,pat=s.partition(':')
        for f in sorted(glob.glob(R+g+'/*')):
            b=os.path.basename(f).lower()
            if not b.endswith('.wav') or (pat and not any(p in b for p in pat.split('|'))): continue
            try: x=trim(rd(f))[:int(maxd*SR)]
            except Exception: continue
            if len(x)<200: continue
            if lo<=cen(x)<=hi: x=x*np.minimum(1,(len(x)-np.arange(len(x)))/300.); o.append((zlib.crc32(f.encode())%5==0,x))
    return o
B=None
def banks():
    global B
    B=dict(K=bank('bd 808bd clubkick hardkick kicklinn popkick reverbkick drumtraks:kick dr2:kik dr55:kick sequential:kick electro1:kick house:bd ifdrums:bd gretsch:kick',0,1300),
      S=bank('sn sd 808sd cp realclaps rs 808:cp.|rs. drumtraks:clap|rim|snare dr2:clp|snr dr55:rim|snare sequential:clap|snare electro1:snare|clap house:sn ifdrums:sd gretsch:snare|rim'),
      H=bank('808oh 808cy cc cr linnhats hc ho oc hh hh27 808:ch. drumtraks:hat|ride|crash|cabasa dr2:cht|cym|oht dr55:hat sequential:hat|crash electro1:hh|crash house:hh|oh ifdrums:hh gretsch:hat|ride|crash',3500),
      T=bank('ht lt mt sequential:tom1|tom2 tabla',0,2000),P=bank('cb perc 808:cb. drumtraks:cow hand can',500,4000,.6),
      B=bank('bass1 bass3 jungbass bass2 jvbass',0,500),X=bank('arpy pluck juno notes stab gtr sax casio moog pad rave',0,3000,4.))
    A=[]
    for d in sorted(glob.glob(M+'*')):
        n=os.path.basename(d)[11:]
        y=yaml.safe_load(open(glob.glob(d+'/*.yaml')[0])); st=[]
        for k,v in y['stems'].items():
            ins=str(v['instrument']).lower()
            if any(w in ins for w in('drum','perc','cymb','snare','kick','tabla','bongo','conga','shaker','tamb','clap','main system')): continue
            st.append((('bass' in ins),d+'/'+os.path.basename(d)+'_STEMS/'+v['filename']))
        A.append((n,st))
    B['A']=A
def e(n,d): return np.exp(-np.arange(n)/SR/d)
def filt(x,lo=None,hi=None):
    if lo: x=sosfilt(butter(2,lo/(SR/2),'high',output='sos'),x)
    if hi: x=sosfilt(butter(2,min(.95,hi/(SR/2)),'low',output='sos'),x)
    return x
def synK(r):
    n=int(r.uniform(.2,.9)*SR); f0=r.uniform(38,62); t=np.arange(n)/SR; ph=2*np.pi*np.cumsum(f0+r.uniform(60,350)*np.exp(-t/r.uniform(.01,.045)))/SR
    x=np.sin(ph)*e(n,r.uniform(.07,.4)); x+=r.uniform(0,.4)*r.standard_normal(n)*e(n,r.uniform(.001,.006)); return trim(np.tanh(r.uniform(1,3)*x)*np.minimum(1,(n-np.arange(n))/400.))
def synS(r):
    n=int(r.uniform(.12,.4)*SR); t=np.arange(n)/SR; x=r.uniform(0,.9)*np.sin(2*np.pi*r.uniform(150,300)*t*(1+.3*np.exp(-t/.02)))*e(n,r.uniform(.03,.1))
    x+=filt(r.standard_normal(n),r.uniform(300,2500),r.uniform(4000,14000))*e(n,r.uniform(.03,.14)); return trim(x)
def synH(r):
    n=int(r.uniform(.05,.4)*SR); return trim(filt(r.standard_normal(n),r.uniform(5000,9500))*e(n,r.uniform(.01,.12)))
def pick(r,k,test):
    if k in 'KSH' and r.random()<.3: x={'K':synK,'S':synS,'H':synH}[k](r)
    else:
        c=[x for t,x in B[k] if t==test] or [x for t,x in B[k]]; x=c[r.integers(len(c))]
    f=2**(r.uniform(-3,3)/12); i=np.arange(0,len(x)-1,f); x=np.interp(i,np.arange(len(x)),x)
    if k=='K' and r.random()<.2: x=filt(x,None,r.uniform(1500,6000))
    if k!='K' and r.random()<.25 and len(x)>2000: w=e(int(.5*SR),r.uniform(.05,.2))*r.standard_normal(int(.5*SR)); w/=np.sqrt((w**2).sum()); x=np.concatenate([x,np.zeros(len(w)-1)])+r.uniform(.1,.4)*fftconvolve(x,w)
    return x/(np.abs(x).max()+1e-9)
G={
 'dembow':((84,104),[[0,4,8,12],[0,8],[0,4,8,12,14]],[[3,6,11,14],[3,6,11,14],[3,7,11,14],[3,6,12]],['8','16','off','sparse','none']),
 'trap':((126,158),[[0,6,10],[0,3,10],[0,10],[0,7,11,14],[0,5,8,11]],[[8],[8],[8,15]],['16','8','roll']),
 'house':((116,132),[[0,4,8,12]],[[4,12],[4,12],[],[4,12,15]],['off','16','8']),
 'pop':((88,130),[[0,8],[0,8,10],[0,6,8],[0,7,10]],[[4,12],[4,12,15],[4,12]],['8','16','4']),
 'dnb':((165,178),[[0,10],[0,6,10]],[[4,12],[4,12,7]],['8','16']),
 'hiphop':((76,98),[[0,7,8],[0,3,8,10],[0,10]],[[4,12],[4,12,14]],['8','16','swing']),
 'cumbia':((82,104),[[0,8],[0,6,8,14]],[[4,12],[],[4,12,14]],['gallop','8']),
 'afro':((98,116),[[0,4,8,12],[0,6,8]],[[3,6,11],[3,8,14],[6,12]],['16','8']),
 'jersey':((128,142),[[0,4,8,11,14],[0,6,10,12,14]],[[4,12],[]],['8','16']),
 'ballad':((60,80),[[0,8],[0]],[[4,12],[8],[]],['8','none','4'])}
def note(r,f,n,kind):
    t=np.arange(n)/SR; at=np.minimum(1,t/kind[1])*np.minimum(1,(n-np.arange(n))/(.02*SR)); v=1+kind[2]*np.sin(2*np.pi*5.3*t)
    ph=2*np.pi*f*np.cumsum(v)/SR; return sum(np.sin(h*ph+h)/h**kind[0] for h in range(1,9) if h*f<16000)*at*np.exp(-t*kind[3])
def song(seed,test,secs=26):
    r=np.random.default_rng(seed+(10**6 if test else 0)); g=list(G)[int(r.choice(len(G),p=[.24,.14,.12,.12,.06,.1,.07,.07,.04,.04]))]; b,KP,SP,HP=G[g]; bpm=r.uniform(*b); st=60/bpm/4; N=int(secs*SR)
    lab=[]; buses={k:np.zeros(N) for k in 'KSHBMO'}
    def put(bus,x,t,a,k=None):
        i=int(t*SR)
        if i<0 or i>=N: return
        m=min(len(x),N-i); buses[bus][i:i+m]+=a*x[:m]
        if k: lab.append((t,k,a))
    k1=pick(r,'K',test); s1=pick(r,'S',test); s2=pick(r,'S',test); h1=pick(r,'H',test); h2=pick(r,'H',test); c1=pick(r,'H',test); tm=pick(r,'T',test); pc=pick(r,'P',test)
    kp=KP[r.integers(len(KP))]; sp=SP[r.integers(len(SP))]; hp=HP[r.integers(len(HP))]; sw=r.choice([0,0,.15,.33]) if g in('hiphop','house','pop') else 0
    if hp=='swing': hp,sw='8',.3
    H={'8':range(0,16,2),'16':range(16),'off':[2,6,10,14],'4':[0,4,8,12],'gallop':[0,2,3,4,6,7,8,10,11,12,14,15],'sparse':[2,10],'none':[],'roll':range(16)}[hp]
    root=r.integers(28,41); prog=[0,0]+[int(x) for x in r.choice([0,3,5,7,8,10,-2,-4],2)]; bk=r.choice(['808','sub','pluck','samp','none'],p=[.28,.22,.25,.15,.1]); bs=pick(r,'B',test)
    BP=[kp,[0,3,6,10,12],[0,2,4,6,8,10,12,14],[0,8],[0,6,12],[2,6,10,14]][r.integers(6)]; kind=(r.uniform(.8,2),r.choice([.004,.05,.2]),r.choice([0,0,.004]),r.choice([.3,2,5]))
    bars=int(secs/(16*st))+1; drop=r.random(bars)<.1; fill=r.random(bars)<.22; sub_only=r.random()<.06
    for bar in range(bars):
        T=bar*16*st; f=440*2**((root+prog[bar%4]-69)/12); tt=lambda s:T+s*st+(sw*st if s%2 else 0)+r.normal(0,.002)
        if not drop[bar] and not sub_only:
            for s in kp:
                if r.random()<.96: put('K',k1,tt(s),r.uniform(.8,1),'K')
            for s in sp: put('S',s1,tt(s),r.uniform(.8,1),'S'); (r.random()<.15) and put('S',s2,tt(s),.5)
            if r.random()<.15: q=r.integers(16); q not in sp and put('S',s2,tt(q),r.uniform(.35,.6),'S')
            for s in H: put('H',h1 if s%4 else h2,tt(s),r.uniform(.35,1),'H')
            if hp=='roll':
                for q in r.integers(0,14,2): [put('H',h1,tt(int(q))+i*st/3*2/2,r.uniform(.4,.9),'H') for i in range(1,r.integers(2,6))]
            if fill[bar]:
                kn=r.choice([2,1,1]); n0=16-int(r.choice([4,8])); 
                for i in range(int((16-n0)*kn)): put('S',s1 if r.random()<.8 else s2,T+(n0+i/kn)*st,r.uniform(.45,1),'S')
            if r.random()<.12: put('H',c1,T,.9,'H')
            if r.random()<.12: [put('O',tm,tt(int(q)),.8,'T') for q in r.integers(8,16,2)]
            if r.random()<.2: [put('O',pc,tt(int(q)),.5) for q in (3,6,10)]
        if bk!='none':
            for i,s in enumerate(BP):
                nx=(BP[i+1] if i+1<len(BP) else 16+BP[0]); d=min((nx-s)*st,1.6)*r.uniform(.6,1); n=max(800,int(d*SR)); ff=f*(1 if r.random()<.85 else r.choice([1.5,2]))
                if bk=='808': tq=np.arange(n)/SR; x=np.tanh(r.uniform(1,3)*np.sin(2*np.pi*np.cumsum(ff+(r.uniform(0,40))*np.exp(-tq/.02))/SR)*np.minimum(1,tq/.004)*np.exp(-tq*1.2)*np.minimum(1,(n-np.arange(n))/500.))
                elif bk=='sub': x=note(r,ff,n,(3,.01,0,.5))
                elif bk=='pluck': x=note(r,ff*2,n,(1.2,.003,0,3))
                else: x=bs[:n]*np.minimum(1,(min(n,len(bs))-np.arange(min(n,len(bs))))/400.)
                put('B',x/(np.abs(x).max()+1e-9),tt(s),r.uniform(.8,1),'B')
        if r.random()<.75:
            ch=[0,r.choice([3,4]),7,12]; pat=r.choice(['pad','strum','arp'])
            for s in {'pad':[0],'strum':[0,3,6,10,12],'arp':range(0,16,2)}[pat]:
                for c in (ch if pat!='arp' else [ch[(s//2)%4]]): put('M',note(r,f*2**((24+c)/12),int({'pad':16,'strum':3,'arp':2}[pat]*st*SR),kind),tt(s),.3)
    if r.random()<.7 or sub_only:
        c=[a for a in B['A'] if (a[0] in TEST_MDB)==test and a[1]]; n,stm=c[r.integers(len(c))]
        for isb,fn in stm:
            if isb or r.random()<.3: continue
            x=rd(fn); o=r.integers(max(1,len(x)-N)); x=np.resize(x[o:],N); buses['M']+=x/(np.abs(x).max()+1e-9)*r.uniform(.4,1.2)
    if r.random()<.35:
        vs=sorted(glob.glob('datos/librosadata/audio/*.hq.ogg')); vs=[v for v in vs if '-0000' in v or '-0' in os.path.basename(v)[:14]]
        if vs: x=rd(vs[r.integers(len(vs))]); x=np.resize(np.roll(x,r.integers(len(x))),N); buses['M']+=x/(np.abs(x).max()+1e-9)*r.uniform(.5,1.5)
    def nz(x): return x/(np.sqrt((x**2).mean())*4+1e-9) if np.abs(x).max()>0 else x
    if r.random()<.35:
        d=np.ones(N); L=int(.22*SR); sh=1-r.uniform(.3,.8)*np.exp(-np.arange(L)/SR/.08)
        for t,k,a in lab:
            if k=='K': i=int(t*SR); m=min(L,N-i); d[i:i+m]=np.minimum(d[i:i+m],sh[:m])
        buses['M']*=d; buses['B']*=d
    dr=10**(r.uniform(-7,7)/20)
    mk,ms,mh,mo=[np.abs(buses[k]).max()+1e-9 for k in 'KSHO']
    x=dr*(buses['K']/mk*r.uniform(.6,1)+buses['S']/ms*r.uniform(.35,.95)+buses['H']/mh*r.uniform(.08,.45)+(buses['O']/mo*.5 if mo>1e-6 else 0))+nz(buses['B'])*r.uniform(.5,1.5)+nz(buses['M'])*r.uniform(.3,1.6)
    return finish(r,x),lab
def finish(r,x):
    tilt=r.uniform(-.35,.35); x=lfilter([1,-tilt],[1],x)
    if r.random()<.15: x=filt(x,None,r.uniform(5000,12000))
    x=np.tanh(x/np.abs(x).max()*r.uniform(.8,3)); x+=r.standard_normal(len(x))*10**r.uniform(-5,-3.5); return (x/np.abs(x).max()*r.uniform(.3,.98)).astype('<f4')
def save(name,x,lab,mask):
    x.astype('<f4').tofile(f'audio/{name}.f32'); np.save(f'audio/{name}.npy',np.array([( t,'KSHBT'.index(k),a) for t,k,a in lab] or np.zeros((0,3)))); open(f'audio/{name}.mask','w').write(mask)
def mdb(aug):
    P='datos/MDBDrums/MDB Drums/'; r=np.random.default_rng(aug)
    for n,st in B['A']:
        test=n in TEST_MDB
        if test and aug: continue
        L=[l.split() for l in open(P+f'annotations/class/MusicDelta_{n}_MIX_class.txt') if l.strip()] if os.path.exists(P+f'annotations/class/MusicDelta_{n}_MIX_class.txt') else [l.split() for l in open(glob.glob(P+f'annotations/class/*{n}_*')[0]) if l.strip()]
        mp={'KD':'K','SD':'S','HH':'H','CY':'H','TT':'T','OT':'O'}; lab=[(float(t),mp[c],1.) for t,c in L if mp[c]!='O']
        if aug==0: x=rd(P+f'audio/full_mix/MusicDelta_{n}_MIX.wav')
        else:
            d=rd(P+f'audio/drum_only/MusicDelta_{n}_Drum.wav'); a=np.zeros(len(d)); src=st if r.random()<.6 else [z for z in B['A'] if z[0] not in TEST_MDB][r.integers(17)][1]
            for isb,fn in src:
                if r.random()<.25: continue
                y=rd(fn); y=np.resize(y,len(d)); a+=y/(np.sqrt((y**2).mean())*5+1e-9)*r.uniform(.3,1.4)
            x=d/(np.sqrt((d**2).mean())*5+1e-9)*10**(r.uniform(-4,8)/20)+a; f=r.uniform(.84,1.2); x=np.interp(np.arange(0,len(x)-1,f),np.arange(len(x)),x); lab=[(t/f,k,v) for t,k,v in lab]; x=finish(r,x)
        save(f"{'test' if test else 'train'}_mdb_{n}_{aug}",x/np.abs(x).max()*.9,lab,'KSH')
if __name__=='__main__':
    banks(); print({k:(len(v),sum(1 for t,_ in v if t)) if k!='A' else [(n,len(s)) for n,s in v] for k,v in B.items()},flush=True)
    a,b=int(sys.argv[1]),int(sys.argv[2])
    for i in range(a,b): x,l=song(i,False); save(f'train_syn_{i}',x,l,'KSHB')
    if a==0:
        for i in range(40): x,l=song(i,True); save(f'test_syn_{i}',x,l,'KSHB')
    for g in range(a//50,b//50): mdb(g)
