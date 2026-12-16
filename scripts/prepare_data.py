#!/usr/bin/env python3

import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA_DIR = ROOT / "data"
HDFS_DIR = "lsf-join-data"
WIKIPEDIA = "/data/cs451/enwiki-20180901-adj.txt"


def main():
    DATA_DIR.mkdir(exist_ok=True)

    print("Generating synthetic datasets...", flush=True)
    subprocess.run(
        [sys.executable, "scripts/data_generation/generate_all_data.py"],
        cwd=ROOT,
        check=True,
    )

    print("Extracting Wikipedia dataset...", flush=True)
    output = DATA_DIR / "enwiki-adj-d10-10k.txt"

    with output.open("w") as f:
        subprocess.run(
            [
                "bash",
                "-o",
                "pipefail",
                "-c",
                f"hdfs dfs -cat {WIKIPEDIA} | "
                "awk 'NF == 11 && count < 10000 {print; count++}'",
            ],
            stdout=f,
            check=True,
        )

    print("Uploading datasets to HDFS...", flush=True)
    subprocess.run(["hdfs", "dfs", "-mkdir", "-p", HDFS_DIR], check=True)

    for path in sorted(DATA_DIR.glob("*.txt")):
        subprocess.run(["hdfs", "dfs", "-put", "-f", str(path), HDFS_DIR], check=True)

    subprocess.run(["hdfs", "dfs", "-ls", HDFS_DIR], check=True)

    print("Dataset preparation complete.")


if __name__ == "__main__":
    main()
