import numpy as np,glob,subprocess,sys
def fm(est,ref,tol=.05):
    est=np.array(est); used=np.zeros(len(est),bool); h=0
    for r in ref:
        if len(est)==0: break
        d=np.abs(est-r)+1000*used; i=d.argmin()
        if d[i]<=tol: used[i]=True; h+=1
    return np.array([h,len(est),len(ref)],float)
fs=sorted(glob.glob('audio/test_*.f32')); r=subprocess.run(['java','-cp',sys.argv[1] if len(sys.argv)>1 else 'classes2','studio.alpha.pulso.dsp.Dump','../assets/ear.bin','44100']+fs,capture_output=True,text=True); print(r.stderr.splitlines()[-1])
acc={}; conf=np.zeros((4,4)); off=[]
for f in fs:
    E=np.loadtxt(f[:-4]+'.ev',ndmin=2).reshape(-1,3); L=np.load(f[:-4]+'.npy'); g='real' if 'mdb' in f else 'urbano'
    for k in range(4 if g=='urbano' else 3):
        e=E[E[:,1]==k][:,0]; ref=np.unique(L[L[:,1]==k][:,0].round(3)); T=L[L[:,1]==4][:,0]
        if k<2 and len(T): e=np.array([x for x in e if np.abs(T-x).min()>.05])
        a=acc.setdefault((g,k),np.zeros(3)); a+=fm(e,ref); 
        for x in e: 
            if len(ref) and np.abs(ref-x).min()<.05: off.append(x-ref[np.abs(ref-x).argmin()])
    if g=='urbano':
        B=L[L[:,1]==3][:,0]; K=L[L[:,1]==0][:,0]; lone=[b for b in B if not len(K) or np.abs(K-b).min()>.06]; k=E[E[:,1]==0][:,0]; conf[0,0]+=sum(len(k)>0 and np.abs(k-b).min()<.05 for b in lone); conf[0,1]+=len(lone)
for (g,k),a in sorted(acc.items()): print(g,['bombo','caja','hihat','bajo'][k],'F=%.2f P=%.2f R=%.2f'%(2*a[0]/(a[1]+a[2]),a[0]/a[1],a[0]/a[2]))
print('notas de bajo solas tomadas por bombo: %.1f%%'%(100*conf[0,0]/conf[0,1]),' desfase mediano %+.1f ms'%(1000*np.median(off)))
