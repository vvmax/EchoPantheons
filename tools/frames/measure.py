"""Print per-round and combined CSV summaries from a FrameProbe client."""
import argparse
import csv
from math import ceil
from pathlib import Path
import statistics
import sys

SCENES = ('platform', 'one', 'four', 'assault', 'frost', 'phalanx')


def metrics(samples):
    if not samples or any(dt <= 0 or allocated < 0 for dt, allocated in samples):
        raise ValueError('Missing timing data or unsupported allocation counters')
    times = sorted(dt / 1e6 for dt, _ in samples)
    sizes = [allocated / 1024 for _, allocated in samples]
    return [len(samples)] + [round(value, 3) for value in (
        statistics.mean(times), statistics.median(times), times[ceil(.95 * len(times)) - 1],
        times[ceil(.99 * len(times)) - 1], times[-1], statistics.mean(sizes), statistics.median(sizes))]


PAGES = ('page', 'map', 'attack', 'paused', 'model', 'fitting')


def summary(folder, loader, build, rounds=4, book=False, prefix=''):
    for scene in PAGES if book else SCENES:
        all_samples = []
        for i in range(rounds):
            path = folder / f'{prefix}{i}-{scene}.csv'
            with path.open(encoding='utf-8', newline='') as stream:
                rows = list(csv.DictReader(stream))
                samples = [(int(s['ns']), int(s['allocated'])) for s in rows]
                if book:
                    samples = [a+(int(s['book_ns']), int(s['book_allocated'])) for a, s in zip(samples, rows)]
            yield [loader, build, scene, i+1] + report(samples, book)
            all_samples.extend(samples)
        yield [loader, build, scene, 'total'] + report(all_samples, book)


def report(samples, book):
    result = metrics([s[:2] for s in samples])
    if book:
        result.extend(metrics([s[2:] for s in samples])[1:])
    return result


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('loader', choices=('Forge', 'Fabric'))
    parser.add_argument('build', help='label for the revision being compared')
    parser.add_argument('folder', type=Path)
    parser.add_argument('--chronicle', action='store_true', help='measure the six Chronicle scenes')
    parser.add_argument('--compare', help='also read the paired control files using this label')
    parser.add_argument('--rounds', type=int, default=4)
    args = parser.parse_args()
    if args.compare and not args.chronicle:
        parser.error('--compare requires --chronicle')
    if args.rounds < 1:
        parser.error('expected at least one round')
    rows = list(summary(args.folder, args.loader, args.build, args.rounds, args.chronicle))
    if args.compare:
        rows[:0] = summary(args.folder, args.loader, args.compare, args.rounds, True, 'control-')
    out = csv.writer(sys.stdout, lineterminator='\n')
    cols = ['mean_ms', 'median_ms', 'p95_ms', 'p99_ms', 'max_ms', 'thread_KiB_per_frame', 'thread_KiB_median']
    out.writerow(['loader', 'build', 'scene', 'round', 'frames'] + cols +
                 (['book_' + c for c in cols] if args.chronicle else []))
    out.writerows(rows)
