"""Compile an isolated instrumented client from a checkout. Never changes the source tree or mod JAR."""
import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[1]


def instrument_book(source, destination, name='BookScreen'):
    screen = source.read_text(encoding='utf-8').replace('BookScreen', name)
    screen, n = re.subn(r'^( +)(book\.draw\(.*?\);)$',
                        r'\1BookProbe.start(this);\n\1\2\n\1BookProbe.end(this,book,width,height);',
                        screen, flags=re.MULTILINE)
    if n != 1:
        raise ValueError(f'Cannot find book draw entry point in {source}')
    (destination / f'{name}.java').write_text(screen, encoding='utf-8')


def prepare(args):
    legacy = args.loader == 'forge'
    root = args.source.resolve()
    common = root / 'common'
    adapter = root / ('legacy/src/main' if legacy else 'modern')
    source = adapter / ('java' if legacy else 'src')
    original = source / 'dev/echopantheons/EchoClient.java'
    name, hook = ('Legacy', 'renderers') if legacy else ('Modern', 'onInitializeClient')
    signature = f'void {hook}(){{'
    client = original.read_text(encoding='utf-8')
    if client.count(signature) != 1:
        raise ValueError(f'Cannot locate the client entry point in {original}')
    instrument = f'if(System.getProperty("echo.probe")!=null){name}.attach();'
    client = client.replace(signature, signature + instrument)
    probe = (HERE / f'{name}.java').read_text(encoding='utf-8')
    if args.alpha:
        probe = re.sub(r'// CURRENT.*?// END_CURRENT', '', probe, flags=re.DOTALL)
        probe = probe.replace('// ALPHA ', '')

    target = args.output.resolve()
    target.mkdir(parents=True, exist_ok=False)
    extra = target / 'generated'
    extra.mkdir()
    (extra / original.name).write_text(client, encoding='utf-8')
    skip = {original}
    if args.chronicle:
        if args.alpha:
            raise ValueError('The alpha has no Chronicle')
        file = original.with_name('BookScreen.java')
        skip.add(file)
        instrument_book(file, extra)
        reader = (HERE / 'BookProbe.java').read_text(encoding='utf-8')
        if args.compare_screen:
            instrument_book(args.compare_screen, extra, 'PreviousScreen')
            base = 'net.minecraft.client.gui.GuiScreen' if legacy else 'net.minecraft.client.gui.screens.Screen'
            reader = reader.replace('BookScreen create(', base + ' create(')
            reader = reader.replace('BookScreen screen=new BookScreen(page);',
                                    base + ' screen=p.control()?new PreviousScreen(page):new BookScreen(page);')
            probe = probe.replace('    void align(',
                                  '    @Override boolean paired(){return true;}\n    void align(')
        (extra / 'BookProbe.java').write_text(reader, encoding='utf-8')
        get = 'mc.currentScreen' if legacy else 'mc.gui.screen()'
        setter = 'getMinecraft().displayGuiScreen' if legacy else 'getInstance().gui.setScreen'
        probe = probe.replace(f'{get}!=null', f'{get}!=null&&!BookProbe.active({get})')
        probe = probe.replace('    void align(',
                              '    @Override void journal(int scene){ Minecraft.' + setter +
                              '(BookProbe.create(this,scene)); }\n    void align(')
    (extra / f'{name}.java').write_text(probe, encoding='utf-8')
    dest = target / 'classes'
    for folder in (common, adapter):
        shutil.copytree(folder / 'resources', dest, dirs_exist_ok=True)
    if legacy:
        for directory in ('item', 'block'):
            path = dest / 'assets/echopantheons/textures' / directory
            if path.exists():
                shutil.copytree(path, path.with_name(directory + 's'), dirs_exist_ok=True)
    files = [p for d in (common / 'src', source, extra) for p in d.rglob('*.java') if p not in skip]
    files.append(HERE / 'FrameProbe.java')
    if legacy and not args.alpha and (source / 'dev/echopantheons/Surface.java').is_file():
        if 'class Pass' in (source / 'dev/echopantheons/Surface.java').read_text(encoding='utf-8'):
            files.append(HERE / 'LightCheck.java')
    javac = args.javac
    if not javac:
        home = os.environ.get('JAVA8_HOME' if legacy else 'JAVA25_HOME')
        javac = str(Path(home) / 'bin/javac') if home else 'javac'
    cp = args.classpath or str(PROJECT / 'modern/build/deps/*')
    compiler = [javac] if legacy else [javac, '--release', '25']
    subprocess.run(compiler + ['-encoding', 'UTF-8', '-proc:none', '-cp', cp, '-d', dest] + sorted(files),
                   check=True)
    stats = target / 'stats'
    stats.mkdir()
    (stats / 'command').write_text('test 3\n', encoding='utf-8')
    print(dest)
    print(f'-Decho.probe={stats}')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('loader', choices=('forge', 'fabric'))
    parser.add_argument('output', type=Path, help='new directory, outside the mod sources')
    parser.add_argument('--source', type=Path, default=PROJECT, help='checkout or unpacked source archive')
    parser.add_argument('--chronicle', action='store_true', help='include the local Chronicle frame comparison')
    parser.add_argument('--compare-screen', type=Path, help='pair every Chronicle scene with this BookScreen.java')
    parser.add_argument('--alpha', action='store_true', help='target v0.3.0-alpha.1 without the new battle cues')
    parser.add_argument('--classpath', help='development runtime excluding the mod')
    parser.add_argument('--javac', help='absolute path to JDK 8 or 25 javac')
    options = parser.parse_args()
    if options.compare_screen and not options.chronicle:
        parser.error('--compare-screen requires --chronicle')
    if options.loader == 'forge' and not options.classpath:
        parser.error('Forge requires --classpath from the RFG development environment')
    prepare(options)
