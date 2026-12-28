"""Run campaign, restart, terrain or tick tests on loopback-only Fabric servers in a temporary world."""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import time

root = Path(__file__).resolve().parent
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('runtime', type=Path, help='Flat folder of Fabric Loader, unbundled server and runtime dependency jars')
parser.add_argument('eula', type=Path, help='Your existing server EULA file')
modes = parser.add_mutually_exclusive_group()
modes.add_argument('--restart', action='store_true', help='Exercise an interrupted ritual across four JVM launches')
modes.add_argument('--study', type=Path, help='Run the optional real-tick study into a new CSV instead of the campaign')
modes.add_argument('--terrain', type=Path, help='Survey natural generation on normal terrain into a new CSV')
parser.add_argument('--terrain-seed', type=int, default=716243)
parser.add_argument('--districts', type=int, default=9, choices=range(1, 17))
parser.add_argument('--rounds', type=int, default=4, choices=range(1, 5))
parser.add_argument('--ticks', type=int, default=400, help='Measured ticks per scene, 160 to 2400')
args = parser.parse_args()
if args.terrain and (args.terrain.exists() or not -(2**63) <= args.terrain_seed < 2**63 or args.terrain_seed == 0):
    parser.error('Choose an unused terrain CSV and a nonzero signed long seed')
if args.study and (args.study.exists() or not 160 <= args.ticks <= 2400):
    parser.error('Choose an unused study filename and 160 to 2400 ticks')
java = os.getenv('JAVA25_HOME') or os.getenv('JAVA_HOME')
cmd = [str(Path(java) / 'bin/java') if java else 'java', '-Xmx2500m', '-Dechopantheons.verify=true', '-cp', str(args.runtime.resolve() / '*'),
       'net.fabricmc.loader.impl.launch.knot.KnotServer', 'nogui']
catalog = root.parent / 'common/resources/assets/echopantheons/roster.tsv'
ids = [r.split('\t')[0] for r in catalog.read_text(encoding='utf-8').splitlines()]

def install_checks(world):
    def binary(name):
        return str(Path(java) / 'bin' / name) if java else name
    classes = world / 'test-classes'
    classes.mkdir()
    sources = sorted(str(f) for base in (root, root.parent / 'common') for f in (base / 'smoke').rglob('*.java'))
    cp = os.pathsep.join([str(root / 'build/deps/*'), str(world / 'mods/*')])
    subprocess.run([binary('javac'), '--release', '25', '-encoding', 'UTF-8', '-proc:none', '-cp', cp,
                    '-d', classes] + sources, check=True)
    (classes / 'fabric.mod.json').write_text(json.dumps({
        'schemaVersion': 1, 'id': 'echotest', 'name': 'Echo world test', 'version': '1.0.0',
        'environment': 'server', 'entrypoints': {'main': ['dev.echopantheons.WorldCheck']},
        'depends': {'echopantheons': '*'}
    }))
    subprocess.run([binary('jar'), 'cf', world / 'mods/echotest.jar', '-C', classes, '.'], check=True)

def terrain(world):
    output = args.terrain.resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    launch = cmd[:1] + ['-Xmx4G', '-XX:ActiveProcessorCount=2', '-Dechopantheons.terrain=' + str(output),
                        '-Dechopantheons.terrain.districts=' + str(args.districts)] + cmd[2:]
    log = world / 'server.log'
    with log.open('w') as stream:
        process = subprocess.run(launch, cwd=world, stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT,
                                 timeout=250 + args.districts * 55)
    data = log.read_text()
    tag = 'ECHO_TERRAIN_PASS Fabric seed %d ' % args.terrain_seed
    if process.returncode or tag not in data or not output.is_file() or 'Encountered an unexpected exception' in data:
        pos = data.find('Encountered an unexpected exception')
        raise RuntimeError(data[pos:pos+4200] if pos >= 0 else data[-3600:])
    print(next(line[line.index(tag):] for line in data.splitlines() if tag in line), flush=True)


