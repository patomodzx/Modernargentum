#!/usr/bin/env python3
"""Portable sources + a two-file overlay update for the original GitHub tree."""
import io
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

root = Path(__file__).resolve().parents[1]
workflow = '.github/workflows/app.yml'
files = ['README.md', 'argentum-hugo.json', 'ANALISIS.md', '.gitignore', workflow,
         'package.json', 'package-lock.json', 'tsconfig.json', 'next.config.ts', 'postcss.config.mjs',
         'drizzle.config.ts', 'eslint.config.mjs', 'android/build.gradle.kts', 'android/settings.gradle.kts',
         'android/gradle.properties', 'android/gradlew', 'android/gradlew.bat', 'android/app/build.gradle.kts',
         'android/app/proguard-rules.pro']
folders = ['src', 'scripts', 'tests', 'public/banners', 'public/fonts', 'android/app/src', 'android/native', 'android/gradle/wrapper']
downloads = root / 'public/downloads'
downloads.mkdir(parents=True, exist_ok=True)
paths = [root / f for f in files]
for folder in folders:
    paths.extend(p for p in (root / folder).rglob('*') if p.is_file() and not p.is_symlink() and '__pycache__' not in p.parts)
for f in paths:
    if f.name.startswith('.env') or f.suffix in ['.apk','.jks','.keystore','.pem','.log','.pk8','.env'] or f.name=='local.properties':
        raise ValueError('No se admite este archivo en las fuentes')
mobile=io.BytesIO()
source=downloads / 'ARGENTUM-1.4-fuentes.zip'
with ZipFile(source,'w',ZIP_DEFLATED,compresslevel=8) as archive, ZipFile(mobile,'w',ZIP_DEFLATED,compresslevel=8) as project:
    for path in sorted(paths):
        name = path.relative_to(root).as_posix()
        archive.write(path,'ARGENTUM-1.4/'+name)
        if name.startswith('android/'):
            project.write(path,name)
patch=downloads / 'ARGENTUM-1.4-GitHub.zip'
with ZipFile(patch,'w',ZIP_DEFLATED,compresslevel=6) as archive:
    archive.write(root / workflow,workflow)
    archive.writestr('argentum-android.zip',mobile.getvalue())
    archive.writestr('LEEME.txt','''ARGENTUM 1.4 · App completa
Este paquete es opcional. Para instalar en el teléfono solo necesitas la APK firmada.

Para actualizar Modernargentum sin mezclar el módulo Java antiguo:
1. Extrae SOLO el ZIP exterior. Usa una rama de prueba y guarda una copia del workflow anterior.
2. Sube argentum-android.zip SIN DESCOMPRIMIR a la raíz de tu repositorio (al lado del index.html antiguo).
3. Reemplaza el contenido de .github/workflows/app.yml con el archivo del mismo nombre. Si no ves .github, muestra los archivos ocultos. No publiques .env ni archivos de firma.
4. Confirma ambos cambios. Para ejecutar manualmente, App completa debe existir en la rama predeterminada. Selecciona la rama con los dos archivos al ejecutar Actions > App completa > Run workflow.
5. Deja sin marcar la firma privada para una prueba. Descarga el artefacto argentum-apk y extrae ARGENTUM-1.4.apk. Esta variante de prueba se instala al lado de 1.1; la firma de prueba de otro entorno puede ser distinta.

El flujo compila el módulo aislado de argentum-android.zip, no los .kt sueltos de antes. Si quieres editar las fuentes, utiliza el ZIP completo en una rama limpia. Con el ZIP completo no dejes argentum-android.zip en la raíz, porque tiene prioridad. Para la variante release usa solo una clave privada propia configurada en GitHub Secrets como indica README. El instalador no incluye credenciales de Hugo.
''')
for target in [source,patch]:
    with ZipFile(target) as archive:
        assert archive.testzip() is None
        print(f'{target.name}: {len(archive.namelist())} archivos comprobados')
