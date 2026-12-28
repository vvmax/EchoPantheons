"""Instrument a disposable source copy for a two-process Raijin timing study."""
import argparse
from pathlib import Path
import shutil

ROOT = Path(__file__).resolve().parents[2]


def add(path, anchor, code):
    source = path.read_text(encoding="utf-8")
    if source.count(anchor) != 1:
        raise ValueError(f"{path}: expected one occurrence of {anchor}")
    path.write_text(source.replace(anchor, anchor + "\n" + code), encoding="utf-8")


def instrument(target):
    common = target / "common/src/dev/echopantheons"
    add(common / "BossGauge.java", "if(v==null||w<224)return 0;", '''
        if(v.nextDrum>=0)
            System.out.println("EP_DRUM hud "+System.nanoTime()+" "+v.id+" "+v.cast.phase+" "+
                v.cast.variant+" "+v.time(v.tick)+" "+v.nextDrum+" "+v.warn+" "+v.standing);''')
    add(common / "Traces.java", "double time=(int)(long)tick-f.start-c.wind+(tick-floor(tick));", '''
                if(c.move.shape.equals("rhythm")){
                    int t=f.time((int)(long)tick);
                    System.out.println("EP_DRUM floor "+System.nanoTime()+" "+f.entity+" "+c.phase+" "+
                        c.variant+" "+t+" "+Japan.upcoming(c,t)+" "+(BossGauge.deadline(c,t)&65535)+" -1");
                }''')
    for src, entity in (("legacy/src/main/java", "getEntityId()"), ("modern/src", "getId()")):
        add(target / src / "dev/echopantheons/EchoMob.java", "        battle.publish(this);", '''
        Cue rhythm=battle.cue();
        if(rhythm!=null&&rhythm.move.shape.equals("rhythm"))
            System.out.println("EP_DRUM server "+System.nanoTime()+" "+''' + entity + '''+" "+
                rhythm.phase+" "+rhythm.variant+" "+battle.clock()+" "+
                Japan.upcoming(rhythm,battle.clock())+" -1 -1");''')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("target", type=Path)
    target = parser.parse_args().target.resolve()
    folders = ["common", "legacy", "modern"]
    if any(target.is_relative_to(ROOT / folder) for folder in folders):
        parser.error("Use a new directory outside the build inputs")
    target.mkdir(parents=True, exist_ok=False)
    skip = shutil.ignore_patterns(".gradle", ".idea", "build", "run", "__pycache__", "*.log")
    for folder in folders:
        shutil.copytree(ROOT / folder, target / folder, ignore=skip)
    deps = ROOT / "modern/build/deps"
    if deps.is_dir():
        shutil.copytree(deps, target / "modern/build/deps")
    instrument(target)
    print(target)


if __name__ == "__main__":
    main()
