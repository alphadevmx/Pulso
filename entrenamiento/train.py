import numpy as np,glob,jax,jax.numpy as jnp,optax,time,sys,os,functools
C=int(os.environ.get('C',80)); DIL=[1,2,4,8,16,1]; DELAY=6; F=72; STEPS=int(sys.argv[1]); rng=np.random.default_rng(1)
def target(n,lab,mask):
    T=np.zeros((n,4),np.float32); W=np.ones((n,4),np.float32)
    for k in range(4):
        if 'KSHB'[k] not in mask: W[:,k]=0
    for t,k,a in lab:
        h=(t*44100-1024)/512; i=int(round(h)); k=int(k)
        if k==4:
            W[max(0,i-3):i+4,:2]=0; continue
        for d,v in((-1,.35),(0,1.),(1,.35)):
            if 0<=i+d<n: T[i+d,k]=max(T[i+d,k],v*(1 if a>.3 else .8))
    return T,W
def load(p):
    X,T,W,N=[],[],[],[]
    for f in sorted(glob.glob(p)):
        x=np.fromfile(f,np.uint8).reshape(-1,F); t,w=target(len(x),np.load(f[:-3]+'.npy'),open(f[:-3]+'.mask').read()); X.append(x);T.append(t);W.append(w);N.append(os.path.basename(f)[:-3])
    return X,T,W,N
def init(key):
    ks=jax.random.split(key,20); he=lambda k,s,g=1.:g*jax.random.normal(k,s)*np.sqrt(2/np.prod(s[:-1]))
    p=dict(iw=he(ks[0],(3,F,C)),ib=jnp.zeros(C),ow=.1*he(ks[1],(C,4)),ob=jnp.full(4,-3.))
    for i in range(len(DIL)): p[f'w{i}']=he(ks[2+i],(3,C,C),.6); p[f'b{i}']=jnp.zeros(C)
    return p
def conv(x,w,b,d): 
    return jax.lax.conv_general_dilated(jnp.pad(x,((0,0),(2*d,0),(0,0))),w,(1,),'VALID',rhs_dilation=(d,),dimension_numbers=('NWC','WIO','NWC'))+b
def net(p,x,key=None):
    y=jax.nn.relu(conv(x,p['iw'],p['ib'],1))
    for i,d in enumerate(DIL):
        z=jax.nn.relu(conv(y,p[f'w{i}'],p[f'b{i}'],d))
        if key is not None: z=z*jax.random.bernoulli(jax.random.fold_in(key,i),.9,(z.shape[0],1,z.shape[2]))/.9
        y=y+z
    return y@p['ow']+p['ob']
def peaks(p,thr):
    o=[]
    for i in range(2,len(p)-2):
        if p[i]>=thr and p[i]>=p[i-1] and p[i]>p[i+1] and p[i]>p[i-2] and p[i]>p[i+2]: o.append(i)
    return np.array(o)
def fm(est,ref,tol=4):
    est=list(est); h=0; j=0; ref=sorted(ref); used=np.zeros(len(est),bool); e=np.array(est)
    for r in ref:
        if len(e)==0: break
        d=np.abs(e-r)+1000*used; i=d.argmin()
        if d[i]<=tol: used[i]=True; h+=1
    return h,len(est),len(ref)
def evaluate(fwd,S,mean,std,thr=(.5,.5,.5,.5),verbose=False):
    acc={}
    for x,t,w,n in zip(*S):
        q=np.asarray(jax.nn.sigmoid(fwd(jnp.asarray((x[None]/128.-mean)/std,jnp.float32)))[0])[DELAY:]
        for k in range(4):
            if w[:,k].max()==0: continue
            a=acc.setdefault(('mdb' if 'mdb' in n else 'syn',k),np.zeros(3)); a+=fm(peaks(q[:,k],thr[k]),np.where(t[:len(q),k]>=.75)[0])
    return {f"{s}:{'KSHB'[k]}":(round(2*a[0]/(a[1]+a[2]+1e-9),3),round(a[0]/(a[1]+1e-9),2),round(a[0]/(a[2]+1e-9),2)) for (s,k),a in sorted(acc.items())}
if __name__=='__main__':
    tr=load('audio/train_*.u8'); te=load('audio/test_*.u8'); print(len(tr[0]),'files',sum(map(len,tr[0]))*512/44100/3600,'h; test',len(te[0]),flush=True)
    A=np.concatenate(tr[0][::7]); mean=(A.mean(0)/128.).astype(np.float32); std=(A.std(0)/128.+.02).astype(np.float32)
    isM=np.array(['mdb' in n for n in tr[3]]); ln=np.array([len(x) for x in tr[0]],float); pr=ln*np.where(isM,.45/ln[isM].sum(),.55/ln[~isM].sum()); pr/=pr.sum()
    L=640+140; BS=20
    def batch():
        X=np.zeros((BS,L,F),np.float32);T=np.zeros((BS,L,4),np.float32);W=np.zeros((BS,L,4),np.float32)
        for b,i in enumerate(rng.choice(len(ln),BS,p=pr)):
            s=rng.integers(0,max(1,len(tr[0][i])-L)); x=tr[0][i][s:s+L]; n=len(x); X[b,:n]=x/128.; T[b,DELAY:n]=tr[1][i][s:s+n-DELAY]; W[b,140:n]=tr[2][i][s+140-DELAY:s+n-DELAY]
            X[b]*=rng.uniform(.8,1.2); X[b]+=np.interp(np.arange(F),[0,43,44,57,58,71],rng.normal(0,.03,6))*(X[b]>0)
        return (X-mean)/std,T,W
    p=init(jax.random.PRNGKey(0)); print('params',sum(v.size for v in p.values()))
    opt=optax.chain(optax.clip_by_global_norm(1.),optax.adamw(optax.warmup_cosine_decay_schedule(1e-4,2.5e-3,200,STEPS,2e-5),weight_decay=1e-3)); st=opt.init(p)
    def loss(p,X,T,W,key):
        z=net(p,X,key); l=optax.sigmoid_binary_cross_entropy(z,T); f=jnp.where(T>.5,3.5,1.)*jax.lax.stop_gradient(jnp.abs(jax.nn.sigmoid(z)-T)**.7); return (l*f*W).sum()/W.sum()
    @jax.jit
    def step(p,st,e,X,T,W,key):
        l,g=jax.value_and_grad(loss)(p,X,T,W,key); u,st=opt.update(g,st,p); p=optax.apply_updates(p,u); return p,st,jax.tree.map(lambda a,b:.997*a+.003*b,e,p),l
    fwd=lambda x:fj(ema,x); fj=jax.jit(net); ema=p; t0=time.time(); acc=0
    for i in range(STEPS):
        p,st,ema,l=step(p,st,ema,*batch(),jax.random.PRNGKey(i)); acc+=float(l)
        if (i+1)%500==0 or i==49:
            print(i+1,f'{acc/(500 if i>49 else 50):.4f}',f'{time.time()-t0:.0f}s',evaluate(fwd,te,mean,std) if i>49 else '',flush=True); acc=0 if i>49 else acc
            np.savez('model.npz',mean=mean,std=std,**{k:np.asarray(v) for k,v in ema.items()})
