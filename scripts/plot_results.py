#!/usr/bin/env python3

import csv
import matplotlib

matplotlib.use("Agg")

import matplotlib.pyplot as plt
from pathlib import Path


RESULT_DIR = Path("results")
FIGURE_DIR = Path("figures")

METHODS = {
    "inverted-index": "Inverted-Index",
    "lsf-join": "LSF-Join",
    "lsf-join-sparse": "Sparse LSF-Join"
}


def load_results(directory, pattern="*.csv"):
    rows = []

    for path in sorted((RESULT_DIR / directory).glob(pattern)):
        with path.open() as f:
            for row in csv.DictReader(f):
                row["filename"] = path.stem
                rows.append(row)

    return rows


def save_figure(filename):
    plt.tight_layout()
    plt.savefig(
        FIGURE_DIR / filename,
        dpi=300,
        bbox_inches="tight"
    )
    plt.close()

    print(f"Saved: {FIGURE_DIR / filename}")


def plot_scalability():
    rows = load_results("scalability")

    plt.figure(figsize=(7, 4.5))

    for method, label in METHODS.items():
        records = [
            row for row in rows
            if row["method"] == method
        ]

        records.sort(key=lambda row: int(row["records"]))

        if not records:
            continue

        xs = [int(row["records"]) for row in records]
        ys = [float(row["runtime"]) for row in records]

        plt.plot(xs, ys, marker="o", label=label)

    plt.xlabel("Number of records")
    plt.ylabel("Runtime (seconds)")
    plt.xticks([1000, 5000, 10000, 20000])
    plt.ylim(bottom=0)
    plt.legend()
    plt.grid(alpha=0.3)

    save_figure("scalability_runtime.png")


def plot_hot_feature_runtime():
    rows = load_results("skew", "hot*.csv")

    plt.figure(figsize=(7, 4.5))

    for method, label in METHODS.items():
        records = [
            row for row in rows
            if row["method"] == method
        ]

        points = []

        for row in records:
            p = float(row["filename"].split("_")[-1])
            runtime = float(row["runtime"])

            points.append((p, runtime))

        points.sort()

        if not points:
            continue

        xs = [p for p, _ in points]
        ys = [runtime for _, runtime in points]

        plt.plot(xs, ys, marker="o", label=label)

    plt.xlabel("Hot-feature prevalence ($p$)")
    plt.ylabel("Runtime (seconds)")
    plt.xticks([0, 0.25, 0.5, 0.75, 1.0])
    plt.ylim(bottom=0)
    plt.legend()
    plt.grid(alpha=0.3)

    save_figure("hot_feature_runtime.png")


def plot_hot_feature_imbalance():
    rows = load_results("skew", "hot*.csv")

    plt.figure(figsize=(7, 4.5))

    for method in ["inverted-index", "lsf-join"]:
        records = [
            row for row in rows
            if row["method"] == method
            and row.get("imbalance_ratio")
        ]

        points = []

        for row in records:
            p = float(row["filename"].split("_")[-1])
            imbalance = float(row["imbalance_ratio"])

            points.append((p, imbalance))

        points.sort()

        if not points:
            continue

        xs = [p for p, _ in points]
        ys = [imbalance for _, imbalance in points]

        plt.plot(xs, ys, marker="o", label=METHODS[method])

    plt.xlabel("Hot-feature prevalence ($p$)")
    plt.ylabel("Workload imbalance ratio")
    plt.xticks([0, 0.25, 0.5, 0.75, 1.0])
    plt.ylim(0, 68)
    plt.legend()
    plt.grid(alpha=0.3)

    save_figure("hot_feature_imbalance.png")


def main():
    FIGURE_DIR.mkdir(parents=True, exist_ok=True)

    plot_scalability()
    plot_hot_feature_runtime()
    plot_hot_feature_imbalance()

    print("Plotting completed.")


if __name__ == "__main__":
    main()