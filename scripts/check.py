#!/usr/bin/env python3

import argparse
import csv
import subprocess
from pathlib import Path

RESULT_DIR = Path("results")
LOG_DIR = RESULT_DIR / "logs"


def save_results(results, output):

    if not results:
        return

    fieldnames = list(dict.fromkeys(key for result in results for key in result))

    with output.open("w", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(results)

    print(f"Saved: {output}", flush=True)


def check(args):
    spark_cmd = "spark-submit"
    jar = "target/lsf-join-1.0.jar"

    RESULT_DIR.mkdir(parents=True, exist_ok=True)
    LOG_DIR.mkdir(parents=True, exist_ok=True)

    if not args.skip_build:
        subprocess.run(["mvn", "clean", "package"], check=True)

    results = []

    experiments = [
        (method, beta)
        for method in args.methods
        for beta in (args.beta if method in ("lsf-join", "lsf-join-sparse") else [1])
    ]

    for method, beta in experiments:

        name = (
            f"{method}_beta{beta}"
            if method in ("lsf-join", "lsf-join-sparse")
            else method
        )

        print(f"\n# {name}", flush=True)

        command = [spark_cmd]

        if args.master:
            command += ["--master", args.master]

        if not args.master or not args.master.startswith("local"):
            command += [
                "--num-executors",
                str(args.num_executors),
                "--executor-cores",
                str(args.executor_cores),
                "--executor-memory",
                args.executor_memory,
            ]

        command += [
            "--driver-memory",
            args.memory,
            "--conf",
            f"spark.default.parallelism={args.partitions}",
            "--class",
            "lsfjoin.Main",
            jar,
            "--input",
            args.input,
            "--format",
            args.format,
            "--method",
            method,
            "--threshold",
            str(args.threshold),
            "--r",
            str(args.r),
            "--m",
            str(args.m),
            "--seed",
            str(args.seed),
            "--beta",
            str(beta),
            "--unique-metrics",
            str(args.unique_metrics).lower(),
        ]

        result = {
            "input": args.input,
            "master": args.master or "default",
            "driver_memory": args.memory,
            "num_executors": args.num_executors,
            "executor_cores": args.executor_cores,
            "executor_memory": args.executor_memory,
            "default_parallelism": args.partitions,
            "beta": beta,
        }

        log_path = LOG_DIR / f"{Path(args.output).stem}_{name}.log"

        with log_path.open("w") as log:

            process = subprocess.Popen(
                command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True
            )

            for line in process.stdout:
                log.write(line)

                if line.startswith("RESULT "):
                    print(line, end="", flush=True)
                    key, value = line.strip()[7:].split("=", 1)
                    result[key] = value

            return_code = process.wait()

        if return_code != 0:
            print(f"Failed: {name}. See {log_path}")
            continue

        if "runtime" not in result or "count" not in result:
            print(f"Missing results: {name}")
            continue

        results.append(result)

        save_results(results, RESULT_DIR / args.output)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="LSF-Join check script")

    methods = [
        "naive-filter",
        "fast-filter",
        "exact",
        "inverted-index",
        "lsf-join",
        "lsf-join-sparse",
    ]

    parser.add_argument("--master", default=None)
    parser.add_argument("--memory", default="4G")
    parser.add_argument("--num-executors", type=int, default=2)
    parser.add_argument("--executor-cores", type=int, default=4)
    parser.add_argument("--executor-memory", default="24G")
    parser.add_argument("--partitions", type=int, default=16)
    parser.add_argument("--input", default=None)
    parser.add_argument("--output", default=None)

    parser.add_argument(
        "--format", default=None, choices=["text", "whitespace", "csv", "adjacency"]
    )

    parser.add_argument("--methods", nargs="+", choices=methods, default=methods)

    parser.add_argument("--threshold", type=float, default=0.5)
    parser.add_argument("--r", type=int, default=12)
    parser.add_argument("--m", type=int, default=1)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--beta", nargs="+", type=int, default=[1])
    parser.add_argument("--skip-build", action="store_true")
    parser.add_argument("--unique-metrics", action="store_true")

    args = parser.parse_args()

    if args.input is None:
        args.input = input("Input path: ").strip()

    if args.output is None:
        args.output = input("Output filename: ").strip()

    if not args.output:
        args.output = "check.csv"

    if not args.output.endswith(".csv"):
        args.output += ".csv"

    if args.format is None:
        args.format = (
            input("Format (text/whitespace/csv/adjacency) [text]: ").strip() or "text"
        )

    if args.format not in ["text", "whitespace", "csv", "adjacency"]:
        parser.error("Invalid input format")

    if not args.input:
        parser.error("Input path is required")

    if any(beta <= 0 for beta in args.beta):
        parser.error("Beta must be positive")

    check(args)
