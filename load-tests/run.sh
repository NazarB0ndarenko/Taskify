#!/usr/bin/env bash
# Runs one load-test scenario without the GUI and writes results/<name>/ (raw .jtl + HTML dashboard).
# Usage: JMETER=/path/to/apache-jmeter-5.6.3/bin/jmeter ./run.sh <name> [-Jkey=value ...]
# Example: ./run.sh cache-on-large -JprojectId=14 -Jthreads=50 -Jduration=60
set -euo pipefail
cd "$(dirname "$0")"
name="$1"; shift
out="results/$name"
rm -rf "$out" && mkdir -p "$out"
"${JMETER:-jmeter}" -n -t project-statistics.jmx -l "$out/samples.jtl" -e -o "$out/report" -j "$out/jmeter.log" "$@"
