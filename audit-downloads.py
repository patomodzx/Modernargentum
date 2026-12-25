"""Checks the exported deliverables. No secret values are printed or bundled."""
from pathlib import Path
from zipfile import ZipFile
import os
import io
import re

root = Path(__file__).resolve().parents[1]
private = os.getenv('GEMINI_API_KEY', '').strip().encode()
blocked = {'.env','.env.local','local.properties','debug.keystore','release.keystore'}
def check(blob):
    assert blob.testzip() is None
    for item in blob.namelist():
        assert Path(item).name not in blocked and not item.endswith(('.jks','.keystore','.pk8','.env','.pem'))
        contents=blob.read(item)
        assert not private or private not in contents, 'Unexpected secret in artifact'
        assert not re.search(rb'\b(?:AIza[\w-]{31,}|AQ\.[\w-]{40,})',contents), 'Check for private key in export'
        if item=='argentum-android.zip':
            with ZipFile(io.BytesIO(contents)) as mobile:
                check(mobile)
                assert 'android/gradle/wrapper/gradle-wrapper.jar' in mobile.namelist()
                assert 'android/app/src/main/assets/lab/presets.json' in mobile.namelist()
    print(f'{len(blob.namelist())} archivos verificados; sin la credencial del servidor.')
for filename in ('ARGENTUM-1.4.apk','ARGENTUM-1.4-fuentes.zip','ARGENTUM-1.4-GitHub.zip'):
    print(filename)
    with ZipFile(root/'public'/'downloads'/filename) as blob: check(blob)
