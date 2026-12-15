#!/usr/bin/env python3

import argparse
import csv
import subprocess
from pathlib import Path


JAR = "target/lsf-join-1.0.jar"
CLASS = "lsfjoin.Main"

DATA_DIR = Path("data/synthetic")
RESULT_DIR = Path("results")
LOG_DIR = RESULT_DIR / "logs"

CACHE = {}


def run_experiment(
    args,
    name,
    input_path,
    method,
    threshold=0.5,
    r=12,
    m=1,
    seed=42,
    format="whitespace"
):
    key = (
        str(input_path),
        method,
        threshold if method not in ["naive-filter", "fast-filter"] else None,
        r if method not in ["exact", "inverted-index"] else None,
        m if method not in ["exact", "inverted-index"] else None,
        seed if method not in ["exact", "inverted-index"] else None,
        format
    )

    if key in CACHE:
        print(f"Reusing: {name}", flush=True)

        result = CACHE[key].copy()
        result["experiment"] = name

        return result

    command = [
        "spark-submit",
        "--master", args.master,
        "--driver-memory", args.memory,
        "--conf", f"spark.default.parallelism={args.partitions}",
        "--class", CLASS,
        JAR,
        "--input", str(input_path),
        "--method", method,
        "--threshold", str(threshold),
        "--r", str(r),
        "--m", str(m),
        "--seed", str(seed),
        "--format", format,
        "--unique-metrics", str(args.unique_metrics).lower()
    ]

    print(f"Running: {name}", flush=True)

    result = {
        "experiment": name,
        "input": str(input_path),
        "master": args.master,
        "memory": args.memory,
        "default_parallelism": args.partitions
    }

    log_path = LOG_DIR / f"{name}.log"

    with log_path.open("w") as log:

        process = subprocess.Popen(
            command,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True
        )

        for line in process.stdout:
            log.write(line)

            if line.startswith("RESULT "):
                key_name, value = line.strip()[7:].split("=", 1)
                result[key_name] = value

                print(line.strip(), flush=True)

        return_code = process.wait()

    if return_code != 0:
        print(f"Failed: {name}. See {log_path}", flush=True)
        return None

    if "runtime" not in result or "count" not in result:
        print(f"Missing results: {name}", flush=True)
        return None

    print(
        f"Completed: {name}, "
        f"runtime={result['runtime']}s, "
        f"count={result['count']}",
        flush=True
    )

    CACHE[key] = result.copy()

    return result


def save_results(filename, results):

    if not results:
        return

    output = RESULT_DIR / filename

    fieldnames = list(dict.fromkeys(
        key for result in results for key in result
    ))

    with output.open("w", newline="") as f:

        writer = csv.DictWriter(f, fieldnames=fieldnames)

        writer.writeheader()
        writer.writerows(results)

    print(f"Saved: {output}", flush=True)


def add_result(filename, results, result):

    if result is not None:
        results.append(result)
        save_results(filename, results)


def add_recall(result, exact):

    exact_count = int(exact["count"])

    result["exact_count"] = exact_count
    result["exact_runtime"] = exact["runtime"]

    result["recall"] = (
        int(result["count"]) / exact_count
        if exact_count > 0
        else float("nan")
    )


def filtering_experiment(args):

    results = []

    for r in args.filter_r:
        for method in ["naive-filter", "fast-filter"]:

            result = run_experiment(
                args,
                name=f"{method}_r{r}",
                input_path=args.input,
                method=method,
                r=r,
                m=args.m,
                seed=args.seed,
                format=args.format
            )

            add_result("filtering.csv", results, result)


def recall_experiment(args):

    results = []

    for threshold in args.thresholds:

        exact = run_experiment(
            args,
            name=f"exact_t{threshold}",
            input_path=args.input,
            method="exact",
            threshold=threshold,
            format=args.format
        )

        if exact is None:
            continue

        approximate = run_experiment(
            args,
            name=f"lsf_t{threshold}",
            input_path=args.input,
            method="lsf-join",
            threshold=threshold,
            r=args.r,
            m=args.m,
            seed=args.seed,
            format=args.format
        )

        if approximate is None:
            continue

        add_recall(approximate, exact)

        add_result("recall.csv", results, approximate)


