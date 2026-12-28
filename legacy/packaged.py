"""Run the reobfuscated mod and a separate test mod in an isolated 1.7.10 installation."""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent


def fixture(work, jar, eula):
    if not eula.is_file() or 'eula=true' not in eula.read_text().lower().splitlines():
        raise ValueError('Provide the eula.txt from your accepted Minecraft server installation')
    with ZipFile(jar) as archive:
        info, = json.loads(archive.read('mcmod.info'))
    name = f"EchoPantheons-1.7.10-{info['version']}.jar"
    test = ROOT / 'build/packaged-test' / f"echo-world-test-{info['version']}.jar"
    if jar.name != name or not test.is_file():
        raise ValueError('Build with legacy/gradlew reobfSmokeJar and select the JAR without -dev')
    (work / 'mods').mkdir()
    shutil.copyfile(jar, work / 'mods' / name)
    shutil.copyfile(test, work / 'mods' / test.name)
    shutil.copyfile(eula, work / 'eula.txt')
    (work / 'server.properties').write_text(
        'server-ip=127.0.0.1\nserver-port=0\nonline-mode=false\nlevel-name=echo-smoke\nlevel-type=FLAT\n'
        'level-seed=716243\ndifficulty=2\nspawn-protection=0\nview-distance=3\nenable-query=false\nenable-rcon=false\n')
    for file in ('ops', 'whitelist', 'banned-players', 'banned-ips'):
        (work / f'{file}.json').write_text('[]\n')


def run(work, java, classpath, stage):
    command = [java, '-Dfile.encoding=UTF-8', '-XX:ActiveProcessorCount=3', '-Xmx1500m',
               '-Dechopantheons.verify=true']
    if stage:
        command.append(f'-Dechopantheons.restart={stage}')
    command.extend(['-cp', classpath, 'cpw.mods.fml.relauncher.ServerLaunchWrapper', 'nogui'])
    log = work / f'packaged-{stage}.log'
    with log.open('wb') as stream:
        result = subprocess.run(command, cwd=work, stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT,
                                timeout=180)
    report = log.read_text(encoding='utf-8', errors='replace')
    receipts = [line[line.index('ECHO_'):] for line in report.splitlines() if 'ECHO_' in line]
    print('\n'.join(receipts), flush=True)
    expected = [f'ECHO_RESTART_PASS {stage} '] if stage else [
        'ECHO_CAMPAIGN_PASS 41 ', 'ECHO_CAMPAIGN_RELOAD_PASS 41 ', 'ECHO_FORGE_PASS 73 ']
    missing = [key for key in expected if not any(row.startswith(key) for row in receipts)]
    problems = ['Encountered an unexpected exception', 'FMLIndexedMessageCodec exception',
                'SimpleChannelHandlerWrapper exception', 'Caught exception from', 'Error loading saved data']
    if result.returncode or missing or any(key in report for key in problems):
        crash = sorted((work / 'crash-reports').glob('*.txt'))
        if crash:
            print(crash[-1].read_text(encoding='utf-8', errors='replace')[:4200])
        else:
            print(report[-4500:])
        raise RuntimeError(f'Forge packaged check failed at stage {stage}, missing {missing}')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('jar', type=Path, help='Packaged EchoPantheons JAR for Forge')
    parser.add_argument('eula', type=Path, help='Path to your accepted eula.txt')
    parser.add_argument('--classpath', required=True, help='Installed Forge server classpath, absolute paths, no mods')
    parser.add_argument('--restart', action='store_true', help='Exercise an interrupted ritual across four JVM launches')
    parser.add_argument('--java', default=str(Path(os.getenv('JAVA8_HOME', '')) / 'bin/java')
                        if os.getenv('JAVA8_HOME') else 'java', help='Java 8 binary')
    args = parser.parse_args()
    if not all(Path(s).is_absolute() for s in args.classpath.split(os.pathsep)):
        parser.error('Use absolute paths to the installed Forge server and its libraries')
    with tempfile.TemporaryDirectory(prefix='echo-forge-') as name:
        work = Path(name)
        fixture(work, args.jar, args.eula)
        for stage in range(1, 5) if args.restart else [0]:
            run(work, args.java, args.classpath, stage)


if __name__ == '__main__':
    main()
