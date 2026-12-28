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


def summary(folder, loader, build, rounds=4):
    for scene in SCENES:
        all_samples = []
        for i in range(rounds):
            path = folder / f'{i}-{scene}.csv'
            with path.open(encoding='utf-8', newline='') as stream:
                samples = [(int(s['ns']), int(s['allocated'])) for s in csv.DictReader(stream)]
            yield [loader, build, scene, i+1] + metrics(samples)
            all_samples.extend(samples)
        yield [loader, build, scene, 'total'] + metrics(all_samples)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('loader', choices=('Forge', 'Fabric'))
    parser.add_argument('build', help='label for the revision being compared')
    parser.add_argument('folder', type=Path)
    parser.add_argument('--rounds', type=int, default=4)
    args = parser.parse_args()
    if args.rounds < 1:
        parser.error('expected at least one round')
    rows = list(summary(args.folder, args.loader, args.build, args.rounds))
    out = csv.writer(sys.stdout, lineterminator='\n')
    out.writerow(['loader', 'build', 'scene', 'round', 'frames', 'mean_ms', 'median_ms', 'p95_ms',
                  'p99_ms', 'max_ms', 'thread_KiB_per_frame', 'thread_KiB_median'])
    out.writerows(rows)
