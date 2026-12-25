"""Run the Kotlin project selected by the 'App completa' archive workflow in isolation.
Only run against your own generated artifact. CI runner auth and publishing are intentionally not emulated.
"""
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZipFile
from subprocess import run
import os
import yaml

root = Path(__file__).resolve().parents[1]
workflow='.github/workflows/app.yml'
with TemporaryDirectory() as run_dir:
    work=Path(run_dir)/'repo';work.mkdir()
    temp=Path(run_dir)/'runner';temp.mkdir()
    with ZipFile(root/'public/downloads/ARGENTUM-1.4-GitHub.zip') as archive:
        assert archive.read(workflow)==(root/workflow).read_bytes()
        archive.extractall(work)
    parsed=yaml.safe_load((work/workflow).read_text())
    assert parsed['name']=='App completa'
    steps=parsed['jobs']['apk']['steps']
    scripts={s['name']:s['run'] for s in steps if 'run' in s}
    for name,script in scripts.items():
        run(['bash','-n','-c',script],check=True)
    env={k:v for k,v in os.environ.items() if k not in ['GEMINI_API_KEY','DATABASE_URL','GOOGLE_API_KEY']}
    env.update(RUNNER_TEMP=str(temp),GITHUB_ENV=str(temp/'vars'),GITHUB_WORKSPACE=str(work),RELEASE='false')
    for label in ['Elegir el proyecto','Probar y compilar','Comprobar APK']:
        shell=next(v for k,v in scripts.items() if k.startswith(label))
        run(['bash','-c',shell],cwd=work,env=env,check=True)
        if label.startswith('Elegir'):
            project=(temp/'vars').read_text().strip().split('=',1)[1];env['PROJECT']=project
            assert Path(project).is_relative_to(temp)
    with ZipFile(work/'ARGENTUM-1.4.apk') as a,ZipFile(root/'public/downloads/ARGENTUM-1.4.apk') as b:
        for asset in ('assets/app/index.html','assets/app/upgrade.js','assets/lab/editor.js','assets/lab/presets.json','lib/arm64-v8a/libargtouch.so','lib/armeabi-v7a/libargtouch.so'):
            assert a.read(asset)==b.read(asset),asset
    print('Isolated App completa archive compiled and verified successfully')
