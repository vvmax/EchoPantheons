"""Create an isolated source tree with diagnostic clocks for the real server test."""
import argparse
from pathlib import Path
import shutil

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[1]
PACKAGE = Path('dev/echopantheons')


def once(text, key, value):
    if text.count(key) != 1:
        raise ValueError(f'Expected one copy of {key!r}')
    return text.replace(key, value)


def scope(path, signature, name):
    """Instrument one whole method with its closing brace on a dedicated line."""
    source = path.read_text(encoding='utf-8')
    opening = signature + '{'
    if source.count(opening) != 1:
        raise ValueError(f'Unknown method {signature} in {path}')
    start = source.index(opening) + len(opening)
    end = source.index('\n    }', start)
    inside = source[start:end]
    if inside.count('{') != inside.count('}'):
        raise ValueError(f'Unbalanced braces in {path} {signature}')
    body = '\n'.join('    ' + line if line else '' for line in inside.split('\n'))
    instrumented = (f'\n        TickParts.enter(TickParts.{name});\n        try{{' + body +
                    '\n        }finally{TickParts.leave();}')
    path.write_text(source[:start] + instrumented + source[end:], encoding='utf-8')


def configure(tree):
    common = tree / 'common/src' / PACKAGE
    shutil.copy2(HERE / 'TickParts.java', common)
    for service in ('Construction', 'Ecology'):
        scope(common / (service + '.java'), 'public void tick(Land w)', 'SITES')
    scope(common / 'Regions.java', 'public static void chunk(Land w,int cx,int cz,boolean generated)', 'SITES')
    scope(common / 'Passages.java', 'static void end(Transit root)', 'SITES')
    forge = tree / 'legacy/src/main/java' / PACKAGE / 'EchoMob.java'
    source = forge.read_text(encoding='utf-8')
    key = '    @Override public void onLivingUpdate(){'
    forge.write_text(once(source, key, '    @Override public void onUpdate(){\n        super.onUpdate();\n    }\n' + key),
                     encoding='utf-8')
    scope(forge, 'public void onUpdate()', 'BODY')
    scope(forge, 'protected void updateAITick()', 'AI')
    scope(forge, 'public void writeEntityToNBT(NBTTagCompound n)', 'SAVE')
    fabric = tree / 'modern/src' / PACKAGE / 'EchoMob.java'
    scope(fabric, 'public void tick()', 'BODY')
    scope(fabric, 'protected void customServerAiStep(ServerLevel world)', 'AI')
    scope(fabric, 'protected void addAdditionalSaveData(ValueOutput out)', 'SAVE')
    study = tree / 'common/smoke' / PACKAGE / 'ServerStudy.java'
    source = study.read_text(encoding='utf-8')
    for key, value in [
        ('private final int[] serverTick=', 'private final long[][] parts=TickParts.series(ticks);\n    private final int[] serverTick='),
        ('server_tick,epoch_ms\\n"', 'server_tick,epoch_ms"+TickParts.header()+"\\n"'),
        ('started=System.nanoTime();', 'started=System.nanoTime();\n        TickParts.begin();'),
        ('// These targets', 'TickParts.enter(TickParts.USERS);\n        // These targets'),
        ('long end=System.nanoTime()', 'TickParts.leave();\n        long end=System.nanoTime()'),
        ('int n=clock-GATHER;', 'int n=clock-GATHER;\n        TickParts.finish(parts,stage<0?-1:n,end-started);'),
        (".append(epoch[i]).append('\\n');", ".append(epoch[i]);\n            TickParts.write(rows,parts[i]);")
    ]:
        source = once(source, key, value)
    study.write_text(source, encoding='utf-8')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('destination', type=Path, help='New directory outside the release builds')
    args = parser.parse_args()
    tree = args.destination.resolve()
    if any(tree.is_relative_to(PROJECT / folder) for folder in ('legacy', 'common', 'modern')):
        parser.error('Use a new directory outside common, legacy and modern')
    tree.mkdir(parents=True, exist_ok=False)
    for folder in ('common', 'modern', 'legacy'):
        shutil.copytree(PROJECT / folder, tree / folder, ignore=shutil.ignore_patterns(
            '.gradle', '.idea', 'build', 'run', '__pycache__', '*.log'))
    deps = PROJECT / 'modern/build/deps'
    if deps.is_dir():
        shutil.copytree(deps, tree / 'modern/build/deps')
    configure(tree)
    print(tree)


if __name__ == '__main__':
    main()
