"""Compare draw submissions with real impact ticks on one Linux host."""
import argparse
import csv
from collections import defaultdict
from pathlib import Path
import re
from statistics import median
import sys

STAMP = re.compile(r"EP_DRUM (hud|server|floor) (\d+) (\d+) ([12]) (\d+) (-?\d+) (\d+) (-?\d+) (-?\d+)")
FIELDS = ["loader", "delay_ms_each_way", "phase", "run", "beat", "warning_ms", "ahead_after_return_ms",
          "timer_ms", "lead_error_ms", "player_sector", "floor_warning_ms", "floor_minus_hud_ms"]


def read(path, side):
    data = defaultdict(list)
    with path.open(encoding="utf-8", errors="replace") as log:
        for line in log:
            match = STAMP.search(line)
            if match and match[1] == side:
                stamp, actor, phase, variant, tick, step, left, stance = map(int, match.groups()[1:])
                data[(actor, phase, variant)].append((stamp, tick, step, left, stance))
    return data


def scan(server, client, plan, loader):
    engine = read(server, "server")
    gui = read(client, "hud")
    floor = read(client, "floor")
    samples = []
    for row in plan.read_text(encoding="utf-8").splitlines():
        if not row.strip() or row.startswith("#"):
            continue
        actor, one_way, run = map(int, row.split())
        keys = [k for k in engine if k[0] == actor]
        if len(keys) != 1:
            raise ValueError(f"{actor} should have one series per fight")
        key = keys[0]
        _, phase, variant = key
        hits = {}
        for stamp, tick, *_ in engine[key]:
            if tick < 0 or tick % 16:
                continue
            if tick in hits:
                raise ValueError(f"Repeating pattern in fight {key}")
            hits[tick] = stamp
        if sorted(hits) != list(range(0, 16 * (phase + 2), 16)):
            raise ValueError(f"Missing impact in {key}")
        frames = gui[key]
        for i, (tick, stamp) in enumerate(sorted(hits.items())):
            earlier = [r for r in frames if r[2] == i]
            if not earlier:
                raise ValueError(f"No warning for {key} beat {i+1}")
            start, local_tick, _, left, stance = earlier[0]
            if local_tick + left != tick:
                raise ValueError(f"Mismatched countdown in {key} beat {i+1}")
            # Sector is recorded in the same HUD submission as the first
            # warning. A player moves during this interval.
            lead = (stamp - start) / 1e6
            ground = [r for r in floor.get(key, ()) if r[2] == i]
            floor_lead, delta = "", ""
            if ground:
                paint, local_tick, _, floor_left, _ = ground[0]
                if local_tick + floor_left != tick:
                    raise ValueError(f"Mismatched floor countdown in {key} beat {i+1}")
                floor_lead = round((stamp - paint) / 1e6, 2)
                delta = round((paint - start) / 1e6, 2)
            elif floor:
                raise ValueError(f"No floor marker for {key} beat {i+1}")
            samples.append([loader, one_way, phase, run, i+1, round(lead, 2), round(lead - one_way, 2),
                            left * 50, round(lead - left * 50, 2), stance, floor_lead, delta])
    return samples


def summarize(rows):
    for delay in sorted({r[1] for r in rows}):
        for name, first in (("initial", True), ("later", False)):
            subset = [r for r in rows if r[1] == delay and (r[4] == 1) == first]
            times = [r[5] for r in subset]
            error = [r[8] for r in subset]
            if not times:
                continue
            print(f"{delay:3} {name:7} {len(times):3} min {min(times):.1f} median {median(times):.1f} "
                  f"max {max(times):.1f} ms, median error {median(error):+.1f} ms", file=sys.stderr)


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("loader", choices=("forge", "fabric"))
    cli.add_argument("server", type=Path)
    cli.add_argument("client", type=Path)
    cli.add_argument("plan", type=Path, help="Space-separated actor id, one-way delay in ms, run index")
    cli.add_argument("--append", action="store_true", help="Suppress the column headers")
    args = cli.parse_args()
    measurements = scan(args.server, args.client, args.plan, args.loader)
    summarize(measurements)
    writer = csv.writer(sys.stdout, lineterminator="\n")
    if not args.append:
        writer.writerow(FIELDS)
    writer.writerows(measurements)
