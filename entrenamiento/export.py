import numpy as np,struct,sys
DIL=[1,2,4,8,16,1]; F=72
m=np.load(sys.argv[1]); C=m['ib'].shape[0]
def arr(a): a=np.asarray(a,np.float32).ravel(); s=max(np.abs(a).max()/32767,1e-12); return struct.pack('>f',s)+np.round(a/s).astype('>i2').tobytes()
b=struct.pack('>iiii',0x50554C32,F,C,len(DIL))+struct.pack(f'>{len(DIL)}i',*DIL)+arr(m['mean'])+arr(1/m['std'])
for k in range(3): b+=arr(m['iw'][k])
b+=arr(m['ib'])
for i in range(len(DIL)):
    for k in range(3): b+=arr(m[f'w{i}'][k])
    b+=arr(m[f'b{i}'])
b+=arr(m['ow'])+arr(m['ob']); open(sys.argv[2],'wb').write(b); print(len(b))