def study(world):
    output = args.study.resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    launch = cmd[:1] + ['-Dechopantheons.study=' + str(output), '-Dechopantheons.study.rounds=' + str(args.rounds),
                        '-Dechopantheons.study.ticks=' + str(args.ticks), '-XX:ActiveProcessorCount=3', '-Xms1G'] + cmd[1:]
    log = world / 'server.log'
    with log.open('w') as stream:
        process = subprocess.Popen(launch, cwd=world, stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT)
        try:
            process.wait(timeout=240+args.rounds*4*(170+args.ticks)//10)
        finally:
            if process.poll() is None:
                process.terminate()
                process.wait(timeout=30)
    text = log.read_text()
    if process.returncode or 'ECHO_STUDY_PASS' not in text or not output.is_file():
        pos = text.find('Encountered an unexpected exception')
        raise RuntimeError(text[pos:pos+4200] if pos >= 0 else text[-3600:])
    for line in text.splitlines():
        if 'ECHO_STUDY_' in line or "Can't keep up" in line:
            print(line, flush=True)

def restart(world):
    for attempt in range(1, 5):
        log = world / ('restart-%d.log' % attempt)
        launch = cmd[:1] + ['-Dechopantheons.restart=' + str(attempt)] + cmd[1:]
        with log.open('w') as stream:
            process = subprocess.run(launch, cwd=world, stdin=subprocess.DEVNULL, stdout=stream, stderr=subprocess.STDOUT,
                                     timeout=150)
        text = log.read_text()
        tag = 'ECHO_RESTART_PASS %d ' % attempt
        if process.returncode or tag not in text or 'Encountered an unexpected exception' in text:
            pos = text.find('AssertionError')
            raise RuntimeError(text[pos:pos+4200] if pos >= 0 else text[-3600:])
        print(next(line[line.index(tag):] for line in text.splitlines() if tag in line), flush=True)


def phase(world, create):
    log = world / 'server.log'
    with log.open('w') as stream:
        launch = cmd[:1] + ['-Dechopantheons.campaign=' + str(create).lower()] + cmd[1:]
        process = subprocess.Popen(launch, cwd=world, stdin=subprocess.PIPE, stdout=stream, stderr=subprocess.STDOUT, text=True)
        def send(s):
            process.stdin.write(s + '\n')
            process.stdin.flush()
        def until(token, seconds=100):
            for _ in range(seconds * 4):
                if token in log.read_text():
                    return
                if process.poll() is not None:
                    break
                time.sleep(.25)
            data = log.read_text()
            error = data.find('Encountered an unexpected exception')
            raise RuntimeError('Waiting for ' + token + '\n' + (data[error:error+3400] if error >= 0 else data[-2400:]))
        try:
            until('Done (')
            until('ECHO_WORKBENCH_PASS')
            until('ECHO_CAMPAIGN_PASS' if create else 'ECHO_CAMPAIGN_RELOAD_PASS')
            if not create:
                until('ECHO_FABRIC_RECOVERY_PASS')
            if create:
                data = log.read_text()
                for step in ('PALETTE', 'RELICS', 'PARTY', 'ARRIVAL', 'MOVES', 'NAVIGATION', 'DISTRICT', 'PLANTS'):
                    if 'ECHO_CAMPAIGN_' + step + '_PASS' not in data:
                        raise RuntimeError('Missing campaign result for ' + step)
            send('forceload add 0 0 95 95')
            send('execute in echopantheons:interworld run forceload add 8 8')
            time.sleep(3)
            if create:
                send('execute in echopantheons:interworld run setblock 8 69 8 echopantheons:rift_floor')
                # Alpha had no EchoAttack, EchoRaid or EchoParent. Freeze these two extra
                # fixtures so the serialized clock can be compared after a real restart.
                send('summon echopantheons:loki 90 91 90 {Tags:["old_copy"],NoAI:1b,PersistenceRequired:1b,'
                     'NoGravity:1b,EchoStep:2,EchoSeals:5,EchoClone:1b,EchoLife:136}')
                send('summon echopantheons:echo_sentry 90 91 80 {Tags:["old_guard"],NoAI:1b,PersistenceRequired:1b,'
                     'NoGravity:1b,EchoStep:3,EchoSeals:0,EchoLife:0,EchoClone:0b}')
                for i, key in enumerate(ids):
                    send('summon echopantheons:%s %d 90 %d {Tags:["ep_test"],PersistenceRequired:1b,NoGravity:1b}' %
                         (key, 4+10*(i % 9), 4+10*(i // 9)))
            time.sleep(2)
            for key in ids:
                send('execute if entity @e[type=echopantheons:%s,tag=ep_test] run say loaded_ep_%s!' % (key, key))
            send('execute in echopantheons:interworld if block 8 69 8 echopantheons:rift_floor run say loaded_ep_dimension!')
            send('execute as @e[type=echopantheons:loki,tag=old_copy,nbt={EchoStep:2,EchoSeals:5,EchoClone:1b,'
                 'EchoLife:136}] if data entity @s EchoAttack run say loaded_ep_old_copy!')
            send('execute as @e[type=echopantheons:echo_sentry,tag=old_guard,nbt={EchoStep:3}] '
                 'unless entity @s[nbt={NoGravity:1b}] if data entity @s EchoAttack run say loaded_ep_old_guard!')
            send('say end_ep_check')
            until('end_ep_check')
            send('save-all flush')
            send('stop')
            process.wait(timeout=45)
            data = log.read_text()
            errors = [line for line in data.splitlines() if "/ERROR]" in line and "yggdrasil" not in line]
            if errors:
                raise RuntimeError("\n".join(errors[:12]))
            missing = [key for key in ids if 'loaded_ep_' + key + '!' not in data]
            for fixture in ['old_guard', 'old_copy']:
                if 'loaded_ep_' + fixture + '!' not in data:
                    raise RuntimeError('Alpha entity not restored: ' + fixture + '\n' + data[-1800:])
            if 'loaded_ep_dimension!' not in data:
                raise RuntimeError('Interworld failed to persist')
            if missing or process.returncode or 'Encountered an unexpected exception' in data:
                raise RuntimeError(str(missing) + '\n' + data[-2200:])
            for line in data.splitlines():
                if 'ECHO_WORKBENCH_PASS' in line or 'ECHO_CAMPAIGN_' in line or 'ECHO_FABRIC_RECOVERY_PASS' in line:
                    print(line[line.index('ECHO_'):], flush=True)
            print('Spawn' if create else 'Reload', len(ids), flush=True)
        finally:
            if process.poll() is None:
                process.terminate()
                process.wait(timeout=30)

with tempfile.TemporaryDirectory(prefix='echopantheons-') as tmp:
    world = Path(tmp)
    (world / 'mods').mkdir()
    shutil.copy(args.eula, world / 'eula.txt')
    shutil.copy(root / 'build/deps/api.jar', world / 'mods')
    shutil.copy(root / ("build/EchoPantheons-26.4.1-" + json.loads((root / "resources/fabric.mod.json").read_text())["version"] + ".jar"), world / 'mods')
    (world / 'server.properties').write_text('server-ip=127.0.0.1\nserver-port=0\nwhite-list=true\n'
        'level-type=minecraft:flat\ngenerator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":62},{"block":"minecraft:grass_block","height":1}],"biome":"minecraft:plains"}\nview-distance=3\nspawn-protection=0\n')
    install_checks(world)
    if args.terrain:
        (world / 'server.properties').write_text('server-ip=127.0.0.1\nserver-port=0\nlevel-name=echo-smoke\n'
            'online-mode=false\nspawn-protection=0\nview-distance=3\nsimulation-distance=3\n'
            'pause-when-empty-seconds=-1\nmax-tick-time=600000\nlevel-seed=%d\n' % args.terrain_seed)
        terrain(world)
    elif args.study or args.restart:
        with (world / 'server.properties').open('a') as props:
            props.write('level-name=echo-smoke\nlevel-seed=716243\ndifficulty=normal\nonline-mode=false\n'
                        'simulation-distance=3\npause-when-empty-seconds=-1\n')
        if args.restart:
            restart(world)
        else:
            study(world)
    else:
        phase(world, True)
        phase(world, False)