def skew_experiment(args):

    results = []

    for skew in args.skews:

        input_path = DATA_DIR / f"skew_{skew:g}.txt"

        exact = run_experiment(
            args,
            name=f"exact_skew{skew:g}",
            input_path=input_path,
            method="exact",
            threshold=args.threshold
        )

        for method in ["inverted-index", "lsf-join"]:

            result = run_experiment(
                args,
                name=f"{method}_skew{skew:g}",
                input_path=input_path,
                method=method,
                threshold=args.threshold,
                r=args.r,
                m=args.m,
                seed=args.seed
            )

            if result is None:
                continue

            result["skew"] = skew

            if exact is not None:
                add_recall(result, exact)

            add_result("skew.csv", results, result)


def parameter_experiment(args):

    results = []

    exact = run_experiment(
        args,
        name="parameters_exact",
        input_path=args.input,
        method="exact",
        threshold=args.threshold,
        format=args.format
    )

    if exact is None:
        return

    for r in args.parameter_r:
        for m in args.parameter_m:

            result = run_experiment(
                args,
                name=f"parameters_r{r}_m{m}",
                input_path=args.input,
                method="lsf-join",
                threshold=args.threshold,
                r=r,
                m=m,
                seed=args.seed,
                format=args.format
            )

            if result is None:
                continue

            add_recall(result, exact)

            add_result("parameters.csv", results, result)


def main():

    parser = argparse.ArgumentParser(
        description="Run LSF-Join experiments"
    )

    parser.add_argument("--master", default="local[*]")
    parser.add_argument("--memory", default="4G")
    parser.add_argument("--partitions", type=int, default=16)

    parser.add_argument(
        "--input",
        default=str(DATA_DIR / "skew_0.txt")
    )

    parser.add_argument(
        "--format",
        default="whitespace",
        choices=["text", "whitespace", "csv"]
    )

    parser.add_argument("--threshold", type=float, default=0.5)
    parser.add_argument("--r", type=int, default=12)
    parser.add_argument("--m", type=int, default=1)
    parser.add_argument("--seed", type=int, default=42)

    parser.add_argument(
        "--filter-r",
        nargs="+",
        type=int,
        default=[8, 10, 12, 14, 16]
    )

    parser.add_argument(
        "--thresholds",
        nargs="+",
        type=float,
        default=[0.3, 0.5, 0.7, 0.9]
    )

    parser.add_argument(
        "--skews",
        nargs="+",
        type=float,
        default=[0, 0.5, 1, 2]
    )

    parser.add_argument(
        "--parameter-r",
        nargs="+",
        type=int,
        default=[10, 12, 14, 16]
    )

    parser.add_argument(
        "--parameter-m",
        nargs="+",
        type=int,
        default=[1, 2]
    )

    parser.add_argument("--unique-metrics", action="store_true")
    parser.add_argument("--skip-build", action="store_true")

    parser.add_argument(
        "--experiment",
        choices=[
            "filtering",
            "recall",
            "skew",
            "parameters",
            "all"
        ],
        default="all"
    )

    args = parser.parse_args()

    RESULT_DIR.mkdir(parents=True, exist_ok=True)
    LOG_DIR.mkdir(parents=True, exist_ok=True)

    if not args.skip_build:
        subprocess.run(
            ["mvn", "clean", "package"],
            check=True
        )

    experiments = {
        "filtering": filtering_experiment,
        "recall": recall_experiment,
        "skew": skew_experiment,
        "parameters": parameter_experiment
    }

    if args.experiment == "all":

        for experiment in experiments.values():
            experiment(args)

    else:
        experiments[args.experiment](args)

    print("Finished selected experiments.")


if __name__ == "__main__":
    main()