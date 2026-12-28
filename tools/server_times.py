"""Summarize an optional real-server study for EchoPantheons. No game required."""
import argparse
import csv
import gzip
from collections import defaultdict
from math import ceil
from pathlib import Path
from statistics import median, mean
import sys


SECTIONS = ('body', 'ai', 'sites', 'users', 'save')


def percentile(values, p):
    return sorted(values)[ceil(len(values) * p / 100) - 1]


def validate(source):
    groups = defaultdict(list)
    identities = set()
    opener = gzip.open if source.suffix == '.gz' else open
    with opener(source, 'rt', encoding='utf-8', newline='') as stream:
        for record in csv.DictReader(stream):
            loader, jvm = record.pop('loader'), record.pop('jvm')
            identities.add((loader, jvm))
            r = {k: int(v) for k, v in record.items()}
            key = r['round'], r['arenas']
            run = groups[key]
            if (r['players'] != 32 or r['tick'] != len(run) or r['wall_ns'] <= 0 or r['cpu_ns'] < 0 or
                    r['allocated_bytes'] < 0 or r['interval_ns'] <= 0 or not 0 <= r['busy'] <= r['arenas'] or
                    r['helpers'] < 0 or r['attacks'] > r['busy'] or r['hits'] > r['players'] or
                    run and (r['server_tick'] != run[-1]['server_tick'] + 1 or r['position'] != run[-1]['position'])):
                raise ValueError(f'Invalid tick {source} {key} {r["tick"]}')
            if 'ai_ns' in r:
                parts = [r[k + '_ns'] for k in SECTIONS]
                if min(parts) < 0 or not r['users_ns'] or r['arenas'] and not r['ai_ns'] or sum(parts) > r['wall_ns']:
                    raise ValueError(f'Invalid scopes {source} {key} {r["tick"]}')
                r['scoped_ns'] = sum(parts)
                r['outside_ns'] = r['wall_ns'] - r['scoped_ns']
            run.append(r)
    if len(identities) != 1 or len({len(v) for v in groups.values()}) != 1:
        raise ValueError(f'Mixed servers or unequal run lengths in {source}')
    for i in range(1, max(r for r, k in groups) + 1):
        arenas = {k for r, k in groups if i == r}
        if arenas != {0, 1, 4, 8} or {groups[i, k][0]['position'] for k in arenas} != {1, 2, 3, 4}:
            raise ValueError(f'Incomplete round {source} {i}')
        if len(groups[i, 0]) < 160:
            raise ValueError(f'Short run {source} {i}')
        for k in arenas:
            events = sum(t['busy'] + t['helpers'] + t['hits'] for t in groups[i, k])
            if bool(events) != bool(k):
                raise ValueError(f'Nonempty control or no activity {source} {i} {k}')
    return identities.pop(), groups


def metrics(rows):
    wall = [r['wall_ns'] / 1e6 for r in rows]
    cpu = [r['cpu_ns'] / 1e6 for r in rows]
    tick = [r['interval_ns'] / 1e6 for r in rows]
    kib = [r['allocated_bytes'] / 1024 for r in rows]
    helpers = [r['helpers'] for r in rows]
    stats = (median(wall), percentile(wall, 95), percentile(wall, 99), max(wall),
             median(cpu), percentile(cpu, 95), mean(kib), median(kib), percentile(kib, 95),
             mean(tick), percentile(tick, 95), max(tick), mean(helpers))
    totals = ([len(rows)] + [round(v, 3) for v in stats] +
            [max(helpers), sum(r['busy'] for r in rows), sum(r['attacks'] for r in rows),
             sum(r['hits'] for r in rows), sum(t > 50 for t in wall)])

    if 'ai_ns' in rows[0]:
        worst_tick = max(rows, key=lambda r: r['wall_ns'])
        for key in SECTIONS + ('scoped', 'outside'):
            times = [r[key + '_ns'] / 1e6 for r in rows]
            totals.extend(round(v, 4) for v in (median(times), percentile(times, 95), percentile(times, 99),
                                               max(times), worst_tick[key + '_ns'] / 1e6))
    return totals


def summarize(source):
    (loader, jvm), groups = validate(source)
    for k in (0, 1, 4, 8):
        total = []
        for (i, arenas), rows in sorted(groups.items()):
            if k != arenas:
                continue
            total.extend(rows)
            yield [loader, jvm, k, i, rows[0]['position']] + metrics(rows)
        yield [loader, jvm, k, 'total', ''] + metrics(total)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('csv', type=Path, nargs='+', help='Raw CSV from each dedicated server')
    args = parser.parse_args()
    rows = [r for source in args.csv for r in summarize(source)]
    out = csv.writer(sys.stdout, lineterminator='\n')
    header = ['loader', 'jvm', 'arenas', 'round', 'position', 'ticks', 'median_ms', 'p95_ms', 'p99_ms',
                  'max_ms', 'cpu_median_ms', 'cpu_p95_ms', 'mean_KiB', 'median_KiB', 'p95_KiB',
                  'interval_mean_ms', 'interval_p95_ms', 'interval_max_ms', 'helpers_mean', 'helpers_max',
                  'casting_ticks', 'casts_started', 'players_hurt_ticks', 'over_50ms']
    if len(rows[0]) > len(header):
        header.extend(k + '_' + t + '_ms' for k in SECTIONS + ('scoped', 'outside')
                      for t in ('median', 'p95', 'p99', 'max', 'at_peak'))
    if any(len(row) != len(header) for row in rows):
        raise ValueError('Pass recordings with identical scopes together')
    out.writerow(header)
    out.writerows(rows)


if __name__ == '__main__':
    main()
