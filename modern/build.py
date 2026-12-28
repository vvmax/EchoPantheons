"""Small standalone build for unobfuscated Minecraft 26.4.1. Requires Python 3, curl, JDK 25."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--check-tests', action='store_true', help='run the vertex comparison and compile server scenarios against the finished jar')
args = parser.parse_args()
root = Path(__file__).resolve().parent
common = root.parent / 'common'
build = root / 'build'
deps = build / 'deps'
deps.mkdir(parents=True, exist_ok=True)
java = os.getenv('JAVA25_HOME') or os.getenv('JAVA_HOME')
def binary(name):
    return str(Path(java) / 'bin' / name) if java else name

def verified(path, digest):
    return path.is_file() and hashlib.sha256(path.read_bytes()).hexdigest() == digest

classpath = []
for name, (url, digest) in json.loads((root / 'dependencies.json').read_text()).items():
    path = deps / name
    if not verified(path, digest):
        part = path.with_suffix('.part')
        subprocess.run(['curl', '-fsSL', '--retry', '3', url, '-o', part], check=True)
        if not verified(part, digest):
            raise ValueError('SHA-256 mismatch for ' + name)
        part.replace(path)
    if name == 'api.jar':
        with zipfile.ZipFile(path) as api:
            for entry in api.namelist():
                if entry.startswith('META-INF/jars/') and entry.endswith('.jar'):
                    module = deps / Path(entry).name
                    module.write_bytes(api.read(entry))
                    classpath.append(str(module))
    else:
        classpath.append(str(path))

classes = build / 'classes'
if classes.exists():
    shutil.rmtree(classes)
classes.mkdir()
sources = sorted(str(f) for base in (root, common) for f in (base / 'src').rglob('*.java'))
subprocess.run([binary('javac'), '--release', '25', '-proc:none', '-encoding', 'UTF-8',
                '-cp', os.pathsep.join(classpath), '-d', classes] + sources, check=True)
version = json.loads((root / 'resources/fabric.mod.json').read_text())['version']
jar = build / ('EchoPantheons-26.4.1-' + version + '.jar')
assemble = [binary('jar'), 'cf', jar]
for folder in (classes, root / 'resources', common / 'resources'):
    assemble += ['-C', folder, '.']
subprocess.run(assemble, check=True)
print(jar)
if args.check_tests:
    tests = sorted(str(f) for base in (root, common) for f in (base / 'smoke').rglob('*.java'))
    checks = sorted(str(f) for f in (root / 'check').rglob('*.java'))
    with tempfile.TemporaryDirectory(prefix='echo-test-') as target:
        subprocess.run([binary('javac'), '--release', '25', '-proc:none', '-encoding', 'UTF-8',
                        '-cp', os.pathsep.join([str(jar)] + classpath), '-d', target] + tests + checks, check=True)
        subprocess.run([binary('java'), '-cp', os.pathsep.join([target, str(jar)] + classpath),
                        'dev.echopantheons.RenderCheck'], check=True)
    print('Compiled', len(tests), 'server test sources')
