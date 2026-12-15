#!/usr/bin/env python3

import csv
import math
import matplotlib

matplotlib.use("Agg")

import matplotlib.pyplot as plt
from pathlib import Path


RESULT_DIR = Path("results")
FIGURE_DIR = Path("figures")


def load_results(filename):
    with (RESULT_DIR / filename).open() as f:
        return list(csv.DictReader(f))


def group_by(rows, key):
    groups = {}

    for row in rows:
        groups.setdefault(row[key], []).append(row)

    return groups


def valid_number(value):
    try:
        return math.isfinite(float(value))
    except (TypeError, ValueError):
        return False


def save_figure(name):
    plt.tight_layout()
    plt.savefig(FIGURE_DIR / name, dpi=300, bbox_inches="tight")
    plt.close()

    print(f"Saved: {FIGURE_DIR / name}")


def plot(
    rows,
    x,
    y,
    xlabel,
    ylabel,
    title,
    filename,
    group=None,
    logx=False,
    logy=False
):
    rows = [
        row for row in rows
        if valid_number(row.get(x))
        and valid_number(row.get(y))
        and (not logx or float(row[x]) > 0)
        and (not logy or float(row[y]) > 0)
        and (not group or row.get(group))
    ]

    if not rows:
        print(f"Skipping: {filename}, no valid data")
        return

    plt.figure(figsize=(7, 5))

    groups = group_by(rows, group) if group else {"": rows}

    for label, records in groups.items():
        records = sorted(records, key=lambda row: float(row[x]))

        xs = [float(row[x]) for row in records]
        ys = [float(row[y]) for row in records]

        plt.plot(xs, ys, marker="o", label=label)

    if logx:
        plt.xscale("log", base=2)

    if logy:
        plt.yscale("log")

    if y == "recall":
        plt.ylim(0, 1.05)

    if group:
        plt.legend()

    plt.xlabel(xlabel)
    plt.ylabel(ylabel)
    plt.title(title)
    plt.grid(alpha=0.3)

    save_figure(filename)


def plot_filtering():
    rows = load_results("filtering.csv")

    plot(
        rows,
        x="k",
        y="runtime",
        xlabel="Number of filters (k)",
        ylabel="Runtime (seconds)",
        title="Naive-Filter vs. Fast-Filter",
        filename="filtering_runtime.png",
        group="method",
        logx=True,
        logy=True
    )

    speedup_rows = []

    for k, records in group_by(rows, "k").items():

        runtimes = {
            row["method"]: float(row["runtime"])
            for row in records
        }

        if "naive-filter" not in runtimes:
            continue

        if "fast-filter" not in runtimes:
            continue

        if runtimes["fast-filter"] <= 0:
            continue

        speedup_rows.append({
            "k": k,
            "speedup": (
                runtimes["naive-filter"] /
                runtimes["fast-filter"]
            )
        })

    plot(
        speedup_rows,
        x="k",
        y="speedup",
        xlabel="Number of filters (k)",
        ylabel="Speedup (x)",
        title="Fast-Filter Speedup over Naive-Filter",
        filename="filtering_speedup.png",
        logx=True
    )


def plot_recall():
    rows = load_results("recall.csv")

    plot(
        rows,
        x="threshold",
        y="recall",
        xlabel="Cosine similarity threshold",
        ylabel="Recall",
        title="Recall Across Similarity Thresholds",
        filename="recall_threshold.png"
    )

    runtime_rows = []

    for row in rows:

        runtime_rows.append({
            "threshold": row["threshold"],
            "runtime": row["runtime"],
            "method": "LSF-Join"
        })

        runtime_rows.append({
            "threshold": row["threshold"],
            "runtime": row.get("exact_runtime"),
            "method": "Exact Join"
        })

    plot(
        runtime_rows,
        x="threshold",
        y="runtime",
        xlabel="Cosine similarity threshold",
        ylabel="Runtime (seconds)",
        title="Runtime Across Similarity Thresholds",
        filename="threshold_runtime.png",
        group="method"
    )


def plot_skew():
    rows = load_results("skew.csv")

    plot(
        rows,
        x="skew",
        y="runtime",
        xlabel="Skew parameter",
        ylabel="Runtime (seconds)",
        title="Join Performance Under Skew",
        filename="skew_runtime.png",
        group="method"
    )

    recall_rows = [
        row for row in rows
        if row["method"] == "lsf-join"
    ]

    plot(
        recall_rows,
        x="skew",
        y="recall",
        xlabel="Skew parameter",
        ylabel="Recall",
        title="LSF-Join Recall Under Skew",
        filename="skew_recall.png"
    )

    metrics = [
        ("raw_candidates", "Raw candidate pairs"),
        ("unique_candidates", "Unique candidate pairs"),
        ("max_workload", "Maximum partition workload"),
        ("avg_workload", "Average partition workload"),
        ("imbalance_ratio", "Workload imbalance ratio")
    ]

    for metric, ylabel in metrics:

        plot(
            rows,
            x="skew",
            y=metric,
            xlabel="Skew parameter",
            ylabel=ylabel,
            title=f"{ylabel} Under Skew",
            filename=f"skew_{metric}.png",
            group="method"
        )


def plot_parameters():
    rows = load_results("parameters.csv")

    for row in rows:
        row["config"] = f"m={row['m']}, alpha={row['alpha']}"

    metrics = [
        ("recall", "Recall"),
        ("runtime", "Runtime (seconds)"),
        ("raw_candidates", "Raw candidate pairs"),
        ("unique_candidates", "Unique candidate pairs"),
        ("max_workload", "Maximum partition workload"),
        ("imbalance_ratio", "Workload imbalance ratio")
    ]

    for metric, ylabel in metrics:

        plot(
            rows,
            x="k",
            y=metric,
            xlabel="Number of filters (k)",
            ylabel=ylabel,
            title=f"Effect of Filtering Parameters on {ylabel}",
            filename=f"parameters_{metric}.png",
            group="config",
            logx=True
        )

    plot(
        rows,
        x="runtime",
        y="recall",
        xlabel="Runtime (seconds)",
        ylabel="Recall",
        title="Runtime-Recall Trade-off",
        filename="runtime_recall_tradeoff.png",
        group="config"
    )


def main():
    FIGURE_DIR.mkdir(parents=True, exist_ok=True)

    plots = {
        "filtering.csv": plot_filtering,
        "recall.csv": plot_recall,
        "skew.csv": plot_skew,
        "parameters.csv": plot_parameters
    }

    for filename, plot_function in plots.items():

        if (RESULT_DIR / filename).exists():
            plot_function()
        else:
            print(f"Skipping: {filename} not found")

    print("Plotting completed.")


if __name__ == "__main__":
    main()