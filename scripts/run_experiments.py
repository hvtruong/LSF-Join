#!/usr/bin/env python3

import argparse
import subprocess
from pathlib import Path

DATA_DIR = "lsf-join-data"
WIKIPEDIA = f"{DATA_DIR}/enwiki-adj-d10-10k.txt"

RESULT_DIR = Path("results")
RESULT_LOG = RESULT_DIR / "experiment_results.txt"


def run(args, dataset, output, methods, r=16, format="whitespace", partitions=None):
    command = [
        "python3",
        "scripts/experiments/check.py",
        "--input",
        dataset,
        "--output",
        output,
        "--format",
        format,
        "--methods",
        *methods,
        "--threshold",
        "0.5",
        "--r",
        str(r),
        "--m",
        "1",
        "--beta",
        "5",
        "--seed",
        "42",
        "--memory",
        args.memory,
        "--num-executors",
        str(args.num_executors),
        "--executor-cores",
        str(args.executor_cores),
        "--executor-memory",
        args.executor_memory,
        "--partitions",
        str(partitions or args.partitions),
        "--skip-build",
    ]

    if args.master:
        command += ["--master", args.master]

    if args.unique_metrics:
        command += ["--unique-metrics"]

    header = f"\n===== {output} =====\n"

    print(header, end="", flush=True)

    with RESULT_LOG.open("a") as log:
        log.write(header)
        log.flush()

        process = subprocess.Popen(
            command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True
        )

        for line in process.stdout:
            print(line, end="", flush=True)
            log.write(line)
            log.flush()

        return_code = process.wait()

        if return_code != 0:
            raise subprocess.CalledProcessError(return_code, command)


def filtering_experiment(args):
    for r in [8, 10, 12, 14, 16]:
        run(
            args,
            dataset=WIKIPEDIA,
            output=f"filtering/r{r}.csv",
            methods=["naive-filter", "fast-filter"],
            r=r,
            format="adjacency",
        )


def end_to_end_experiment(args):
    run(
        args,
        dataset=WIKIPEDIA,
        output="end_to_end/results.csv",
        methods=["exact", "inverted-index", "lsf-join", "lsf-join-sparse"],
        format="adjacency",
    )


def skew_experiment(args):
    for skew in [0, 0.5, 1, 1.2, 1.4, 1.6, 1.8, 2]:
        run(
            args,
            dataset=f"{DATA_DIR}/skew_{skew:g}.txt",
            output=f"skew/zipf_{skew:g}.csv",
            methods=["inverted-index", "lsf-join", "lsf-join-sparse"],
        )


def hot_feature_experiment(args):
    for prevalence in [0, 0.25, 0.5, 0.75, 1]:
        run(
            args,
            dataset=f"{DATA_DIR}/hot_{prevalence:g}.txt",
            output=f"skew/hot_{prevalence:g}.csv",
            methods=["inverted-index", "lsf-join", "lsf-join-sparse"],
        )


def scalability_experiment(args):
    datasets = {
        1000: "hot_1_1k.txt",
        5000: "hot_1_5k.txt",
        10000: "hot_1.txt",
        20000: "hot_1_20k.txt",
    }

    for n, filename in datasets.items():
        run(
            args,
            dataset=f"{DATA_DIR}/{filename}",
            output=f"scalability/{n}.csv",
            methods=["inverted-index", "lsf-join", "lsf-join-sparse"],
            partitions=64,
        )


def main():
    experiments = {
        "filtering": filtering_experiment,
        "end-to-end": end_to_end_experiment,
        "skew": skew_experiment,
        "hot-feature": hot_feature_experiment,
        "scalability": scalability_experiment,
    }

    parser = argparse.ArgumentParser(description="Run LSF-Join experiments")

    parser.add_argument("--master", default=None)
    parser.add_argument("--memory", default="4G")
    parser.add_argument("--num-executors", type=int, default=2)
    parser.add_argument("--executor-cores", type=int, default=4)
    parser.add_argument("--executor-memory", default="24G")
    parser.add_argument("--partitions", type=int, default=16)

    parser.add_argument("--unique-metrics", action="store_true")
    parser.add_argument("--skip-build", action="store_true")

    parser.add_argument("--experiment", choices=["all", *experiments], default="all")

    args = parser.parse_args()

    RESULT_DIR.mkdir(parents=True, exist_ok=True)
    RESULT_LOG.write_text("")

    if not args.skip_build:
        subprocess.run(["mvn", "clean", "package"], check=True)

    if args.experiment == "all":
        for experiment in experiments.values():
            experiment(args)
    else:
        experiments[args.experiment](args)

    message = "Finished selected experiments."

    print(message)

    with RESULT_LOG.open("a") as log:
        log.write(message + "\n")


if __name__ == "__main__":
    main()
