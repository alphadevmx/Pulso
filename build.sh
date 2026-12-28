#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"; rm -rf build; mkdir -p build/{sdk,classes,dex,zip}
SDK="${AMPP_API_JAR:-lib/ampp-plugin-api-v2.jar}"
javac -encoding UTF-8 --release 8 -Xlint:-options -nowarn -cp "$ANDROID_JAR:$SDK" -d build/classes $(find src/main/java -name '*.java')
python3 - <<'P'
import pathlib
for f in pathlib.Path('build/classes').rglob('*.class'):
    f.write_bytes(f.read_bytes().replace(b'\x00\x10MethodParameters', b'\x00\x10XethodParameters'))
P
jar cf build/pulso.jar -C build/classes .
java -cp "$D8_JAR" com.android.tools.r8.D8 --release --min-api 26 --lib "${D8_LIB:-$ANDROID_JAR}" --classpath "$SDK" --output build/dex build/pulso.jar
python3 - <<'P'
import zipfile,io,hashlib,zlib,struct
d=bytearray(open('build/dex/classes.dex','rb').read()); d[12:32]=hashlib.sha1(d[32:]).digest(); d[8:12]=struct.pack('<I',zlib.adler32(bytes(d[12:])))
def add(z,n,b): i=zipfile.ZipInfo(n,(2026,12,28,0,0,0)); i.compress_type=zipfile.ZIP_DEFLATED; i.external_attr=0o644<<16; z.writestr(i,b)
b=io.BytesIO()
with zipfile.ZipFile(b,'w') as z: add(z,'classes.dex',bytes(d))
with zipfile.ZipFile('build/pulso.zip','w') as z:
    add(z,'plugin.json',open('plugin.json','rb').read()); add(z,'code.jar',b.getvalue())
    for n in ('ear.bin','deep.bin','NOTICE.txt'): add(z,'assets/'+n,open('assets/'+n,'rb').read())
P
echo "build/pulso.zip"
