from pathlib import Path
import base64
root=Path(__file__).resolve().parent
for folder,name in [('greeting','creator51.gif'),('offline','chibi_sin_internet.gif'),('lyrics','chibi_baile.gif')]:
    parts=sorted((root/'recovery'/folder).glob('*.b64'))
    data=base64.b64decode(''.join(p.read_text().strip() for p in parts),validate=True)
    assert data[:6] in (b'GIF87a',b'GIF89a')
    (root/'interfaz'/name).write_bytes(data)
    print(name,len(data))
