"""Assemble the classpath for modern/smoke.py from an official server bundle.

Run modern/build.py first. The destination must be new. No game files or
servers are added to release artifacts, and the script never accepts an EULA.
"""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import tempfile
from urllib.parse import urlparse
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent
VERSION = '26.4.1'


def verify(data, expected):
    algorithm = {40: 'sha1', 64: 'sha256', 128: 'sha512'}[len(expected)]
    if hashlib.new(algorithm, data).hexdigest() != expected.lower():
        raise ValueError(f'Unexpected {algorithm} digest')
    return data


def download(url, digest=None):
    if urlparse(url).scheme != 'https':
        raise ValueError('Expected an HTTPS download')
    print('Fetching', url, flush=True)
    data = subprocess.check_output(['curl', '--proto', '=https', '--retry', '3', '-fsSL', url])
    return verify(data, digest) if digest else data


def mojang():
    manifest = json.loads(download('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'))
    entry, = (v for v in manifest['versions'] if v['id'] == VERSION)
    version = json.loads(download(entry['url'], entry['sha1']))
    if version['id'] != VERSION:
        raise ValueError('Minecraft version mismatch')
    server = version['downloads']['server']
    return download(server['url'], server['sha1'])


def put(folder, name, data):
    if not name or Path(name).name != name or not name.endswith('.jar'):
        raise ValueError(f'Invalid classpath entry {name!r}')
    out = folder / name
    if out.exists() and out.read_bytes() != data:
        raise ValueError(f'Two different dependencies named {name}')
    out.write_bytes(data)


def unpack(bundle, target):
    with ZipFile(bundle) as files:
        for section in ('versions', 'libraries'):
            entries = files.read(f'META-INF/{section}.list').decode().splitlines()
            if not entries or section == 'versions' and len(entries) != 1:
                raise ValueError(f'Incomplete server bundle ({section})')
            for entry in entries:
                digest, key, path = entry.split('\t')
                if section == 'versions' and key != VERSION:
                    raise ValueError(f'Expected Minecraft {VERSION}, got {key}')
                data = verify(files.read(f'META-INF/{section}/{path}'), digest)
                put(target, Path(path).name, data)


def loader(target):
    deps = json.loads((ROOT / 'dependencies.json').read_text())
    for name in ('loader.jar', 'mixin.jar'):
        path = ROOT / 'build' / 'deps' / name
        put(target, name, verify(path.read_bytes(), deps[name][1]))
    with ZipFile(target / 'loader.jar') as jar:
        libraries = json.loads(jar.read('fabric-installer.json'))['libraries']
    for lib in libraries['common'] + libraries.get('server', []):
        group, artifact, version = lib['name'].split(':')
        if artifact == 'sponge-mixin':
            if f'/{version}/' not in deps['mixin.jar'][0]:
                raise ValueError('Unexpected mixin version')
            continue
        file = f'{artifact}-{version}.jar'
        repo = lib.get('url', 'https://maven.fabricmc.net/').rstrip('/')
        relative = '/'.join([group.replace('.', '/'), artifact, version, file])
        url = repo + '/' + relative
        digest = lib.get('sha512') or lib.get('sha256') or lib.get('sha1')
        if not digest:
            digest = download(url + '.sha1').decode().split()[0]
        put(target, file, download(url, digest))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('destination', type=Path)
    parser.add_argument('--bundle', type=Path, help='Existing official bundled server JAR')
    args = parser.parse_args()
    out = args.destination
    if out.exists() or out.is_symlink():
        parser.error('Choose a new directory')
    out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=out.parent) as temp:
        target = Path(temp) / 'runtime'
        target.mkdir()
        bundle = args.bundle
        if not bundle:
            bundle = Path(temp) / 'server.jar'
            bundle.write_bytes(mojang())
        unpack(bundle, target)
        loader(target)
        print(f'{len(list(target.glob("*.jar")))} server dependencies in {out}')
        target.rename(out)


if __name__ == '__main__':
    main()
