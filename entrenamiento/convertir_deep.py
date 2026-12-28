import numpy as np,zipfile,pickle,io,collections,struct
P='datos/ADTOF-pytorch/data/adtof_frame_rnn_pytorch_weights.pth'
def weights():
    z=zipfile.ZipFile(P); root='adtof_frame_rnn_pytorch_weights/'
    class St: pass
    def rebuild(st,off,size,stride,*a):
        dt,key=st; b=np.frombuffer(z.read(root+'data/'+key),dt); return np.lib.stride_tricks.as_strided(b[off:],size,[k*b.itemsize for k in stride]).copy() if size else b[off]
    class U(pickle.Unpickler):
        def find_class(self,m,n):
            if (m,n)==('collections','OrderedDict'): return collections.OrderedDict
            if (m,n)==('torch._utils','_rebuild_tensor_v2'): return rebuild
            if m=='torch' and n in('FloatStorage','LongStorage','DoubleStorage'): return {'FloatStorage':'<f4','LongStorage':'<i8','DoubleStorage':'<f8'}[n]
            raise pickle.UnpicklingError(m+'.'+n)
        def persistent_load(self,t): return (t[1],t[2])
    return U(io.BytesIO(z.read(root+'data.pkl'))).load()
W=weights(); W=W.get('model_weights',W)
W={k:np.asarray(v,np.float64) for k,v in W.items() if getattr(v,'ndim',0)>0}
def arr(a): a=np.asarray(a).ravel(); s=max(np.abs(a).max()/32767,1e-12); return struct.pack('>f',s)+np.round(a/s).astype('>i2').tobytes()
b=struct.pack('>i',0x50554C44)
for q in(0,1):
    for c,n in((0,2),(3,5)):
        p=f'cnn_blocks.{q}.'; g=W[p+f'{n}.weight']/np.sqrt(W[p+f'{n}.running_var']+1e-3)
        b+=arr(W[p+f'{c}.weight'])+arr(W[p+f'{c}.bias'])+arr(g)+arr(W[p+f'{n}.bias']-g*W[p+f'{n}.running_mean'])
for l in range(3):
    for s in('','_reverse'):
        p=f'gru_layers.{l}.'; b+=arr(W[p+'weight_ih_l0'+s].T)+arr(W[p+'weight_hh_l0'+s].T)+arr(W[p+'bias_ih_l0'+s])+arr(W[p+'bias_hh_l0'+s])
i=[0,1,3,4]; b+=arr(W['output_layer.weight'][i].T)+arr(W['output_layer.bias'][i]); open('../assets/deep.bin','wb').write(b); print(len(b))
