#!/usr/bin/env python3

import argparse
import random
from pathlib import Path


def generate_data(num_records, group_size, prevalence, seed, output):
    num_groups = num_records // group_size

    groups = list(range(num_groups))
    random.Random(seed).shuffle(groups)

    hot_groups = set(groups[:int(prevalence * num_groups)])

    output = Path(output)
    output.parent.mkdir(parents=True, exist_ok=True)

    with output.open("w") as f:
        for g in range(num_groups):

            shared = [f"group_{g}_{j}" for j in range(4)]

            if g in hot_groups:
                shared.append("hot")
            else:
                shared.append(f"group_{g}_4")

            for i in range(group_size):
                record_id = g * group_size + i

                unique = [
                    f"unique_{record_id}_{j}"
                    for j in range(5)
                ]

                f.write(" ".join(shared + unique) + "\n")

    print(f"Generated: {output}")


def main():
    parser = argparse.ArgumentParser(
        description="Generate controlled hot-feature datasets"
    )

    parser.add_argument("--num-records", type=int, default=10000)
    parser.add_argument("--group-size", type=int, default=5)
    parser.add_argument("--prevalence", type=float, default=1.0)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--output", required=True)

    args = parser.parse_args()

    generate_data(
        args.num_records,
        args.group_size,
        args.prevalence,
        args.seed,
        args.output
    )


if __name__ == "__main__":
    main()