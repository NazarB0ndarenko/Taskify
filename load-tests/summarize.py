"""Prints one Markdown table row per sampler for each results/<name>/samples.jtl given.

Usage: python load-tests/summarize.py load-tests/results/*/samples.jtl
The setUp login sample is skipped. Throughput is samples / (last end - first start).
"""
import csv
import statistics
import sys
from pathlib import Path


def percentile(sorted_values, p):
    if not sorted_values:
        return 0
    index = max(0, min(len(sorted_values) - 1, round(p / 100 * len(sorted_values) + 0.5) - 1))
    return sorted_values[index]


def summarize(path):
    by_label = {}
    with open(path, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            if row["label"] == "POST /login":
                continue
            by_label.setdefault(row["label"], []).append(row)
    run = Path(path).parent.name
    for label, rows in by_label.items():
        elapsed = sorted(int(r["elapsed"]) for r in rows)
        start = min(int(r["timeStamp"]) for r in rows)
        end = max(int(r["timeStamp"]) + int(r["elapsed"]) for r in rows)
        errors = sum(1 for r in rows if r["success"] != "true")
        seconds = max((end - start) / 1000, 0.001)
        print(f"| {run} | {label} | {len(rows)} | {len(rows) / seconds:.1f} | {statistics.mean(elapsed):.1f} | "
              f"{percentile(elapsed, 50)} | {percentile(elapsed, 95)} | {percentile(elapsed, 99)} | {elapsed[-1]} | "
              f"{100 * errors / len(rows):.2f}% |")


if __name__ == "__main__":
    print("| Run | Request | Samples | Req/s | Avg ms | p50 ms | p95 ms | p99 ms | Max ms | Errors |")
    print("|---|---|---|---|---|---|---|---|---|---|")
    for jtl in sys.argv[1:]:
        summarize(jtl)
