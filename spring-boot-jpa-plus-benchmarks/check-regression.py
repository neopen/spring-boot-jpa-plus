#!/usr/bin/env python3
"""JMH 基准回归门槛校验。

用法: python3 check-regression.py <thresholds.json> <jmh-result.json>

阈值来自 regression-thresholds.json，score 超过 maxScore 视为回归并返回非 0。
"""

import json
import pathlib
import sys


def load_scores(result_path):
    data = json.loads(pathlib.Path(result_path).read_text(encoding="utf-8"))
    scores = {}
    for item in data:
        full_name = item["benchmark"]
        short_name = full_name.rsplit(".", 2)[-2] + "." + full_name.rsplit(".", 1)[-1]
        scores[short_name] = item["primaryMetric"]["score"]
    return scores


def main():
    thresholds_path, result_path = sys.argv[1], sys.argv[2]
    config = json.loads(pathlib.Path(thresholds_path).read_text(encoding="utf-8"))
    scores = load_scores(result_path)

    failed = False
    print("benchmark\t\tscore(ns/op)\tmaxScore\tresult")
    for name, limit in config["benchmarks"].items():
        score = scores.get(name)
        if score is None:
            print(f"{name}\tMISSING\t\t{limit['maxScore']}\tFAIL")
            failed = True
            continue
        ok = score <= limit["maxScore"]
        print(f"{name}\t{score:.2f}\t\t{limit['maxScore']}\t{'PASS' if ok else 'FAIL'}")
        if not ok:
            failed = True

    if failed:
        print("基准回归门槛未通过，请检查最近对过滤链或相关核心实现的改动。")
        sys.exit(1)


if __name__ == "__main__":
    main()
