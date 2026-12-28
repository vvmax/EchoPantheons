"""Verify the two mod jars from this checkout, with no Minecraft runtime."""
import argparse
from hashlib import sha256
import json
import os
from pathlib import Path
import subprocess
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = 'dev/echopantheons/'
MOD = 'echopantheons'


def require(valid, problem):
    if not valid:
        raise ValueError(problem)


def resources(forge):
    native = 'legacy/src/main/resources' if forge else 'modern/resources'
    expected = {}
    for folder in (ROOT / 'common/resources', ROOT / native):
        for file in sorted(folder.rglob('*')):
            if not file.is_file():
                continue
            name = file.relative_to(folder).as_posix()
            if forge:
                name = name.replace('/textures/item/', '/textures/items/')
                name = name.replace('/textures/block/', '/textures/blocks/')
            require(name not in expected, f'duplicate input resource {name}')
            expected[name] = file
    return expected


def classes(folder):
    return {p.relative_to(folder).with_suffix('.class').as_posix() for p in folder.rglob('*.java')}


def verify(file, version, forge):
    expected = resources(forge)
    java = 8 if forge else 25
    game = '1.7.10' if forge else '26.4.1'
    native = 'legacy/src/main/java' if forge else 'modern/src'
    required = classes(ROOT / 'common/src') | classes(ROOT / native)
    forbidden = classes(ROOT / 'common/smoke') | classes(ROOT / 'legacy/src/smoke/java') | classes(ROOT / 'modern/smoke')
    forbidden.update(classes(ROOT / 'modern/check'))
    forbidden.update(PACKAGE + p.stem + '.class' for d in ('tests', 'tools', 'tools/frames', 'tools/ticks') for p in (ROOT / d).glob('*.java'))
    with ZipFile(file) as jar:
        entries = [i.filename for i in jar.infolist() if not i.is_dir()]
        names = set(entries)
        require(len(names) == len(entries), f'{file} has duplicate entries')
        missing = (expected.keys() | required) - names
        require(not missing, f'{file} missing {sorted(missing)[:10]}')
        total = 0
        for name in sorted(names):
            if name in expected:
                data = jar.read(name)
                require(data == expected[name].read_bytes(), f'{file} stale resource {name}')
                if name.endswith(('.json', '.info')):
                    json.loads(data)
            elif name.endswith('.class'):
                require(name.startswith(PACKAGE), f'{file} bundled class {name}')
                base = name.split('$', 1)[0] + '.class' if '$' in name else name
                require(base not in forbidden, f'{file} test class {name}')
                data = jar.read(name)
                require(data[:4] == b'\xca\xfe\xba\xbe' and int.from_bytes(data[6:8], 'big') == java + 44,
                        f'{file} wrong JVM target for {name}')
                total += 1
            else:
                require(name.startswith('META-INF/'), f'{file} unexpected resource {name}')
        if forge:
            info, = json.loads(jar.read('mcmod.info'))
            require(info['modid'] == MOD and info['mcversion'] == game, 'Forge identification')
            require(version.encode('ascii') in jar.read(PACKAGE + 'EchoForge.class'), 'Forge annotation version')
        else:
            info = json.loads(jar.read('fabric.mod.json'))
            require(info['id'] == MOD and info['depends']['minecraft'] == game, 'Fabric identification')
            for group in ('main', 'client'):
                for entry in info['entrypoints'][group]:
                    require(entry.replace('.', '/') + '.class' in names, 'missing ' + entry)
            for path in info['mixins']:
                config = json.loads(jar.read(path))
                for mixin in config['mixins'] + config['client']:
                    name = (config['package'] + '.' + mixin).replace('.', '/') + '.class'
                    require(name in names, 'missing ' + name)
        require(info['version'] == version, f'{file} version mismatch')
    print(f'{file.name}  Java {java}  {len(expected)} resources  {total} classes  SHA256 {sha256(file.read_bytes()).hexdigest()}')


def main():
    version = json.loads((ROOT / 'modern/resources/fabric.mod.json').read_bytes())['version']
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--forge', type=Path, default=ROOT / f'legacy/build/libs/EchoPantheons-1.7.10-{version}.jar')
    parser.add_argument('--fabric', type=Path, default=ROOT / f'modern/build/EchoPantheons-26.4.1-{version}.jar')
    args = parser.parse_args()
    verify(args.forge, version, True)
    verify(args.fabric, version, False)
    home = os.environ.get('JAVA25_HOME') or os.environ.get('JAVA_HOME')
    java = str(Path(home) / 'bin/java') if home else 'java'
    subprocess.run([java, str(ROOT / 'tools/CheckInterfaces.java'), str(args.forge), str(args.fabric)], check=True)


if __name__ == '__main__':
    main()
